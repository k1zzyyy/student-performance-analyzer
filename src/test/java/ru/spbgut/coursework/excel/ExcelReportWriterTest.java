package ru.spbgut.coursework.excel;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import ru.spbgut.coursework.TestWorkbooks;
import ru.spbgut.coursework.analysis.PerformanceAnalyzer;
import ru.spbgut.coursework.exception.WorkbookException;
import ru.spbgut.coursework.model.Grade;
import ru.spbgut.coursework.model.GroupReport;
import ru.spbgut.coursework.model.OrderingMode;
import ru.spbgut.coursework.model.ParsedStudent;

/**
 * Тесты записи результатов в книгу Excel.
 */
@DisplayName("Запись результатов в Excel")
class ExcelReportWriterTest {

    private final ExcelReportReader reader = new ExcelReportReader();
    private final PerformanceAnalyzer analyzer = new PerformanceAnalyzer();
    private final ExcelReportWriter writer = new ExcelReportWriter();
    private Path directory;

    /**
     * Создаёт временный каталог для тестовых файлов.
     *
     * @throws IOException если каталог не удалось создать
     */
    @BeforeEach
    void createDirectory() throws IOException {
        directory = TestWorkbooks.createDirectory("writer-test");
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
     * Готовит результаты анализа по корректной ведомости.
     *
     * @param name имя исходного файла
     * @return пара «разобранная ведомость и результаты анализа»
     * @throws Exception если файл не удалось подготовить или прочитать
     */
    private GroupReportAndParsed prepare(String name) throws Exception {
        File input = TestWorkbooks.validReport(new File(directory.toFile(), name));
        ParsedWorkbook parsed = reader.read(input);
        GroupReport report = analyzer.analyze(parsed.students(), parsed.errors(),
                OrderingMode.SOURCE, parsed);
        return new GroupReportAndParsed(parsed, report);
    }

    /**
     * Файл результата содержит сводку, ошибки и диаграммы.
     *
     * @throws Exception если файлы не удалось подготовить
     */
    @Test
    @DisplayName("Результат содержит все листы и диаграммы")
    void writesWorkbookWithCharts() throws Exception {
        GroupReportAndParsed data = prepare("input.xlsx");
        File output = new File(directory.toFile(), "report.xlsx");
        writer.write(data.report(), data.parsed(), "Порядок ведомости", output);
        assertTrue(output.length() > 0);

        try (XSSFWorkbook workbook = new XSSFWorkbook(Files.newInputStream(output.toPath()))) {
            assertEquals(2, workbook.getNumberOfSheets());
            assertEquals(ExcelReportWriter.SUMMARY_SHEET, workbook.getSheetName(0));
            assertEquals(ExcelReportWriter.ERRORS_SHEET, workbook.getSheetName(1));
            XSSFSheet summary = workbook.getSheetAt(0);
            assertEquals("Анализ успеваемости студентов группы",
                    summary.getRow(0).getCell(0).getStringCellValue());
            assertEquals(2, summary.getDrawingPatriarch().getCharts().size());
            assertTrue(workbook.getSheetAt(1).getRow(1).getCell(0).getStringCellValue()
                    .contains("Ошибок не обнаружено"));
        }
    }

    /**
     * В сводке есть отдельные столбцы с ФИО по категориям.
     *
     * @throws Exception если файлы не удалось подготовить
     */
    @Test
    @DisplayName("ФИО выводятся в отдельных столбцах")
    void writesNamesPerCategory() throws Exception {
        GroupReportAndParsed data = prepare("names.xlsx");
        File output = new File(directory.toFile(), "names-out.xlsx");
        writer.write(data.report(), data.parsed(), "Порядок ведомости", output);

        String text = allText(output);
        assertTrue(text.contains("ФИО (оценка 5)"));
        assertTrue(text.contains("ФИО (оценка 4)"));
        assertTrue(text.contains("ФИО (оценка 3)"));
        assertTrue(text.contains("ФИО (не допущен)"));
        assertTrue(text.contains("Иванов Иван Иванович"));
        assertTrue(text.contains("Средний балл группы"));
        assertTrue(text.contains("Максимальная оценка"));
        assertTrue(text.contains("День народного единства"));
    }

    /**
     * Ошибочные строки попадают на лист «Ошибки».
     *
     * @throws Exception если файлы не удалось подготовить
     */
    @Test
    @DisplayName("Ошибки разбора попадают в книгу")
    void writesWarnings() throws Exception {
        File input = TestWorkbooks.reportWithErrors(new File(directory.toFile(), "with-errors.xlsx"));
        ParsedWorkbook parsed = reader.read(input);
        GroupReport report = analyzer.analyze(parsed.students(), parsed.errors(),
                OrderingMode.SOURCE, parsed);
        File output = new File(directory.toFile(), "errors-out.xlsx");
        writer.write(report, parsed, "Порядок ведомости", output);

        try (XSSFWorkbook workbook = new XSSFWorkbook(Files.newInputStream(output.toPath()))) {
            Sheet errors = workbook.getSheetAt(1);
            assertTrue(errors.getLastRowNum() >= parsed.errors().size());
            assertEquals(parsed.errors().get(0),
                    errors.getRow(1).getCell(0).getStringCellValue());
        }
    }

    /**
     * Нулевая доля и отсутствие студентов в категории не ломают запись.
     *
     * @throws Exception если файлы не удалось подготовить
     */
    @Test
    @DisplayName("Категории без студентов допустимы")
    void writesEmptyCategories() throws Exception {
        List<ParsedStudent> students = List.of(
                new ParsedStudent(2, "Иванов Иван Иванович", Grade.EXCELLENT, "5"));
        ParsedWorkbook parsed = new ParsedWorkbook("Дисциплина", "Группа",
                ru.spbgut.coursework.model.CalendarDate.of(null), students, List.of(),
                "one.xlsx", "Лист1", 1, 1, 2, 0);
        GroupReport report = analyzer.analyze(students, List.of(), OrderingMode.SOURCE, parsed);
        File output = new File(directory.toFile(), "one-out.xlsx");
        writer.write(report, parsed, "Порядок ведомости", output);
        String text = allText(output);
        assertTrue(text.contains("Отличники"));
        assertTrue(text.contains("Двоечники"));
    }

    /**
     * Запись в несуществующий каталог отклоняется.
     *
     * @throws Exception если файлы не удалось подготовить
     */
    @Test
    @DisplayName("Несуществующий каталог отклоняется")
    void rejectsMissingDirectory() throws Exception {
        GroupReportAndParsed data = prepare("missing-dir.xlsx");
        File output = new File(new File(directory.toFile(), "нет-такого-каталога"), "out.xlsx");
        WorkbookException exception = assertThrows(WorkbookException.class,
                () -> writer.write(data.report(), data.parsed(), "Порядок ведомости", output));
        assertTrue(exception.getMessage().contains("не существует"));
    }

    /**
     * Отсутствие данных для записи отклоняется.
     */
    @Test
    @DisplayName("Запись без данных отклоняется")
    void rejectsMissingData() {
        File output = new File(directory.toFile(), "empty-out.xlsx");
        assertThrows(WorkbookException.class, () -> writer.write(null, null, "x", output));
        assertThrows(WorkbookException.class,
                () -> writer.write(null, null, "x", null));
    }

    /**
     * Все ячейки книги собраны в один текст для проверок.
     *
     * @param file файл книги
     * @return тексты ячеек сводного листа
     * @throws IOException если файл не удалось прочитать
     */
    private String allText(File file) throws IOException {
        StringBuilder text = new StringBuilder();
        try (XSSFWorkbook workbook = new XSSFWorkbook(Files.newInputStream(file.toPath()))) {
            Sheet sheet = workbook.getSheetAt(0);
            for (Row row : sheet) {
                for (Cell cell : row) {
                    text.append(cell).append(" | ");
                }
            }
        }
        assertNotNull(text.toString());
        return text.toString();
    }

    /**
     * Пара «разобранная ведомость и результаты анализа».
     *
     * @param parsed разобранная ведомость
     * @param report результаты анализа
     */
    private record GroupReportAndParsed(ParsedWorkbook parsed, GroupReport report) {
    }
}
