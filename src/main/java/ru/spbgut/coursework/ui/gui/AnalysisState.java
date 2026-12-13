package ru.spbgut.coursework.ui.gui;

import java.io.File;

import ru.spbgut.coursework.model.OrderingMode;

/**
 * Состояние графического окна: выбранные файлы, режим сортировки и результаты
 * последнего анализа.
 *
 * <p>Класс не зависит от JavaFX, поэтому его поведение проверяется
 * модульными тестами: подбор имени файла результата, смена порядка вывода и
 * очистка устаревших результатов при выборе нового файла.</p>
 */
final class AnalysisState {

    private File input;
    private File output;
    private OrderingMode ordering = OrderingMode.SOURCE;
    private boolean hasResults;

    /**
     * Выбирает исходную ведомость и предлагает новое имя файла результата.
     *
     * @param file выбранная ведомость
     */
    void selectInput(File file) {
        this.input = file;
        this.output = file == null ? null : defaultOutput(file);
        this.hasResults = false;
    }

    /**
     * Указывает файл результата вручную.
     *
     * @param file файл результата или {@code null}
     */
    void selectOutput(File file) {
        this.output = file;
    }

    /**
     * Меняет порядок вывода студентов.
     *
     * @param mode новый режим сортировки
     */
    void setOrdering(OrderingMode mode) {
        this.ordering = mode == null ? OrderingMode.SOURCE : mode;
        this.hasResults = false;
    }

    /**
     * Отмечает, что результаты анализа получены (или устарели).
     *
     * @param value {@code true}, если в окне показаны свежие результаты
     */
    void setHasResults(boolean value) {
        this.hasResults = value;
    }

    /**
     * Выбранная ведомость.
     *
     * @return файл ведомости или {@code null}
     */
    File input() {
        return input;
    }

    /**
     * Файл результата.
     *
     * @return файл результата или {@code null}
     */
    File output() {
        return output;
    }

    /**
     * Текущий порядок вывода студентов.
     *
     * @return режим сортировки
     */
    OrderingMode ordering() {
        return ordering;
    }

    /**
     * Признак наличия свежих результатов.
     *
     * @return {@code true}, если результаты анализа показаны в окне
     */
    boolean hasResults() {
        return hasResults;
    }

    /**
     * Подбирает имя файла результата рядом с ведомостью.
     *
     * @param input исходная ведомость
     * @return файл с именем вида «ведомость-результат.xlsx»
     */
    static File defaultOutput(File input) {
        String name = input.getName().replaceFirst("(?i)\\.(xlsx|xlsm|xls)$", "");
        File parent = input.getAbsoluteFile().getParentFile();
        return new File(parent, name + "-результат.xlsx");
    }
}
