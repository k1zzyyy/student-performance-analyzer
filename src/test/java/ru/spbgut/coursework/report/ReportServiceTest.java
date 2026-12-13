package ru.spbgut.coursework.report;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import ru.spbgut.coursework.TestWorkbooks;
import ru.spbgut.coursework.exception.ApplicationException;
import ru.spbgut.coursework.exception.WorkbookException;
import ru.spbgut.coursework.model.Grade;
import ru.spbgut.coursework.model.OrderingMode;

/**
 * Тесты сценария работы приложения.
 */
@DisplayName("Сценарий анализа ведомости")
class ReportServiceTest {

    private final ReportService service = new ReportService();
    private Path directory;

    /**
     * Создаёт временный каталог для тестовых файлов.
     *
     * @throws IOException если каталог не удалось создать
     */
    @BeforeEach
    void createDirectory() throws IOException {
        directory = TestWorkbooks.createDirectory("service-test");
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
     * Анализ возвращает разобранную ведомость и результаты.
     *
     * <p>В тестовой ведомости три студента с оценками 5, 4 и 3, поэтому
     * средний балл группы равен (5 + 4 + 3) / 3 = 4,00.</p>
     *
     * @throws Exception если файл не удалось подготовить
     */
    @Test
    @DisplayName("Анализ ведомости")
    void analyzesReport() throws Exception {
        File file = TestWorkbooks.validReport(new File(directory.toFile(), "in.xlsx"));
        ReportService.Result result = service.analyze(file, OrderingMode.SOURCE);
        assertEquals(3, result.report().totalStudents());
        assertEquals("4,00", result.report().averageScoreFormatted());
        assertFalse(result.hasWarnings());
        assertEquals("in.xlsx", result.parsed().sourceFile());
    }

    /**
     * Сортировка применяется к результатам анализа.
     *
     * @throws Exception если файл не удалось подготовить
     */
    @Test
    @DisplayName("Анализ с сортировкой по оценке")
    void analyzesWithOrdering() throws Exception {
        File file = TestWorkbooks.validReport(new File(directory.toFile(), "sorted.xlsx"));
        ReportService.Result result = service.analyze(file, OrderingMode.SCORE_DESC);
        assertEquals(Grade.EXCELLENT, result.report().records().get(0).grade());
        assertEquals(OrderingMode.SCORE_DESC, result.ordering());
    }

    /**
     * Анализ с записью результата создаёт файл.
     *
     * @throws Exception если файл не удалось подготовить
     */
    @Test
    @DisplayName("Анализ с записью результата")
    void analyzesAndWrites() throws Exception {
        File input = TestWorkbooks.validReport(new File(directory.toFile(), "write-in.xlsx"));
        File output = new File(directory.toFile(), "write-out.xlsx");
        ReportService.Result result = service.analyzeAndWrite(input, OrderingMode.SOURCE, output);
        assertTrue(output.exists());
        assertEquals(3, result.report().totalStudents());
    }

    /**
     * Файл результата не должен совпадать с исходным.
     *
     * @throws Exception если файл не удалось подготовить
     */
    @Test
    @DisplayName("Файл результата не совпадает с ведомостью")
    void rejectsSameFile() throws Exception {
        File file = TestWorkbooks.validReport(new File(directory.toFile(), "same.xlsx"));
        WorkbookException exception = assertThrows(WorkbookException.class,
                () -> service.validateOutput(file, file));
        assertTrue(exception.getMessage().contains("совпадать"));
    }

    /**
     * Отсутствующий файл результата допустим.
     *
     * @throws Exception если файл не удалось подготовить
     */
    @Test
    @DisplayName("Новый файл результата допустим")
    void acceptsNewOutput() throws Exception {
        File input = TestWorkbooks.validReport(new File(directory.toFile(), "new-in.xlsx"));
        service.validateOutput(input, new File(directory.toFile(), "new-out.xlsx"));
    }

    /**
     * {@code null} вместо файла результата отклоняется.
     *
     * @throws Exception если файл не удалось подготовить
     */
    @Test
    @DisplayName("Пустой файл результата отклоняется")
    void rejectsNullOutput() throws Exception {
        File input = TestWorkbooks.validReport(new File(directory.toFile(), "null-out.xlsx"));
        assertThrows(WorkbookException.class, () -> service.validateOutput(input, null));
    }

    /**
     * Имя файла результата выводится из имени ведомости.
     */
    @Test
    @DisplayName("Имя файла результата по умолчанию")
    void defaultOutputName() {
        File input = new File(directory.toFile(), "ИБ-2514.xlsx");
        File output = service.defaultOutput(input);
        assertEquals("ИБ-2514-результат.xlsx", output.getName());
        assertEquals(input.getAbsoluteFile().getParentFile(), output.getAbsoluteFile().getParentFile());
    }

    /**
     * Некорректная ведомость вызывает прикладную ошибку.
     */
    @Test
    @DisplayName("Некорректная ведомость вызывает ошибку")
    void rejectsBrokenReport() throws Exception {
        File file = TestWorkbooks.emptyWorkbook(new File(directory.toFile(), "empty.xlsx"));
        assertThrows(ApplicationException.class,
                () -> service.analyze(file, OrderingMode.SOURCE));
    }
}
