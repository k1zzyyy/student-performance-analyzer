package ru.spbgut.coursework.ui.gui;

import java.util.Arrays;

import javafx.collections.FXCollections;
import javafx.scene.Node;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;

import ru.spbgut.coursework.model.GradeCategory;
import ru.spbgut.coursework.model.GroupReport;

/**
 * Диаграммы статистики группы в графическом окне.
 *
 * <p>Показывает гистограмму количества студентов по категориям и круговую
 * диаграмму структуры группы — те же данные, что и в файле Excel. Диаграммы
 * встроены в окно приложения, а не требуют открывать файл результата.</p>
 */
final class ChartView {

    private static final String COUNT_SERIES = "Количество студентов";
    private static final String SHARE_SERIES = "Доля от группы, %";

    private ChartView() {
    }

    /**
     * Создаёт вкладку с диаграммами по результатам анализа.
     *
     * @param report результаты анализа
     * @return вкладка с гистограммой и круговой диаграммой
     */
    static Tab createTab(GroupReport report) {
        Tab tab = new Tab("Диаграммы", createTabsContent(report));
        tab.setClosable(false);
        return tab;
    }

    /**
     * Создаёт панель с двумя диаграммами.
     *
     * @param report результаты анализа
     * @return панель с вкладками диаграмм
     */
    private static Node createTabsContent(GroupReport report) {
        TabPane charts = new TabPane();
        Tab bar = new Tab("Гистограмма", createBarChart(report));
        bar.setClosable(false);
        Tab pie = new Tab("Круговая", createPieChart(report));
        pie.setClosable(false);
        charts.getTabs().addAll(bar, pie);
        return charts;
    }

    /**
     * Создаёт гистограмму распределения студентов по категориям.
     *
     * @param report результаты анализа
     * @return гистограмма
     */
    static BarChart<String, Number> createBarChart(GroupReport report) {
        CategoryAxis categoryAxis = new CategoryAxis();
        categoryAxis.setLabel("Категория успеваемости");
        NumberAxis valueAxis = new NumberAxis();
        valueAxis.setLabel("Значение");
        BarChart<String, Number> chart = new BarChart<>(categoryAxis, valueAxis);
        chart.setTitle("Распределение студентов по категориям");
        chart.setLegendVisible(true);
        chart.setAnimated(false);
        chart.setCategoryGap(20);
        chart.setBarGap(4);

        XYChart.Series<String, Number> counts = new XYChart.Series<>();
        counts.setName(COUNT_SERIES);
        XYChart.Series<String, Number> shares = new XYChart.Series<>();
        shares.setName(SHARE_SERIES);
        Arrays.stream(GradeCategory.values()).forEach(category -> {
            counts.getData().add(new XYChart.Data<>(category.title(), report.count(category)));
            shares.getData().add(new XYChart.Data<>(category.title(),
                    report.sharePercent(category)));
        });
        chart.getData().add(counts);
        chart.getData().add(shares);
        return chart;
    }

    /**
     * Создаёт круговую диаграмму структуры группы.
     *
     * @param report результаты анализа
     * @return круговая диаграмма
     */
    static PieChart createPieChart(GroupReport report) {
        PieChart chart = new PieChart(FXCollections.observableArrayList(
                Arrays.stream(GradeCategory.values())
                        .filter(category -> report.count(category) > 0)
                        .map(category -> new PieChart.Data(category.title(), report.count(category)))
                        .toList()));
        chart.setTitle("Структура группы по категориям");
        chart.setLabelsVisible(true);
        chart.setLegendVisible(true);
        chart.setAnimated(false);
        chart.setClockwise(true);
        return chart;
    }
}
