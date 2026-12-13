package ru.spbgut.coursework.cli;

import java.io.File;
import java.util.List;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import ru.spbgut.coursework.demo.DemoDataGenerator;
import ru.spbgut.coursework.exception.ApplicationException;
import ru.spbgut.coursework.exception.WorkbookException;
import ru.spbgut.coursework.report.ReportService;
import ru.spbgut.coursework.ui.ConsoleFormatter;
import ru.spbgut.coursework.ui.ConsoleReport;

/**
 * Обработка командной строки и запуск анализа.
 *
 * <p>Класс связывает чтение ведомости, анализ и запись результата, а также
 * отвечает за понятные сообщения об ошибках и коды возврата, по которым
 * вызывающая программа (или проверяющий) понимает результат запуска.</p>
 */
public final class CommandLineRunner {

    private static final Logger LOG = LogManager.getLogger(CommandLineRunner.class);

    /** Код успешного завершения. */
    public static final int EXIT_SUCCESS = 0;

    /** Код ошибки обработки данных или ввода-вывода. */
    public static final int EXIT_FAILURE = 1;

    /** Код ошибки разбора аргументов командной строки. */
    public static final int EXIT_USAGE = 2;

    private final ReportService service = new ReportService();
    private final ConsoleReport consoleReport = new ConsoleReport(System.out);

    /**
     * Выполняет команду командной строки.
     *
     * @param options разобранные параметры запуска
     * @return код возврата процесса
     */
    public int run(CliOptions options) {
        if (options.help()) {
            System.out.println(CliOptions.usage());
            return EXIT_SUCCESS;
        }
        if (options.demo()) {
            return createDemoFiles(options);
        }
        if (options.inputs().isEmpty()) {
            System.err.println("Не указан файл отчётной ведомости.");
            System.err.println("Используйте параметр --help для просмотра справки.");
            return EXIT_USAGE;
        }
        int failures = 0;
        for (File input : options.inputs()) {
            if (!processOne(input, options)) {
                failures++;
            }
        }
        if (failures > 0) {
            System.err.println("Не удалось обработать ведомостей: " + failures
                    + " из " + options.inputs().size());
            return EXIT_FAILURE;
        }
        return EXIT_SUCCESS;
    }

    /**
     * Создаёт демонстрационные ведомости.
     *
     * @param options параметры запуска
     * @return код возврата процесса
     */
    private int createDemoFiles(CliOptions options) {
        File directory = options.demoDirectory().orElseGet(() -> new File("demo"));
        try {
            List<File> created = new DemoDataGenerator().writeDemoFiles(directory);
            System.out.println("Созданы демонстрационные ведомости:");
            created.forEach(file -> System.out.println("  " + file.getAbsolutePath()));
            System.out.println();
            System.out.println("Проверить анализ можно командой:");
            System.out.println("  java -jar student-performance-analyzer-1.0.0.jar \""
                    + created.get(0).getPath() + "\" -o otchet.xlsx");
            return EXIT_SUCCESS;
        } catch (ApplicationException exception) {
            LOG.error("Не удалось создать демонстрационные ведомости: {}", exception.getMessage());
            System.err.println("Ошибка: " + exception.getMessage());
            return EXIT_FAILURE;
        } catch (RuntimeException unexpected) {
            LOG.error("Непредвиденная ошибка при создании демонстрационных файлов", unexpected);
            System.err.println("Непредвиденная ошибка: " + unexpected.getMessage());
            return EXIT_FAILURE;
        }
    }

    /**
     * Обрабатывает одну ведомость.
     *
     * @param input   исходный файл
     * @param options параметры запуска
     * @return {@code true}, если обработка прошла успешно
     */
    private boolean processOne(File input, CliOptions options) {
        try {
            File output = options.output()
                    .orElseGet(() -> options.consoleOnly() ? null : service.defaultOutput(input));
            ReportService.Result result;
            if (output == null) {
                result = service.analyze(input, options.ordering());
            } else {
                service.validateOutput(input, output);
                result = service.analyzeAndWrite(input, options.ordering(), output);
            }
            if (!options.exportOnly()) {
                consoleReport.print(result, output == null ? null : output.getPath());
            }
            if (output != null) {
                System.out.println("Готово: " + output.getAbsolutePath());
            }
            return true;
        } catch (ApplicationException exception) {
            LOG.error("Ошибка обработки ведомости {}: {}", input, exception.getMessage());
            printError(input, exception.getMessage());
            return false;
        } catch (RuntimeException unexpected) {
            LOG.error("Непредвиденная ошибка при обработке файла {}", input, unexpected);
            printError(input, "непредвиденная ошибка: " + unexpected.getMessage());
            return false;
        }
    }

    /**
     * Печатает сообщение об ошибке.
     *
     * @param input   файл, при обработке которого возникла ошибка
     * @param message текст ошибки
     */
    private void printError(File input, String message) {
        System.err.println("Ошибка обработки ведомости «" + input.getPath() + "»:");
        for (String line : ConsoleFormatter.wrap(message, 90)) {
            System.err.println("  " + line);
        }
    }

    /**
     * Проверяет, можно ли записать файл результата.
     *
     * @param input  исходная ведомость
     * @param output файл результата
     * @return {@code true}, если файл результата допустим
     */
    public boolean isOutputAllowed(File input, File output) {
        try {
            service.validateOutput(input, output);
            return true;
        } catch (WorkbookException exception) {
            LOG.warn("Файл результата недопустим: {}", exception.getMessage());
            return false;
        }
    }
}
