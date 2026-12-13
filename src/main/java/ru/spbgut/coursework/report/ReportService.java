package ru.spbgut.coursework.report;

import java.io.File;
import java.util.List;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import ru.spbgut.coursework.analysis.PerformanceAnalyzer;
import ru.spbgut.coursework.excel.ExcelReportReader;
import ru.spbgut.coursework.excel.ExcelReportWriter;
import ru.spbgut.coursework.excel.ParsedWorkbook;
import ru.spbgut.coursework.exception.ApplicationException;
import ru.spbgut.coursework.exception.InvalidReportException;
import ru.spbgut.coursework.exception.WorkbookException;
import ru.spbgut.coursework.model.GroupReport;
import ru.spbgut.coursework.model.OrderingMode;

/**
 * Сценарий работы приложения: разбор ведомости, анализ и запись результата.
 *
 * <p>Класс объединяет чтение файла, расчёт статистики и запись книги
 * результатов, поэтому им пользуются и консольный режим, и графический
 * интерфейс. Это исключает расхождение результатов между режимами.</p>
 */
public final class ReportService {

    private static final Logger LOG = LogManager.getLogger(ReportService.class);

    private final ExcelReportReader reader;
    private final PerformanceAnalyzer analyzer;

    /**
     * Создаёт службу с компонентами по умолчанию.
     */
    public ReportService() {
        this(new ExcelReportReader(), new PerformanceAnalyzer());
    }

    /**
     * Создаёт службу с заданными компонентами (используется в тестах).
     *
     * @param reader   читатель ведомостей
     * @param analyzer анализатор успеваемости
     */
    public ReportService(ExcelReportReader reader, PerformanceAnalyzer analyzer) {
        this.reader = reader;
        this.analyzer = analyzer;
    }

    /**
     * Анализирует ведомость.
     *
     * @param input    файл ведомости
     * @param ordering порядок вывода студентов
     * @return разобранная ведомость и результаты анализа
     * @throws ApplicationException если ведомость невозможно разобрать
     */
    public Result analyze(File input, OrderingMode ordering) throws ApplicationException {
        ParsedWorkbook parsed = reader.read(input);
        ParsedWorkbook ordered = parsed.withOrdering(ordering);
        GroupReport report = analyzer.analyze(ordered.students(), ordered.errors(), ordering, ordered);
        LOG.info("Ведомость «{}» проанализирована: {} студентов, средний балл {}",
                input.getName(), report.totalStudents(), report.averageScoreFormatted());
        return new Result(ordered, report, ordering);
    }

    /**
     * Анализирует ведомость и записывает результат в файл Excel.
     *
     * @param input    файл ведомости
     * @param ordering порядок вывода студентов
     * @param output   файл результата
     * @return разобранная ведомость и результаты анализа
     * @throws ApplicationException если ведомость невозможно разобрать или записать результат
     */
    public Result analyzeAndWrite(File input, OrderingMode ordering, File output)
            throws ApplicationException {
        Result result = analyze(input, ordering);
        save(result, output);
        return result;
    }

    /**
     * Записывает результаты анализа в файл Excel.
     *
     * @param result результаты анализа
     * @param output файл результата
     * @throws WorkbookException если файл нельзя записать
     */
    public void save(Result result, File output) throws WorkbookException {
        new ExcelReportWriter().write(result.report(), result.parsed(),
                result.ordering().title(), output);
    }

    /**
     * Проверяет, что файл результата можно использовать.
     *
     * @param input  исходная ведомость
     * @param output файл результата
     * @throws WorkbookException если файл результата совпадает с исходным или недоступен для записи
     */
    public void validateOutput(File input, File output) throws WorkbookException {
        if (output == null) {
            throw new WorkbookException("Не указан файл для сохранения результатов");
        }
        try {
            if (output.exists() && output.getCanonicalFile().equals(input.getCanonicalFile())) {
                throw new WorkbookException("Файл результата не должен совпадать с исходной ведомостью: "
                        + output.getName());
            }
        } catch (java.io.IOException exception) {
            throw new WorkbookException("Не удалось проверить путь к файлу результата", exception);
        }
        if (output.exists() && !output.canWrite()) {
            throw new WorkbookException("Файл «" + output.getName()
                    + "» открыт в другой программе или защищён от записи. Закройте его и повторите.");
        }
    }

    /**
     * Подбирает имя файла результата рядом с ведомостью.
     *
     * @param input исходная ведомость
     * @return файл с именем вида «ведомость-результат.xlsx»
     */
    public File defaultOutput(File input) {
        String name = input.getName().replaceFirst("(?i)\\.(xlsx|xlsm|xls)$", "");
        File parent = input.getAbsoluteFile().getParentFile();
        return new File(parent, name + "-результат.xlsx");
    }

    /**
     * Результат анализа одной ведомости.
     *
     * @param parsed   разобранная ведомость с выбранным порядком строк
     * @param report   результаты анализа
     * @param ordering порядок вывода студентов
     */
    public record Result(ParsedWorkbook parsed, GroupReport report, OrderingMode ordering) {

        /**
         * Строки ведомости, которые не удалось учесть.
         *
         * @return список замечаний
         */
        public List<String> warnings() {
            return parsed.errors();
        }

        /**
         * Проверяет, есть ли некорректные строки.
         *
         * @return {@code true}, если часть строк была пропущена
         */
        public boolean hasWarnings() {
            return !parsed.errors().isEmpty();
        }
    }
}
