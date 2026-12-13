package ru.spbgut.coursework.ui.gui;

import java.io.File;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

import javafx.application.Application;
import javafx.application.HostServices;
import javafx.application.Platform;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import ru.spbgut.coursework.exception.ApplicationException;
import ru.spbgut.coursework.model.OrderingMode;
import ru.spbgut.coursework.report.ReportService;

/**
 * Главное окно графического интерфейса.
 *
 * <p>Выполняет те же действия, что и консольный режим: выбор ведомости,
 * анализ, отображение статистики, диаграмм и списка студентов, сохранение
 * результата в файл Excel и открытие папки с результатом. Тяжёлые операции
 * выполняются в фоновом потоке, чтобы окно не «зависало»; ошибки
 * показываются диалоговыми окнами с понятными пояснениями и не приводят к
 * аварийному завершению приложения.</p>
 */
public class MainWindow extends Application {

    private static final Logger LOG = LogManager.getLogger(MainWindow.class);

    /** Заголовок окна. */
    private static final String APP_TITLE =
            "Анализ успеваемости студентов — курсовой проект";

    /** Ширина окна по умолчанию. */
    private static final double WINDOW_WIDTH = 1100;

    /** Высота окна по умолчанию. */
    private static final double WINDOW_HEIGHT = 780;

    private final ReportService service = new ReportService();
    private final AnalysisState state = new AnalysisState();
    private final AnalysisForm form = new AnalysisForm();
    private final Label statusLabel = new Label("Выберите отчётную ведомость и нажмите «Проанализировать».");
    private final ProgressIndicator progress = new ProgressIndicator();
    private final TextArea logArea = new TextArea();
    private final TableView<TableRows.StatisticRow> summaryTable = new TableView<>();
    private final TableView<TableRows.StudentRow> studentsTable = new TableView<>();
    private final TabPane resultTabs = new TabPane();

    private Stage stage;
    private ReportService.Result result;

    /**
     * Создаёт и показывает главное окно приложения.
     *
     * @param primaryStage главное окно
     */
    @Override
    public void start(Stage primaryStage) {
        this.stage = primaryStage;
        primaryStage.setTitle(APP_TITLE);
        primaryStage.setScene(new Scene(buildRoot(), WINDOW_WIDTH, WINDOW_HEIGHT));
        primaryStage.setOnCloseRequest(event -> LOG.info("Графическое окно закрыто"));
        primaryStage.show();
        LOG.info("Графический интерфейс открыт");
    }

    /**
     * Собирает дерево элементов окна.
     *
     * @return корневая панель
     */
    private BorderPane buildRoot() {
        configureTables();
        progress.setVisible(false);
        progress.setPrefSize(20, 20);

        BorderPane root = new BorderPane();
        root.setTop(form.create());
        root.setCenter(buildResults());
        root.setBottom(buildStatusBar());
        bindActions();
        return root;
    }

    /**
     * Создаёт область результатов с таблицами, диаграммами и журналом.
     *
     * @return область результатов
     */
    private VBox buildResults() {
        Tab summaryTab = new Tab("Статистика", labelled("Статистика группы", summaryTable));
        Tab studentsTab = new Tab("Студенты", labelled("Список студентов", studentsTable));
        summaryTab.setClosable(false);
        studentsTab.setClosable(false);
        resultTabs.getTabs().setAll(summaryTab, studentsTab);
        resultTabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);

        logArea.setEditable(false);
        logArea.setPrefRowCount(4);
        logArea.setWrapText(true);
        logArea.setPromptText("Сообщения о ходе работы");

        VBox logBox = new VBox(4, bold("Журнал"), logArea);
        VBox.setVgrow(logArea, Priority.SOMETIMES);

