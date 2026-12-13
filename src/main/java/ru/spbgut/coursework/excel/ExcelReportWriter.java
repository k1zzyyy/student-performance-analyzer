package ru.spbgut.coursework.excel;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.List;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import ru.spbgut.coursework.exception.WorkbookException;
import ru.spbgut.coursework.model.GradeCategory;
import ru.spbgut.coursework.model.GroupReport;
import ru.spbgut.coursework.model.StudentRecord;

/**
 * Запись результатов анализа в книгу Excel.
 *
 * <p>Результат оформляется в виде книги из двух листов:</p>
 * <ol>
 *   <li>«Результаты» — сведения о ведомости, сводная таблица (количество
 *       отличников, хорошистов, троечников, двоечников и не допущенных, их
 *       доля, средний балл, максимальная оценка, сведения календаря),
 *       диаграммы, таблица ФИО по категориям в отдельных столбцах и полный
 *       список студентов;</li>
 *   <li>«Ошибки» — строки ведомости, которые не удалось учесть.</li>
 * </ol>
 */
public final class ExcelReportWriter {

    private static final Logger LOG = LogManager.getLogger(ExcelReportWriter.class);

    /** Название листа с результатами. */
    public static final String SUMMARY_SHEET = "Результаты";

    /** Название листа с ошибками. */
    public static final String ERRORS_SHEET = "Ошибки";

    /** Формат даты в отчёте. */
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd.MM.yyyy");

    /** Сколько столбцов листа занимает одна категория в таблице ФИО. */
    private static final int NAME_SPAN = 2;

    /**
     * Создаёт писатель книги результатов.
     */
    public ExcelReportWriter() {
    }

    /**
     * Сохраняет результаты анализа в указанный файл.
     *
     * @param report     результаты анализа
     * @param parsed     данные исходной ведомости
     * @param orderTitle название порядка вывода студентов
     * @param output     файл результата
     * @throws WorkbookException если каталог не существует или файл нельзя записать
     */
    public void write(GroupReport report, ParsedWorkbook parsed, String orderTitle, File output)
            throws WorkbookException {
        if (report == null || parsed == null) {
            throw new WorkbookException("Нет данных для сохранения результатов");
        }
        Path parent = output == null ? null : output.getAbsoluteFile().toPath().getParent();
        if (output == null || parent == null || !Files.exists(parent)) {
            throw new WorkbookException("Каталог для сохранения не существует: " + parent);
        }
        try (XSSFWorkbook workbook = buildWorkbook(report, parsed, orderTitle);
             OutputStream stream = new FileOutputStream(output)) {
            workbook.write(stream);
            LOG.info("Результаты сохранены в файл: {}", output.getAbsolutePath());
        } catch (IOException exception) {
            throw new WorkbookException("Не удалось сохранить результаты в «"
                    + output.getName() + "»: " + exception.getMessage(), exception);
        }
    }

    /**
     * Формирует книгу результатов в памяти.
     *
     * @param report     результаты анализа
     * @param parsed     данные исходной ведомости
     * @param orderTitle название порядка вывода студентов
     * @return книга Excel
     */
    XSSFWorkbook buildWorkbook(GroupReport report, ParsedWorkbook parsed, String orderTitle) {
        XSSFWorkbook workbook = new XSSFWorkbook();
        ReportStyles styles = new ReportStyles(workbook);
        XSSFSheet summary = workbook.createSheet(SUMMARY_SHEET);
        Layout layout = writeSummary(summary, report, parsed, orderTitle, styles);
        new ChartBuilder().addCharts(workbook, summary, layout);
        writeErrors(workbook.createSheet(ERRORS_SHEET), report, styles);
        return workbook;
    }

    /**
     * Записывает сводный лист.
     *
     * @param sheet      лист
     * @param report     результаты анализа
     * @param parsed     данные исходной ведомости
     * @param orderTitle название порядка вывода студентов
     * @param styles     стили оформления
     * @return разметка листа для построения диаграмм
     */
    private Layout writeSummary(XSSFSheet sheet, GroupReport report, ParsedWorkbook parsed,
                                String orderTitle, ReportStyles styles) {
        int row = writeDocumentInfo(sheet, report, parsed, orderTitle, styles);
        int firstCategory = row + 2;
        row = writeCategoryHeader(sheet, firstCategory, styles);
        for (GradeCategory category : GradeCategory.values()) {
            row++;
            writeCategoryRow(sheet.createRow(row), category, report, styles);
        }
        int lastCategory = row;
        row = writeStatistics(sheet, row + 2, report, styles);
        int chartTop = row + 1;
        writeChartReserve(sheet, chartTop);
        row = chartTop + ChartBuilder.RESERVED_ROWS;
        row = writeNamesTable(sheet, row + 1, report, styles);
        row = writeStudentTable(sheet, row + 2, report, styles);
        tuneColumns(sheet);
        return new Layout(firstCategory, lastCategory, chartTop, row);
    }

