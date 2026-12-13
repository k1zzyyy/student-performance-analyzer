package ru.spbgut.coursework.cli;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import ru.spbgut.coursework.TestWorkbooks;
import ru.spbgut.coursework.cli.CliOptions;
import ru.spbgut.coursework.cli.CommandLineRunner;

/**
 * Сквозные тесты командной строки: коды возврата и сообщения.
 */
@DisplayName("Запуск из командной строки")
class CommandLineRunnerTest {

    private final CommandLineRunner runner = new CommandLineRunner();
    private Path directory;

    /**
     * Создаёт временный каталог для тестовых файлов.
     *
     * @throws IOException если каталог не удалось создать
     */
    @BeforeEach
    void createDirectory() throws IOException {
        directory = TestWorkbooks.createDirectory("cli-test");
    }

    /**
     * Удаляет временные файлы.
     *
     * @throws IOException если файлы не удалось удалить
     */
    @AfterEach
    void removeDirectory() throws IOException {
        if (directory == null || !Files.exists(directory)) {
            return;
        }
        try (var paths = Files.walk(directory)) {
            paths.sorted(java.util.Comparator.reverseOrder()).forEach(path -> {
                try {
                    Files.deleteIfExists(path);
                } catch (IOException ignored) {
                    path.toFile().deleteOnExit();
                }
            });
        }
    }

    /**
     * Корректная ведомость обрабатывается без ошибок, и результат записывается.
     *
     * @throws Exception если файл не удалось подготовить
     */
    @Test
    @DisplayName("Успешный анализ ведомости")
    void analyzesValidReport() throws Exception {
        File input = TestWorkbooks.validReport(new File(directory.toFile(), "ok.xlsx"));
        File output = new File(directory.toFile(), "ok-out.xlsx");
        CliOptions options = CliOptions.parse(new String[] {
                input.getPath(), "-o", output.getPath(), "--export-only"});
        int code = run(() -> runner.run(options));
        assertEquals(CommandLineRunner.EXIT_SUCCESS, code);
        assertTrue(output.exists());
    }

    /**
     * Отчёт для консоли содержит сведения о ведомости и статистику.
     *
     * <p>Запуск выполняется через новый экземпляр {@link CommandLineRunner}:
     * обработчик отчёта фиксирует поток вывода при создании, поэтому
     * сначала подменяется {@code System.out}, затем создаётся запускатор.</p>
     *
     * @throws Exception если файл не удалось подготовить
     */
    @Test
    @DisplayName("Отчёт содержит сведения и статистику")
    void printsReport() throws Exception {
        File input = TestWorkbooks.validReport(new File(directory.toFile(), "print.xlsx"));
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        PrintStream original = System.out;
        int exitCode;
        try {
            System.setOut(new PrintStream(buffer, true, StandardCharsets.UTF_8));
            exitCode = new CommandLineRunner()
                    .run(CliOptions.parse(new String[] {input.getPath(), "--console-only"}));
        } finally {
            System.setOut(original);
        }
        String text = buffer.toString(StandardCharsets.UTF_8);
        assertEquals(CommandLineRunner.EXIT_SUCCESS, exitCode);
        assertTrue(text.contains("АНАЛИЗ УСПЕВАЕМОСТИ СТУДЕНТОВ"));
        assertTrue(text.contains(TestWorkbooks.SUBJECT));
        assertTrue(text.contains(TestWorkbooks.GROUP));
        assertTrue(text.contains("Средний балл группы"));
        assertTrue(text.contains("4,00"));
        assertTrue(text.contains("День народного единства"));
    }

