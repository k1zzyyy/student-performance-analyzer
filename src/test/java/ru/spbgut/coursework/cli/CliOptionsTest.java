package ru.spbgut.coursework.cli;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import ru.spbgut.coursework.exception.UsageException;
import ru.spbgut.coursework.model.OrderingMode;

/**
 * Тесты разбора параметров командной строки.
 */
@DisplayName("Параметры командной строки")
class CliOptionsTest {

    /**
     * Без параметров приложение запускает графический интерфейс.
     *
     * @throws UsageException если разбор параметров завершился ошибкой
     */
    @Test
    @DisplayName("Без параметров — графический режим")
    void noArgumentsMeansGraphicalMode() throws UsageException {
        CliOptions options = CliOptions.parse(new String[0]);
        assertFalse(options.requiresConsole());
        assertFalse(options.help());
        assertEquals(OrderingMode.SOURCE, options.ordering());
    }

    /**
     * {@code null} обрабатывается как пустой список параметров.
     *
     * @throws UsageException если разбор параметров завершился ошибкой
     */
    @Test
    @DisplayName("null обрабатывается как отсутствие параметров")
    void handlesNull() throws UsageException {
        assertFalse(CliOptions.parse(null).requiresConsole());
    }

    /**
     * Файл ведомости включает консольный режим.
     *
     * @throws UsageException если разбор параметров завершился ошибкой
     */
    @Test
    @DisplayName("Файл ведомости включает консольный режим")
    void inputFileEnablesConsole() throws UsageException {
        CliOptions options = CliOptions.parse(new String[] {"vedomost.xlsx"});
        assertTrue(options.requiresConsole());
        assertEquals(1, options.inputs().size());
        assertTrue(options.output().isEmpty());
    }

    /**
     * Параметр {@code -o} задаёт файл результата.
     *
     * @throws UsageException если разбор параметров завершился ошибкой
     */
    @Test
    @DisplayName("Файл результата задаётся параметром -o")
    void outputParameter() throws UsageException {
        CliOptions options = CliOptions.parse(new String[] {"in.xlsx", "-o", "out.xlsx"});
        assertEquals(new File("out.xlsx"), options.output().orElseThrow());
    }

    /**
     * Параметр {@code --output} работает так же, как {@code -o}.
     *
     * @throws UsageException если разбор параметров завершился ошибкой
     */
    @Test
    @DisplayName("Длинный параметр --output")
    void longOutputParameter() throws UsageException {
        CliOptions options = CliOptions.parse(new String[] {"--output", "отчёт.xlsx", "in.xlsx"});
        assertEquals(new File("отчёт.xlsx"), options.output().orElseThrow());
    }

    /**
     * Файл результата должен иметь расширение xlsx.
     */
    @Test
    @DisplayName("Неверное расширение результата отклоняется")
    void rejectsWrongOutputExtension() {
        UsageException exception = assertThrows(UsageException.class,
                () -> CliOptions.parse(new String[] {"in.xlsx", "-o", "out.csv"}));
        assertTrue(exception.getMessage().contains(".xlsx"));
    }

    /**
     * Порядок вывода студентов разбирается в любом регистре.
     *
     * @throws UsageException если разбор параметров завершился ошибкой
     */
    @Test
    @DisplayName("Режим сортировки разбирается")
    void parsesOrdering() throws UsageException {
        assertEquals(OrderingMode.SCORE_DESC,
                CliOptions.parse(new String[] {"--sort", "score", "in.xlsx"}).ordering());
        assertEquals(OrderingMode.NAME_ASC,
                CliOptions.parse(new String[] {"-s", "NAME", "in.xlsx"}).ordering());
        assertEquals(OrderingMode.SOURCE,
                CliOptions.parse(new String[] {"--sort", "source", "in.xlsx"}).ordering());
    }

    /**
     * Неизвестный режим сортировки отклоняется.
     */
    @Test
    @DisplayName("Неизвестный режим сортировки отклоняется")
    void rejectsUnknownOrdering() {
        assertThrows(UsageException.class,
                () -> CliOptions.parse(new String[] {"--sort", "random", "in.xlsx"}));
    }

    /**
     * Значение параметра обязательно.
     */
    @Test
    @DisplayName("Отсутствие значения параметра отклоняется")
    void rejectsMissingValue() {
        assertThrows(UsageException.class,
                () -> CliOptions.parse(new String[] {"in.xlsx", "-o"}));
        assertThrows(UsageException.class, () -> CliOptions.parse(new String[] {"--sort"}));
        assertThrows(UsageException.class, () -> CliOptions.parse(new String[] {"--demo-dir"}));
    }

    /**
     * Неизвестный параметр отклоняется.
     */
    @Test
    @DisplayName("Неизвестный параметр отклоняется")
    void rejectsUnknownOption() {
        UsageException exception = assertThrows(UsageException.class,
                () -> CliOptions.parse(new String[] {"--unknown"}));
        assertTrue(exception.getMessage().contains("Неизвестный параметр"));
    }

    /**
     * Режимы «только консоль» и «только экспорт» разбираются.
     *
     * @throws UsageException если разбор параметров завершился ошибкой
     */
    @Test
    @DisplayName("Режимы вывода")
    void parsesOutputModes() throws UsageException {
        assertTrue(CliOptions.parse(new String[] {"in.xlsx", "--console-only"}).consoleOnly());
        assertTrue(CliOptions.parse(new String[] {"in.xlsx", "--export-only"}).exportOnly());
    }

    /**
     * Режимы «только консоль» и файл результата несовместимы.
     */
    @Test
    @DisplayName("Противоречивые параметры отклоняются")
    void rejectsConflict() {
        assertThrows(UsageException.class, () -> CliOptions.parse(
                new String[] {"in.xlsx", "--console-only", "-o", "out.xlsx"}));
    }

    /**
     * Справка и демонстрационные файлы разбираются.
     *
     * @throws UsageException если разбор параметров завершился ошибкой
     */
    @Test
    @DisplayName("Справка и демонстрационные файлы")
    void parsesHelpAndDemo() throws UsageException {
        assertTrue(CliOptions.parse(new String[] {"--help"}).help());
        assertTrue(CliOptions.parse(new String[] {"-h"}).help());
        CliOptions demo = CliOptions.parse(new String[] {"--demo", "--demo-dir", "demo"});
        assertTrue(demo.demo());
        assertEquals(new File("demo"), demo.demoDirectory().orElseThrow());
    }

    /**
     * Справка содержит основные параметры приложения.
     */
    @Test
    @DisplayName("Текст справки")
    void usageText() {
        String usage = CliOptions.usage();
        assertTrue(usage.contains("--output"));
        assertTrue(usage.contains("--console-only"));
        assertTrue(usage.contains("--sort"));
        assertTrue(usage.contains("--demo"));
        assertTrue(usage.contains("java -jar"));
    }
}