    /**
     * Записывает заголовок документа и сведения о ведомости.
     *
     * @param sheet      лист
     * @param report     результаты анализа
     * @param parsed     данные исходной ведомости
     * @param orderTitle название порядка вывода студентов
     * @param styles     стили оформления
     * @return номер последней записанной строки (с нуля)
     */
    private int writeDocumentInfo(XSSFSheet sheet, GroupReport report, ParsedWorkbook parsed,
                                  String orderTitle, ReportStyles styles) {
        text(sheet.createRow(0), 0, "Анализ успеваемости студентов группы", styles.title());
        sheet.addMergedRegion(new CellRangeAddress(0, 0, 0, 2));
        int row = parameter(sheet, 0, "Дисциплина", report.subject(), styles);
        row = parameter(sheet, row, "Группа", report.groupName(), styles);
        row = parameter(sheet, row, "Дата ведомости", describeDate(report), styles);
        row = parameter(sheet, row, "Исходный файл", parsed.sourceFile() + ", лист «"
                + parsed.sheetName() + "» (" + parsed.layoutDescription() + ")", styles);
        row = parameter(sheet, row, "Порядок вывода", orderTitle, styles);
        row = parameter(sheet, row, "Студентов в ведомости",
                String.valueOf(report.totalStudents()), styles);
        return parameter(sheet, row, "Допущено к экзамену",
                String.valueOf(report.admittedCount()), styles);
    }

    /**
     * Формирует описание даты ведомости для отчёта.
     *
     * @param report результаты анализа
     * @return например, «04.11.2025 — нерабочий день: День народного единства»
     */
    private String describeDate(GroupReport report) {
        if (!report.date().isPresent()) {
            return "дата в ведомости не указана";
        }
        return report.date().date().format(DATE_FORMAT) + " — " + report.date().describe();
    }

    /**
     * Записывает строку «параметр — значение».
     *
     * @param sheet    лист
     * @param rowIndex строка заголовка (с нуля)
     * @param name     название параметра
     * @param value    значение
     * @param styles   стили оформления
     * @return номер записанной строки (с нуля)
     */
    private int parameter(XSSFSheet sheet, int rowIndex, String name, String value,
                          ReportStyles styles) {
        Row row = sheet.createRow(rowIndex + 1);
        text(row, 0, name, styles.parameter());
        text(row, 1, value, styles.value());
        sheet.addMergedRegion(new CellRangeAddress(rowIndex + 1, rowIndex + 1, 1, 2));
        return rowIndex + 1;
    }

    /**
     * Записывает заголовок таблицы распределения по категориям.
     *
     * @param sheet    лист
     * @param rowIndex строка таблицы (с нуля)
     * @param styles   стили оформления
     * @return номер строки заголовка (с нуля)
     */
    private int writeCategoryHeader(XSSFSheet sheet, int rowIndex, ReportStyles styles) {
        Row row = sheet.createRow(rowIndex);
        text(row, 0, "Категория", styles.header());
        text(row, 1, "Количество студентов", styles.header());
        text(row, 2, "Доля от группы", styles.header());
        return rowIndex;
    }

    /**
     * Записывает строку таблицы распределения по категории.
     *
     * @param row      строка листа
     * @param category категория успеваемости
     * @param report   результаты анализа
     * @param styles   стили оформления
     */
    private void writeCategoryRow(Row row, GradeCategory category, GroupReport report,
                                  ReportStyles styles) {
        text(row, 0, category.title(), styles.value());
        Cell count = row.createCell(1);
        count.setCellValue(report.count(category));
        count.setCellStyle(styles.number());
        Cell share = row.createCell(2);
        share.setCellValue(report.sharePercent(category));
        share.setCellStyle(styles.share());
    }

