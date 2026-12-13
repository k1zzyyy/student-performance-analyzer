package ru.spbgut.coursework.excel;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import ru.spbgut.coursework.TestWorkbooks;
import ru.spbgut.coursework.exception.InvalidReportException;
import ru.spbgut.coursework.exception.WorkbookException;
import ru.spbgut.coursework.model.Grade;
import ru.spbgut.coursework.model.ParsedStudent;

/**
 * Тесты разбора отчётной ведомости из файла Excel.
 */
@DisplayName("Чтение отчётной ведомости")
class ExcelReportReaderTest {

    private final ExcelReportReader reader = new ExcelReportReader();
    private Path directory;

    /**
     * Создаёт временный каталог для тестовых файлов.
     *
     * @throws IOException если каталог не удалось создать
     */
    @BeforeEach
    void createDirectory() throws IOException {
        directory = TestWorkbooks.createDirectory("reader-test");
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
     * Корректная ведомость разбирается полностью.
     *
     * @throws Exception если файл не удалось подготовить или прочитать
     */
    @Test
    @DisplayName("Корректная ведомость разбирается")
    void readsValidReport() throws Exception {
        File file = TestWorkbooks.validReport(new File(directory.toFile(), "valid.xlsx"));
        ParsedWorkbook parsed = reader.read(file);
        assertEquals(3, parsed.students().size());
        assertTrue(parsed.errors().isEmpty());
        assertEquals(TestWorkbooks.SUBJECT, parsed.subject());
        assertEquals(TestWorkbooks.GROUP, parsed.groupName());
        assertEquals(5, parsed.headerRow());
        assertEquals(2, parsed.fullNameColumn());
        assertEquals(3, parsed.gradeColumn());
        assertEquals(LocalDate.of(2025, 11, 4), parsed.date().date());
        assertTrue(parsed.date().isHoliday());
        assertEquals("Иванов Иван Иванович", parsed.students().get(0).fullName());
    }

    /**
     * Колонки в другом порядке и нестандартные заголовки распознаются.
     *
     * @throws Exception если файл не удалось подготовить или прочитать
     */
    @Test
    @DisplayName("Переставленные колонки и словесные оценки")
    void readsReorderedColumns() throws Exception {
        File file = TestWorkbooks.reorderedColumns(new File(directory.toFile(), "reordered.xlsx"));
        ParsedWorkbook parsed = reader.read(file);
        assertEquals(5, parsed.students().size());
        assertTrue(parsed.errors().isEmpty());
        assertEquals(Grade.EXCELLENT, parsed.students().get(0).grade());
        assertEquals(Grade.GOOD, parsed.students().get(1).grade());
        assertEquals(Grade.NOT_ADMITTED, parsed.students().get(2).grade());
        assertEquals(Grade.GOOD, parsed.students().get(3).grade());
        assertEquals(Grade.SATISFACTORY, parsed.students().get(4).grade());
        assertEquals("не указана", parsed.subject());
    }

    /**
     * Некорректные строки пропускаются и попадают в список замечаний.
     *
     * <p>В тестовой ведомости 9 строк: 5 корректных (оценки «5», «4», «хор»,
     * «неявка», «5») и 4 ошибочные (пустая оценка, пропущенное ФИО,
     * нераспознанная оценка «ужас» и оценка 7 вне диапазона).</p>
     *
     * @throws Exception если файл не удалось подготовить или прочитать
     */
    @Test
    @DisplayName("Ошибочные строки не прерывают разбор")
    void collectsErrors() throws Exception {
        File file = TestWorkbooks.reportWithErrors(new File(directory.toFile(), "errors.xlsx"));
        ParsedWorkbook parsed = reader.read(file);
        assertEquals(5, parsed.students().size());
        assertEquals(4, parsed.errors().size());
        assertTrue(parsed.errors().stream().anyMatch(error -> error.contains("нераспознанная оценка")));
        assertTrue(parsed.errors().stream().anyMatch(error -> error.contains("не указано ФИО")));
        assertEquals(Grade.GOOD, parsed.students().get(2).grade());
    }

    /**
     * Отдельная колонка «Допуск» отменяет оценку.
     *
     * @throws Exception если файл не удалось подготовить или прочитать
     */
    @Test
    @DisplayName("Колонка «Допуск» учитывается")
    void readsAdmissionColumn() throws Exception {
        File file = TestWorkbooks.admissionColumn(new File(directory.toFile(), "admission.xlsx"));
        ParsedWorkbook parsed = reader.read(file);
        assertEquals(Grade.EXCELLENT, parsed.students().get(0).grade());
        assertEquals(Grade.NOT_ADMITTED, parsed.students().get(1).grade());
        assertEquals(Grade.SATISFACTORY, parsed.students().get(2).grade());
    }

    /**
     * Две колонки оценок: первая итоговая, вторая — дополнительная.
     *
     * @throws Exception если файл не удалось подготовить или прочитать
     */
    @Test
    @DisplayName("Два столбца оценок")
    void readsTwoGradeColumns() throws Exception {
        File file = TestWorkbooks.twoGradeColumns(new File(directory.toFile(), "two.xlsx"));
        ParsedWorkbook parsed = reader.read(file);
        assertTrue(parsed.hasExtraGradeColumn());
        ParsedStudent student = parsed.students().get(0);
        assertEquals(Grade.EXCELLENT, student.grade());
        assertTrue(student.hasExtraGrade());
        assertEquals(Grade.GOOD, student.extraGrade());
    }

    /**
     * ФИО из объединённой ячейки распределяются по строкам с оценками.
     *
     * @throws Exception если файл не удалось подготовить или прочитать
     */
    @Test
    @DisplayName("Объединённые ячейки с ФИО")
    void readsMergedNames() throws Exception {
        File file = TestWorkbooks.mergedNames(new File(directory.toFile(), "merged.xlsx"));
        ParsedWorkbook parsed = reader.read(file);
        assertEquals(2, parsed.students().size());
        assertEquals("Иванов Иван Иванович", parsed.students().get(0).fullName());
        assertEquals("Петров Пётр Петрович", parsed.students().get(1).fullName());
    }

    /**
     * Книга без таблицы ведомости вызывает понятную ошибку.
     */
    @Test
    @DisplayName("Книга без таблицы отклоняется")
    void rejectsEmptyWorkbook() throws Exception {
        File file = TestWorkbooks.emptyWorkbook(new File(directory.toFile(), "empty.xlsx"));
        InvalidReportException exception = assertThrows(InvalidReportException.class,
                () -> reader.read(file));
        assertTrue(exception.getMessage().contains("ФИО"));
    }

    /**
     * Отсутствующий файл вызывает ошибку файла.
     */
    @Test
    @DisplayName("Отсутствующий файл отклоняется")
    void rejectsMissingFile() {
        File missing = new File(directory.toFile(), "missing.xlsx");
        WorkbookException exception = assertThrows(WorkbookException.class,
                () -> reader.read(missing));
        assertTrue(exception.getMessage().contains("не найден"));
    }

    /**
     * Каталог вместо файла отклоняется.
     */
    @Test
    @DisplayName("Каталог вместо файла отклоняется")
    void rejectsDirectory() {
        WorkbookException exception = assertThrows(WorkbookException.class,
                () -> reader.read(directory.toFile()));
        assertTrue(exception.getMessage().contains("не является файлом"));
    }

    /**
     * Неподдерживаемое расширение отклоняется.
     *
     * @throws IOException если файл не удалось создать
     */
    @Test
    @DisplayName("Неподдерживаемое расширение отклоняется")
    void rejectsUnsupportedExtension() throws IOException {
        File file = Files.createFile(directory.resolve("report.txt")).toFile();
        WorkbookException exception = assertThrows(WorkbookException.class,
                () -> reader.read(file));
        assertTrue(exception.getMessage().contains("Неподдерживаемый формат"));
    }

    /**
     * Файл с расширением xlsx, но чужим содержимым отклоняется без падения.
     *
     * @throws IOException если файл не удалось создать
     */
    @Test
    @DisplayName("Повреждённый файл Excel отклоняется")
    void rejectsBrokenFile() throws IOException {
        File file = directory.resolve("broken.xlsx").toFile();
        Files.writeString(file.toPath(), "это не книга Excel");
        WorkbookException exception = assertThrows(WorkbookException.class,
                () -> reader.read(file));
        assertTrue(exception.getMessage().contains("повреждён")
                || exception.getMessage().contains("неподдерживаемый формат"));
    }

    /**
     * {@code null} отклоняется.
     */
    @Test
    @DisplayName("Пустой путь отклоняется")
    void rejectsNull() {
        assertThrows(WorkbookException.class, () -> reader.read(null));
    }

    /**
     * Проверка поддерживаемых расширений.
     */
    @ParameterizedTest
    @ValueSource(strings = {"book.xlsx", "BOOK.XLSX", "book.xlsm", "book.xls"})
    @DisplayName("Расширения Excel поддерживаются")
    void supportsExcelExtensions(String name) {
        assertTrue(ExcelReportReader.hasSupportedExtension(new File(name)));
        assertFalse(ExcelReportReader.hasSupportedExtension(new File("book.csv")));
        assertFalse(ExcelReportReader.hasSupportedExtension(null));
    }

    /**
     * Порядок строк можно изменить без повторного чтения файла.
     *
     * @throws Exception если файл не удалось подготовить или прочитать
     */
    @Test
    @DisplayName("Смена порядка строк")
    void reordersParsedRows() throws Exception {
        File file = TestWorkbooks.validReport(new File(directory.toFile(), "order.xlsx"));
        ParsedWorkbook parsed = reader.read(file);
        List<ParsedStudent> sorted = parsed
                .withOrdering(ru.spbgut.coursework.model.OrderingMode.SCORE_DESC).students();
        assertEquals(Grade.EXCELLENT, sorted.get(0).grade());
        assertEquals(Grade.SATISFACTORY, sorted.get(sorted.size() - 1).grade());
    }
}
