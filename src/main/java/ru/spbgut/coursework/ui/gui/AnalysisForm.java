package ru.spbgut.coursework.ui.gui;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import ru.spbgut.coursework.model.OrderingMode;

/**
 * Верхняя панель графического окна: выбор ведомости, файла результата,
 * порядка вывода студентов и кнопки действий.
 *
 * <p>Панель только отображает состояние окна. Реакцию на нажатия кнопок
 * реализует {@link MainWindow}, поэтому панель удобно использовать и в тестах.</p>
 */
final class AnalysisForm {

    /** Ширина колонки с названиями полей. */
    private static final double LABEL_COLUMN_WIDTH = 150;

    private final TextField inputField = new TextField();
    private final TextField outputField = new TextField();
    private final ComboBox<OrderingMode> orderingBox = new ComboBox<>();
    private final Button chooseInputButton = new Button("Выбрать…");
    private final Button chooseOutputButton = new Button("Выбрать…");
    private final Button analyzeButton = new Button("Проанализировать");
    private final Button saveButton = new Button("Сохранить результат");
    private final Button openFolderButton = new Button("Открыть папку");

    /**
     * Создаёт панель с полями и кнопками.
     *
     * @return корневой узел панели
     */
    Node create() {
        configureInputField();
        configureOutputField();
        configureOrderingBox();
        analyzeButton.setDefaultButton(true);
        analyzeButton.setDisable(true);
        saveButton.setDisable(true);

        HBox buttons = new HBox(10, analyzeButton, saveButton, openFolderButton);
        buttons.setAlignment(Pos.CENTER_LEFT);
        buttons.setPadding(new Insets(10, 0, 0, 0));

        VBox content = new VBox(8, createFields(), buttons);
        content.setPadding(new Insets(12));
        BorderPane pane = new BorderPane(content);
        pane.getStyleClass().add("analysis-form");
        return pane;
    }

    /**
     * Регистрирует обработчик кнопки «Проанализировать».
     *
     * @param action действие
     */
    void onAnalyze(Runnable action) {
        analyzeButton.setOnAction(event -> action.run());
    }

    /**
     * Регистрирует обработчик кнопки «Сохранить результат».
     *
     * @param action действие
     */
    void onSave(Runnable action) {
        saveButton.setOnAction(event -> action.run());
    }

    /**
     * Регистрирует обработчик кнопки выбора ведомости.
     *
     * @param action действие
     */
    void onChooseInput(Runnable action) {
        chooseInputButton.setOnAction(event -> action.run());
    }

    /**
     * Регистрирует обработчик кнопки выбора файла результата.
     *
     * @param action действие
     */
    void onChooseOutput(Runnable action) {
        chooseOutputButton.setOnAction(event -> action.run());
    }

    /**
     * Регистрирует обработчик кнопки «Открыть папку».
     *
     * @param action действие
     */
    void onOpenFolder(Runnable action) {
        openFolderButton.setOnAction(event -> action.run());
    }

    /**
     * Регистрирует обработчик смены порядка вывода студентов.
     *
     * @param action действие, получающее выбранный режим
     */
    void onOrderingChanged(java.util.function.Consumer<OrderingMode> action) {
        orderingBox.setOnAction(event -> action.accept(orderingBox.getValue()));
    }

    /**
     * Задаёт путь к выбранной ведомости.
     *
     * @param path путь
     */
    void setInputPath(String path) {
        inputField.setText(path);
        analyzeButton.setDisable(path == null || path.isBlank());
    }

    /**
     * Возвращает путь к выбранной ведомости.
     *
     * @return путь или пустая строка
     */
    String inputPath() {
        return inputField.getText();
    }

    /**
     * Задаёт путь к файлу результата.
     *
     * @param path путь
     */
    void setOutputPath(String path) {
        outputField.setText(path);
    }

    /**
     * Возвращает путь к файлу результата.
     *
     * @return путь или пустая строка
     */
    String outputPath() {
        return outputField.getText();
    }

    /**
     * Задаёт выбранный порядок вывода студентов.
     *
     * @param mode режим сортировки
     */
    void setOrdering(OrderingMode mode) {
        orderingBox.setValue(mode);
    }

    /**
     * Возвращает выбранный порядок вывода студентов.
     *
     * @return режим сортировки
     */
    OrderingMode ordering() {
        OrderingMode mode = orderingBox.getValue();
        return mode == null ? OrderingMode.SOURCE : mode;
    }

    /**
     * Разрешает или запрещает сохранение результата.
     *
     * @param enabled признак доступности кнопки
     */
    void setSaveEnabled(boolean enabled) {
        saveButton.setDisable(!enabled);
    }

    /**
     * Создаёт сетку полей ввода.
     *
     * @return сетка полей
     */
    private GridPane createFields() {
        GridPane grid = new GridPane();
        grid.setHgap(8);
        grid.setVgap(8);

        ColumnConstraints labels = new ColumnConstraints();
        labels.setMinWidth(LABEL_COLUMN_WIDTH);
        ColumnConstraints fields = new ColumnConstraints();
        fields.setHgrow(Priority.ALWAYS);
        ColumnConstraints buttons = new ColumnConstraints();
        buttons.setMinWidth(Region.USE_PREF_SIZE);
        grid.getColumnConstraints().addAll(labels, fields, buttons);

        grid.add(new Label("Отчётная ведомость:"), 0, 0);
        grid.add(inputField, 1, 0);
        grid.add(chooseInputButton, 2, 0);
        grid.add(new Label("Файл результата:"), 0, 1);
        grid.add(outputField, 1, 1);
        grid.add(chooseOutputButton, 2, 1);
        grid.add(new Label("Порядок вывода:"), 0, 2);
        grid.add(orderingBox, 1, 2);
        return grid;
    }

    /**
     * Настраивает поле пути к ведомости.
     */
    private void configureInputField() {
        inputField.setPromptText("Путь к отчётной ведомости (.xlsx, .xlsm, .xls)");
        inputField.setEditable(true);
    }

    /**
     * Настраивает поле пути к файлу результата.
     */
    private void configureOutputField() {
        outputField.setPromptText("Путь к файлу результата (.xlsx)");
        outputField.setEditable(true);
    }

    /**
     * Заполняет список режимов сортировки.
     */
    private void configureOrderingBox() {
        java.util.EnumSet<OrderingMode> modes = java.util.EnumSet.allOf(OrderingMode.class);
        orderingBox.getItems().setAll(modes);
        orderingBox.setValue(OrderingMode.SOURCE);
        orderingBox.setMaxWidth(Double.MAX_VALUE);
    }
}