        VBox box = new VBox(8, resultTabs, logBox);
        box.setPadding(new Insets(0, 12, 0, 12));
        VBox.setVgrow(resultTabs, Priority.ALWAYS);
        return box;
    }

    /**
     * Оборачивает компонент в подписанную панель.
     *
     * @param title заголовок
     * @param table таблица
     * @return панель
     */
    private VBox labelled(String title, TableView<?> table) {
        VBox box = new VBox(4, bold(title), table);
        VBox.setVgrow(table, Priority.ALWAYS);
        box.setPadding(new Insets(6));
        return box;
    }

    /**
     * Создаёт нижнюю строку состояния.
     *
     * @return панель состояния
     */
    private HBox buildStatusBar() {
        HBox bar = new HBox(10, statusLabel, new javafx.scene.layout.Region(), progress);
        HBox.setHgrow(bar.getChildren().get(1), Priority.ALWAYS);
        bar.setPadding(new Insets(8, 12, 10, 12));
        bar.setAlignment(Pos.CENTER_LEFT);
        return bar;
    }

    /**
     * Привязывает действия кнопок панели.
     */
    private void bindActions() {
        form.onChooseInput(this::chooseInputFile);
        form.onChooseOutput(this::chooseOutputFile);
        form.onAnalyze(() -> runAnalysis(false));
        form.onSave(this::saveResult);
        form.onOpenFolder(this::openOutputFolder);
        form.onOrderingChanged(this::changeOrdering);
    }

    /**
     * Настраивает таблицы результатов.
     */
    private void configureTables() {
        TableColumn<TableRows.StatisticRow, String> nameColumn = new TableColumn<>("Показатель");
        nameColumn.setCellValueFactory(data -> new ReadOnlyStringWrapper(data.getValue().name()));
        nameColumn.setPrefWidth(320);
        TableColumn<TableRows.StatisticRow, String> valueColumn = new TableColumn<>("Значение");
        valueColumn.setCellValueFactory(data -> new ReadOnlyStringWrapper(data.getValue().value()));
        valueColumn.setPrefWidth(160);
        TableColumn<TableRows.StatisticRow, String> shareColumn = new TableColumn<>("Доля от группы");
        shareColumn.setCellValueFactory(data -> new ReadOnlyStringWrapper(data.getValue().share()));
        shareColumn.setPrefWidth(160);
        summaryTable.getColumns().setAll(List.of(nameColumn, valueColumn, shareColumn));
        summaryTable.setPlaceholder(new Label("Результаты анализа появятся здесь"));

        TableColumn<TableRows.StudentRow, String> numberColumn = new TableColumn<>("№");
        numberColumn.setCellValueFactory(data -> new ReadOnlyStringWrapper(
                String.valueOf(data.getValue().number())));
        numberColumn.setPrefWidth(60);
        TableColumn<TableRows.StudentRow, String> fullNameColumn = new TableColumn<>("ФИО");
        fullNameColumn.setCellValueFactory(data -> new ReadOnlyStringWrapper(data.getValue().fullName()));
        fullNameColumn.setPrefWidth(360);
        TableColumn<TableRows.StudentRow, String> gradeColumn = new TableColumn<>("Оценка");
        gradeColumn.setCellValueFactory(data -> new ReadOnlyStringWrapper(data.getValue().grade()));
        gradeColumn.setPrefWidth(120);
        TableColumn<TableRows.StudentRow, String> categoryColumn = new TableColumn<>("Категория");
        categoryColumn.setCellValueFactory(data -> new ReadOnlyStringWrapper(data.getValue().category()));
        categoryColumn.setPrefWidth(200);
        studentsTable.getColumns().setAll(
                List.of(numberColumn, fullNameColumn, gradeColumn, categoryColumn));
        studentsTable.setPlaceholder(new Label("Список студентов появится после анализа"));
    }

    /**
     * Создаёт текст, выделенный полужирным.
     *
     * @param text текст
     * @return надпись
     */
    private static Label bold(String text) {
        Label label = new Label(text);
        label.setStyle("-fx-font-weight: bold;");
        return label;
    }

    /**
     * Открывает диалог выбора отчётной ведомости.
     */
    private void chooseInputFile() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Выберите отчётную ведомость");
        chooser.getExtensionFilters().addAll(
                new FileChooser.ExtensionFilter("Книги Excel", "*.xlsx", "*.xlsm", "*.xls"),
                new FileChooser.ExtensionFilter("Все файлы", "*.*"));
        File file = chooser.showOpenDialog(stage);
        if (file != null) {
            state.selectInput(file);
            form.setInputPath(file.getAbsolutePath());
            form.setOutputPath(state.output() == null ? "" : state.output().getAbsolutePath());
            form.setSaveEnabled(false);
            appendLog("Выбрана ведомость: " + file.getName());
        }
    }

    /**
     * Открывает диалог выбора файла результата.
     */
    private void chooseOutputFile() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Куда сохранить результат");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Книги Excel", "*.xlsx"));
        File current = state.output();
        if (current != null && current.getParentFile() != null && current.getParentFile().isDirectory()) {
            chooser.setInitialDirectory(current.getParentFile());
            chooser.setInitialFileName(current.getName());
        }
        File file = chooser.showSaveDialog(stage);
        if (file != null) {
            File target = file.getName().toLowerCase(Locale.ROOT).endsWith(".xlsx")
                    ? file
                    : new File(file.getParentFile(), file.getName() + ".xlsx");
            state.selectOutput(target);
            form.setOutputPath(target.getAbsolutePath());
        }
    }

    /**
     * Меняет порядок вывода студентов и при наличии данных повторяет анализ.
     *
     * @param mode выбранный режим сортировки
     */
    private void changeOrdering(OrderingMode mode) {
        state.setOrdering(mode);
        if (state.input() != null && result != null) {
            runAnalysis(true);
        }
    }

    /**
     * Открывает папку с файлом результата.
     */
    private void openOutputFolder() {
        File output = state.output();
        if (output == null) {
            showWarning("Не указан файл", "Укажите файл для сохранения результатов.");
            return;
        }
        openFolder(output.getAbsoluteFile().getParentFile());
    }

    /**
     * Запускает анализ ведомости в фоновом потоке.
     *
     * @param silent {@code true}, если новые результаты заменяют старые без записи файла
     */
    private void runAnalysis(boolean silent) {
        String path = form.inputPath();
        if (path == null || path.isBlank()) {
            showWarning("Не выбрана ведомость", "Укажите путь к отчётной ведомости.");
            return;
        }
        File input = new File(path.strip());
        state.selectOutput(form.outputPath() == null || form.outputPath().isBlank()
                ? null
                : new File(form.outputPath().strip()));
        setBusy(true, "Выполняется анализ ведомости…");
        clearLog();
        Thread worker = new Thread(() -> {
            try {
                ReportService.Result analyzed = service.analyze(input, state.ordering());
                File output = state.output();
                if (output != null) {
                    service.validateOutput(input, output);
                    analyzed = service.analyzeAndWrite(input, state.ordering(), output);
                }
                ReportService.Result finalResult = analyzed;
                File finalOutput = output;
                Platform.runLater(() -> showResults(finalResult, finalOutput, silent));
            } catch (ApplicationException exception) {
                LOG.error("Ошибка анализа в графическом режиме: {}", exception.getMessage());
                Platform.runLater(() -> {
                    setBusy(false, "Ошибка анализа");
                    showError("Не удалось проанализировать ведомость", exception.getMessage());
                });
            } catch (RuntimeException unexpected) {
                LOG.error("Непредвиденная ошибка в графическом режиме", unexpected);
                Platform.runLater(() -> {
                    setBusy(false, "Ошибка анализа");
                    showError("Непредвиденная ошибка", String.valueOf(unexpected.getMessage()));
                });
            }
        }, "analysis-worker");
        worker.setDaemon(true);
        worker.start();
    }

    /**
     * Показывает результаты анализа в окне.
     *
     * @param analyzed разобранная ведомость и результаты анализа
     * @param output   файл результата или {@code null}
     * @param silent   {@code true}, если анализ выполнен без действий пользователя
     */
    private void showResults(ReportService.Result analyzed, File output, boolean silent) {
        this.result = analyzed;
        state.setHasResults(true);
        summaryTable.setItems(FXCollections.observableArrayList(
                TableRows.summary(analyzed.report())));
        studentsTable.setItems(FXCollections.observableArrayList(
                TableRows.students(analyzed.report())));
        replaceChartTab(analyzed);
        form.setSaveEnabled(true);

        appendLog("Ведомость: " + analyzed.parsed().sourceFile()
                + " (лист «" + analyzed.parsed().sheetName() + "»)");
        appendLog("Дисциплина: " + analyzed.report().subject()
                + ", группа: " + analyzed.report().groupName());
        appendLog("Дата ведомости: " + analyzed.report().date().describe());
        appendLog("Порядок вывода: " + analyzed.ordering().title());
        appendLog("Студентов обработано: " + analyzed.report().totalStudents()
                + ", средний балл: " + analyzed.report().averageScoreFormatted());
        if (analyzed.hasWarnings()) {
            appendLog("Пропущено строк: " + analyzed.warnings().size()
                    + " — подробности на листе «"
                    + ru.spbgut.coursework.excel.ExcelReportWriter.ERRORS_SHEET + "»");
        }
        if (output != null) {
            appendLog("Результат сохранён: " + output.getAbsolutePath());
            showInfo("Анализ выполнен",
                    "Ведомость проанализирована, результат сохранён:" + System.lineSeparator()
                            + output.getAbsolutePath());
        } else if (!silent) {
            appendLog("Файл результата не указан: нажмите «Сохранить результат».");
        }
        setBusy(false, "Анализ завершён: студентов " + analyzed.report().totalStudents()
                + ", средний балл " + analyzed.report().averageScoreFormatted());
    }

    /**
     * Заменяет вкладку с диаграммами.
     *
     * @param analyzed результаты анализа
     */
    private void replaceChartTab(ReportService.Result analyzed) {
        resultTabs.getTabs().removeIf(tab -> "Диаграммы".equals(tab.getText()));
        resultTabs.getTabs().add(ChartView.createTab(analyzed.report()));
    }

    /**
     * Сохраняет результаты анализа в файл.
     */
    private void saveResult() {
        if (result == null) {
            showWarning("Нет результатов", "Сначала выполните анализ ведомости.");
            return;
        }
        String path = form.outputPath();
        if (path == null || path.isBlank()) {
            showWarning("Не указан файл", "Укажите файл для сохранения результатов.");
            return;
        }
        setBusy(true, "Сохранение результатов…");
        File target = new File(path.strip());
        try {
            service.validateOutput(new File(form.inputPath().strip()), target);
            service.save(result, target);
        } catch (ApplicationException exception) {
            LOG.error("Не удалось сохранить результаты: {}", exception.getMessage());
            setBusy(false, "Ошибка сохранения");
            showError("Не удалось сохранить файл", exception.getMessage());
            return;
        } catch (RuntimeException unexpected) {
            LOG.error("Непредвиденная ошибка при сохранении", unexpected);
            setBusy(false, "Ошибка сохранения");
            showError("Непредвиденная ошибка", String.valueOf(unexpected.getMessage()));
            return;
        }
        setBusy(false, "Результат сохранён: " + new File(path.strip()).getName());
        appendLog("Результат сохранён: " + new File(path.strip()).getAbsolutePath());
        showInfo("Готово", "Результаты сохранены в файл:" + System.lineSeparator()
                + new File(path.strip()).getAbsolutePath());
    }

    /**
     * Открывает папку с файлом результата.
     *
     * @param directory каталог
     */
    private void openFolder(File directory) {
        if (directory == null) {
            return;
        }
        HostServices services = getHostServices();
        try {
            services.showDocument(directory.toURI().toString());
            appendLog("Открыта папка: " + directory.getAbsolutePath());
        } catch (RuntimeException broken) {
            LOG.warn("Не удалось открыть папку: {}", broken.getMessage());
            appendLog("Не удалось открыть папку: " + broken.getMessage());
        }
    }

    /**
     * Блокирует или разблокирует элементы управления на время операции.
     *
     * @param busy   признак выполнения операции
     * @param status текст в строке состояния
     */
    private void setBusy(boolean busy, String status) {
        progress.setVisible(busy);
        statusLabel.setText(status);
        logArea.setDisable(false);
    }

    /**
     * Добавляет строку в журнал окна.
     *
     * @param message сообщение
     */
    private void appendLog(String message) {
        logArea.appendText(message + System.lineSeparator());
    }

    /**
     * Очищает журнал окна.
     */
    private void clearLog() {
        logArea.clear();
    }

    /**
     * Показывает предупреждение.
     *
     * @param title   заголовок
     * @param message текст
     */
    private void showWarning(String title, String message) {
        show(Alert.AlertType.WARNING, title, message);
    }

    /**
     * Показывает информационное сообщение.
     *
     * @param title   заголовок
     * @param message текст
     */
    private void showInfo(String title, String message) {
        show(Alert.AlertType.INFORMATION, title, message);
    }

    /**
     * Показывает сообщение об ошибке.
     *
     * @param title   заголовок
     * @param message текст
     */
    private void showError(String title, String message) {
        show(Alert.AlertType.ERROR, title, message);
    }

    /**
     * Показывает диалоговое окно.
     *
     * @param type    тип окна
     * @param title   заголовок
     * @param message текст
     */
    private void show(Alert.AlertType type, String title, String message) {
        Alert alert = new Alert(type, message == null ? "" : message, ButtonType.OK);
        alert.setTitle(title);
        alert.setHeaderText(title);
        alert.initOwner(stage);
        Optional<ButtonType> ignored = alert.showAndWait();
        if (ignored.isEmpty()) {
            LOG.debug("Диалоговое окно закрыто без выбора");
        }
    }
}