    /**
     * Отсутствующий файл даёт код ошибки обработки данных.
     *
     * @throws Exception если разбор параметров завершился ошибкой
     */
    @Test
    @DisplayName("Отсутствующий файл — код ошибки")
    void missingFileFails() throws Exception {
        ByteArrayOutputStream err = new ByteArrayOutputStream();
        PrintStream original = System.err;
        System.setErr(new PrintStream(err, true, StandardCharsets.UTF_8));
        try {
            int code = runner.run(CliOptions.parse(new String[] {
                    new File(directory.toFile(), "missing.xlsx").getPath(), "--console-only"}));
            assertEquals(CommandLineRunner.EXIT_FAILURE, code);
        } finally {
            System.setErr(original);
        }
        assertTrue(err.toString(StandardCharsets.UTF_8).contains("Ошибка обработки ведомости"));
    }

    /**
     * Справка выводится без ошибок.
     *
     * @throws Exception если разбор параметров завершился ошибкой
     */
    @Test
    @DisplayName("Справка")
    void printsUsage() throws Exception {
        assertEquals(CommandLineRunner.EXIT_SUCCESS, runner.run(CliOptions.parse(new String[] {"--help"})));
    }

    /**
     * Без файлов консольный режим сообщает о необходимости файла.
     *
     * @throws Exception если разбор параметров завершился ошибкой
     */
    @Test
    @DisplayName("Без файла — код ошибки параметров")
    void noInputFails() throws Exception {
        assertEquals(CommandLineRunner.EXIT_USAGE,
                runner.run(CliOptions.parse(new String[] {"--console-only"})));
    }

    /**
     * Демонстрационные файлы создаются в указанном каталоге.
     *
     * @throws Exception если разбор параметров завершился ошибкой
     */
    @Test
    @DisplayName("Создание демонстрационных файлов")
    void createsDemoFiles() throws Exception {
        File target = new File(directory.toFile(), "demo");
        int code = runner.run(CliOptions.parse(new String[] {
                "--demo", "--demo-dir", target.getPath()}));
        assertEquals(CommandLineRunner.EXIT_SUCCESS, code);
        assertEquals(2, target.listFiles((dir, name) -> name.endsWith(".xlsx")).length);
    }

    /**
     * Файл результата, совпадающий с ведомостью, отклоняется.
     *
     * @throws Exception если файл не удалось подготовить
     */
    @Test
    @DisplayName("Результат не перезаписывает ведомость")
    void refusesSameOutput() throws Exception {
        File input = TestWorkbooks.validReport(new File(directory.toFile(), "same.xlsx"));
        int code = runner.run(CliOptions.parse(new String[] {
                input.getPath(), "-o", input.getPath()}));
        assertEquals(CommandLineRunner.EXIT_FAILURE, code);
    }

    /**
     * Два файла в одном запуске обрабатываются по очереди.
     *
     * @throws Exception если файлы не удалось подготовить
     */
    @Test
    @DisplayName("Несколько ведомостей за один запуск")
    void processesSeveralFiles() throws Exception {
        File first = TestWorkbooks.validReport(new File(directory.toFile(), "first.xlsx"));
        File second = TestWorkbooks.reorderedColumns(new File(directory.toFile(), "second.xlsx"));
        int code = runner.run(CliOptions.parse(new String[] {
                first.getPath(), second.getPath(), "--console-only"}));
        assertEquals(CommandLineRunner.EXIT_SUCCESS, code);
    }

    /**
     * Выполняет действие с перенаправлением стандартного вывода в файл.
     *
     * @param action действие, возвращающее код возврата
     * @return код возврата действия
     * @throws IOException если временный файл не удалось создать
     */
    private int run(ThrowingIntSupplier action) throws IOException {
        Path sink = Files.createTempFile(directory, "stdout", ".txt");
        PrintStream original = System.out;
        System.setOut(new PrintStream(Files.newOutputStream(sink), true, StandardCharsets.UTF_8));
        try {
            return action.getAsInt();
        } finally {
            System.setOut(original);
        }
    }

    /**
     * Действие, возвращающее код возврата.
     */
    @FunctionalInterface
    private interface ThrowingIntSupplier {

        /**
         * Выполняет действие.
         *
         * @return код возврата
         */
        int getAsInt();
    }
}
