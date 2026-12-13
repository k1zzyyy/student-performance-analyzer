package ru.spbgut.coursework.excel;

import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.ss.util.CellReference;
import org.apache.poi.xddf.usermodel.chart.AxisCrosses;
import org.apache.poi.xddf.usermodel.chart.AxisPosition;
import org.apache.poi.xddf.usermodel.chart.BarDirection;
import org.apache.poi.xddf.usermodel.chart.ChartTypes;
import org.apache.poi.xddf.usermodel.chart.LegendPosition;
import org.apache.poi.xddf.usermodel.chart.XDDFBarChartData;
import org.apache.poi.xddf.usermodel.chart.XDDFCategoryAxis;
import org.apache.poi.xddf.usermodel.chart.XDDFChartData;
import org.apache.poi.xddf.usermodel.chart.XDDFDataSource;
import org.apache.poi.xddf.usermodel.chart.XDDFDataSourcesFactory;
import org.apache.poi.xddf.usermodel.chart.XDDFNumericalDataSource;
import org.apache.poi.xddf.usermodel.chart.XDDFPieChartData;
import org.apache.poi.xddf.usermodel.chart.XDDFValueAxis;
import org.apache.poi.xssf.usermodel.XSSFChart;
import org.apache.poi.xssf.usermodel.XSSFClientAnchor;
import org.apache.poi.xssf.usermodel.XSSFDrawing;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

/**
 * Построение диаграмм по статистике группы.
 *
 * <p>Строятся две диаграммы, как того требует задание («построение графика на
 * основе статистики группы»):</p>
 * <ul>
 *   <li>гистограмма «Количество студентов» и «Доля от группы, %» по
 *       категориям успеваемости;</li>
 *   <li>круговая диаграмма структуры группы по категориям.</li>
 * </ul>
 * <p>Диаграммы создаются штатными средствами Apache POI в формате OOXML
 * (объекты DrawingML внутри книги), поэтому остаются «живыми»: при изменении
 * чисел на листе диаграмма перестраивается автоматически.</p>
 */
final class ChartBuilder {

    /** Количество строк, зарезервированных под диаграммы. */
    static final int RESERVED_ROWS = 20;

    /** Высота строки резерва в пунктах: суммарно даёт высоту диаграммы. */
    static final float ROW_HEIGHT_POINTS = 15f;

    /** Первая колонка области гистограммы (с нуля). */
    private static final int BAR_FIRST_COLUMN = 0;

    /** Последняя колонка области гистограммы (с нуля). */
    private static final int BAR_LAST_COLUMN = 6;

    /** Первая колонка области круговой диаграммы (с нуля). */
    private static final int PIE_FIRST_COLUMN = 7;

    /** Последняя колонка области круговой диаграммы (с нуля). */
    private static final int PIE_LAST_COLUMN = 12;

    /** Название серии с количеством студентов. */
    private static final String COUNT_SERIES_TITLE = "Количество студентов";

    /** Название серии с долей от группы. */
    private static final String SHARE_SERIES_TITLE = "Доля от группы, %";

    /**
     * Добавляет диаграммы на сводный лист.
     *
     * @param workbook книга результатов
     * @param sheet    сводный лист
     * @param layout   разметка листа
     */
    void addCharts(XSSFWorkbook workbook, XSSFSheet sheet, ExcelReportWriter.Layout layout) {
        XSSFDrawing drawing = sheet.createDrawingPatriarch();
        addBarChart(drawing, sheet, layout);
        addPieChart(drawing, sheet, layout);
        workbook.setActiveSheet(0);
    }