    /**
     * Записывает блок статистики группы.
     *
     * @param sheet    лист
     * @param rowIndex первая свободная строка (с нуля)
     * @param report   результаты анализа
     * @param styles   стили оформления
     * @return номер последней записанной строки (с нуля)
     */
    private int writeStatistics(XSSFSheet sheet, int rowIndex, GroupReport report, ReportStyles styles) {
        Row header = sheet.createRow(rowIndex);
        text(header, 0, "Показатель", styles.header());
        text(header, 1, "Значение", styles.header());
        int row = statistic(sheet, rowIndex, "Всего студентов",
                String.valueOf(report.totalStudents()), styles);
        row = statistic(sheet, row, "Допущено к экзамену",
                String.valueOf(report.admittedCount()), styles);
        row = statistic(sheet, row, "Средний балл группы", report.averageScoreFormatted(), styles);
        row = statistic(sheet, row, "Максимальная оценка", report.maxScoreFormatted(), styles);
        row = statistic(sheet, row, "Студент с максимальной оценкой", report.maxScoreHolder(), styles);
        return statistic(sheet, row, "Рабочий день ведомости", report.date().describe(), styles);
    }

    /**
     * Записывает строку статистики.
     *
     * @param sheet    лист
     * @param rowIndex строка заголовка блока (с нуля)
     * @param name     название показателя
     * @param value    значение
     * @param styles   стили оформления
     * @return номер записанной строки (с нуля)
     */
    private int statistic(XSSFSheet sheet, int rowIndex, String name, String value,
                          ReportStyles styles) {
        Row row = sheet.createRow(rowIndex + 1);
        text(row, 0, name, styles.value());
        text(row, 1, value, styles.value());
        return rowIndex + 1;
    }

    /**
     * Резервирует строки под диаграммы.
     *
     * <p>Диаграммы накладываются на ячейки поверх листа. Чтобы они не
     * перекрывали текст, строки под ними делаются выше обычных и остаются
     * пустыми: суммарная высота зарезервированной области соответствует
     * высоте диаграмм.</p>
     *
     * @param sheet    лист
     * @param rowIndex первая зарезервированная строка (с нуля)
     */
    private void writeChartReserve(XSSFSheet sheet, int rowIndex) {
        for (int offset = 0; offset < ChartBuilder.RESERVED_ROWS; offset++) {
            Row row = sheet.getRow(rowIndex + offset);
            if (row == null) {
                row = sheet.createRow(rowIndex + offset);
            }
            row.setHeightInPoints(ChartBuilder.ROW_HEIGHT_POINTS);
        }
    }

    /**
     * Записывает таблицу ФИО по категориям: каждая категория — отдельный столбец.
     *
     * @param sheet    лист
     * @param rowIndex строка заголовка таблицы (с нуля)
     * @param report   результаты анализа
     * @param styles   стили оформления
     * @return номер последней записанной строки (с нуля)
     */
    private int writeNamesTable(XSSFSheet sheet, int rowIndex, GroupReport report,
                                ReportStyles styles) {
        GradeCategory[] categories = GradeCategory.values();
        Row header = sheet.createRow(rowIndex);
        for (int index = 0; index < categories.length; index++) {
            int column = nameColumn(index);
            text(header, column, categories[index].listTitle(), styles.header());
            sheet.addMergedRegion(new CellRangeAddress(rowIndex, rowIndex, column,
                    column + NAME_SPAN - 1));
        }
        int maxRows = Arrays.stream(categories)
                .mapToInt(category -> report.names(category).size())
                .max()
                .orElse(0);
        for (int offset = 0; offset < maxRows; offset++) {
            Row row = sheet.createRow(rowIndex + 1 + offset);
            for (int index = 0; index < categories.length; index++) {
                List<String> names = report.names(categories[index]);
                if (offset >= names.size()) {
                    continue;
                }
                int column = nameColumn(index);
                Cell cell = row.createCell(column);
                cell.setCellValue(names.get(offset));
                cell.setCellStyle(styles.value());
                sheet.addMergedRegion(new CellRangeAddress(rowIndex + 1 + offset,
                        rowIndex + 1 + offset, column, column + NAME_SPAN - 1));
            }
        }
        return rowIndex + maxRows;
    }