    /**
     * Создаёт гистограмму распределения студентов по категориям.
     *
     * @param drawing область рисования листа
     * @param sheet   сводный лист
     * @param layout  разметка листа
     */
    private void addBarChart(XSSFDrawing drawing, XSSFSheet sheet, ExcelReportWriter.Layout layout) {
        XSSFClientAnchor anchor = new XSSFClientAnchor(0, 0, 0, 0, BAR_FIRST_COLUMN,
                layout.chartTopRow(), BAR_LAST_COLUMN,
                layout.chartTopRow() + RESERVED_ROWS - 1);
        XSSFChart chart = drawing.createChart(anchor);
        chart.setTitleText("Распределение студентов по категориям");
        chart.setTitleOverlay(false);

        XDDFCategoryAxis categoryAxis = chart.createCategoryAxis(AxisPosition.BOTTOM);
        categoryAxis.setTitle("Категория успеваемости");
        XDDFValueAxis valueAxis = chart.createValueAxis(AxisPosition.LEFT);
        valueAxis.setTitle("Значение");
        valueAxis.setCrosses(AxisCrosses.AUTO_ZERO);

        XDDFDataSource<String> categories = XDDFDataSourcesFactory.fromStringCellRange(sheet,
                new CellRangeAddress(layout.firstCategoryRow(), layout.lastCategoryRow(), 0, 0));
        XDDFNumericalDataSource<Double> counts = XDDFDataSourcesFactory.fromNumericCellRange(sheet,
                new CellRangeAddress(layout.firstCategoryRow(), layout.lastCategoryRow(), 1, 1));
        XDDFNumericalDataSource<Double> shares = XDDFDataSourcesFactory.fromNumericCellRange(sheet,
                new CellRangeAddress(layout.firstCategoryRow(), layout.lastCategoryRow(), 2, 2));

        XDDFBarChartData data = (XDDFBarChartData) chart.createData(ChartTypes.BAR,
                categoryAxis, valueAxis);
        data.setBarDirection(BarDirection.COL);
        XDDFChartData.Series countSeries = data.addSeries(categories, counts);
        countSeries.setTitle(COUNT_SERIES_TITLE, new CellReference(sheet.getSheetName(),
                layout.firstCategoryRow(), 1, true, true));
        XDDFChartData.Series shareSeries = data.addSeries(categories, shares);
        shareSeries.setTitle(SHARE_SERIES_TITLE, new CellReference(sheet.getSheetName(),
                layout.firstCategoryRow(), 2, true, true));
        chart.plot(data);
        chart.getOrAddLegend().setPosition(LegendPosition.BOTTOM);
    }

    /**
     * Создаёт круговую диаграмму структуры группы.
     *
     * @param drawing область рисования листа
     * @param sheet   сводный лист
     * @param layout  разметка листа
     */
    private void addPieChart(XSSFDrawing drawing, XSSFSheet sheet, ExcelReportWriter.Layout layout) {
        XSSFClientAnchor anchor = new XSSFClientAnchor(0, 0, 0, 0, PIE_FIRST_COLUMN,
                layout.chartTopRow(), PIE_LAST_COLUMN,
                layout.chartTopRow() + RESERVED_ROWS - 1);
        XSSFChart chart = drawing.createChart(anchor);
        chart.setTitleText("Структура группы по категориям");
        chart.setTitleOverlay(false);

        XDDFDataSource<String> categories = XDDFDataSourcesFactory.fromStringCellRange(sheet,
                new CellRangeAddress(layout.firstCategoryRow(), layout.lastCategoryRow(), 0, 0));
        XDDFNumericalDataSource<Double> counts = XDDFDataSourcesFactory.fromNumericCellRange(sheet,
                new CellRangeAddress(layout.firstCategoryRow(), layout.lastCategoryRow(), 1, 1));

        XDDFPieChartData data = (XDDFPieChartData) chart.createData(ChartTypes.PIE, null, null);
        XDDFChartData.Series series = data.addSeries(categories, counts);
        series.setTitle(COUNT_SERIES_TITLE, new CellReference(sheet.getSheetName(),
                layout.firstCategoryRow(), 1, true, true));
        chart.plot(data);
        chart.getOrAddLegend().setPosition(LegendPosition.RIGHT);
    }
}