    /**
     * Вычисляет колонку, в которой начинается столбец категории.
     *
     * <p>Категорий пять, и каждая занимает два столбца листа: первый из них
     * начинается с колонки 0, второй — с колонки 2 и так далее. Такой расчёт
     * не выходит за пределы сводного листа.</p>
     *
     * @param index номер категории (с нуля)
     * @return индекс первой колонки категории (с нуля)
     */
    private static int nameColumn(int index) {
        return index * NAME_SPAN;
    }

    /**
     * Записывает полный список студентов.
     *
     * @param sheet    лист
     * @param rowIndex строка заголовка таблицы (с нуля)
     * @param report   результаты анализа
     * @param styles   стили оформления
     * @return номер последней записанной строки (с нуля)
     */
    private int writeStudentTable(XSSFSheet sheet, int rowIndex, GroupReport report,
                                  ReportStyles styles) {
        String[] columns = {"№", "ФИО", "Оценка", "Категория", "Допущен"};
        Row header = sheet.createRow(rowIndex);
        for (int column = 0; column < columns.length; column++) {
            text(header, column, columns[column], styles.header());
        }
        int row = rowIndex;
        int index = 0;
        for (StudentRecord record : report.records()) {
            row++;
            index++;
            Row dataRow = sheet.createRow(row);
            Cell numberCell = dataRow.createCell(0);
            numberCell.setCellValue(index);
            numberCell.setCellStyle(styles.number());
            text(dataRow, 1, record.fullName(), styles.value());
            text(dataRow, 2, record.admitted() ? String.valueOf(record.score()) : "не допущен",
                    styles.value());
            text(dataRow, 3, record.category().title(), styles.value());
            text(dataRow, 4, record.admitted() ? "да" : "нет", styles.value());
        }
        sheet.setAutoFilter(new CellRangeAddress(rowIndex, row, 0, columns.length - 1));
        return row;
    }

    /**
     * Записывает лист с ошибками разбора.
     *
     * @param sheet  лист
     * @param report результаты анализа
     * @param styles стили оформления
     */
    private void writeErrors(XSSFSheet sheet, GroupReport report, ReportStyles styles) {
        text(sheet.createRow(0), 0, "Строки ведомости, которые не удалось учесть", styles.title());
        if (report.warnings().isEmpty()) {
            text(sheet.createRow(1), 0, "Ошибок не обнаружено — все строки ведомости учтены.",
                    styles.value());
            sheet.setColumnWidth(0, 70 * 256);
            return;
        }
        int row = 1;
        for (String warning : report.warnings()) {
            text(sheet.createRow(row), 0, warning, styles.warning());
            row++;
        }
        sheet.setColumnWidth(0, 90 * 256);
    }

    /**
     * Подбирает ширину колонок сводного листа.
     *
     * @param sheet лист
     */
    /**
     * Подбирает ширину колонок сводного листа.
     *
     * <p>Таблицы листа используют пять колонок. Ширина выбрана так, чтобы в
     * них целиком помещались таблица категорий, блок показателей и полный
     * список студентов, а объединённые попарно колонки таблицы ФИО давали
     * достаточно места для длинных имени и отчества.</p>
     *
     * @param sheet лист
     */
    private void tuneColumns(XSSFSheet sheet) {
        sheet.setColumnWidth(0, 24 * 256);
        sheet.setColumnWidth(1, 26 * 256);
        sheet.setColumnWidth(2, 22 * 256);
        sheet.setColumnWidth(3, 22 * 256);
        sheet.setColumnWidth(4, 24 * 256);
        sheet.setColumnWidth(5, 26 * 256);
        sheet.setColumnWidth(6, 22 * 256);
        sheet.setColumnWidth(7, 22 * 256);
        sheet.setColumnWidth(8, 24 * 256);
    }

    /**
     * Записывает текст в ячейку.
     *
     * @param row    строка
     * @param column индекс колонки (с нуля)
     * @param text   текст
     * @param style  стиль ячейки
     */
    private void text(Row row, int column, String text, CellStyle style) {
        Cell cell = row.createCell(column);
        cell.setCellValue(text);
        cell.setCellStyle(style);
    }

    /**
     * Разметка сводного листа для построения диаграмм.
     *
     * @param firstCategoryRow строка первой категории (с нуля)
     * @param lastCategoryRow  строка последней категории (с нуля)
     * @param chartTopRow      первая строка, зарезервированная под диаграммы (с нуля)
     * @param lastRow          последняя записанная строка (с нуля)
     */
    record Layout(int firstCategoryRow, int lastCategoryRow, int chartTopRow, int lastRow) {
    }
}
