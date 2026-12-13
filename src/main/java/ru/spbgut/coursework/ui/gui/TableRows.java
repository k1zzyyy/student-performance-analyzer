package ru.spbgut.coursework.ui.gui;

import java.util.ArrayList;
import java.util.List;

import ru.spbgut.coursework.model.GradeCategory;
import ru.spbgut.coursework.model.GroupReport;
import ru.spbgut.coursework.model.StudentRecord;

/**
 * Строки таблиц графического окна.
 *
 * <p>Преобразует результаты анализа в простые строки для таблиц JavaFX.
 * Класс не зависит от JavaFX и проверяется модульными тестами: количество
 * студентов, средний балл и максимальная оценка в строках статистики
 * совпадают с результатами анализа.</p>
 */
final class TableRows {

    private TableRows() {
    }

    /**
     * Формирует строки таблицы статистики.
     *
     * @param report результаты анализа
     * @return строки вида «Отличники — 5 — 25,00 %»
     */
    static List<StatisticRow> summary(GroupReport report) {
        List<StatisticRow> rows = new ArrayList<>();
        for (GradeCategory category : GradeCategory.values()) {
            rows.add(new StatisticRow(category.title(),
                    String.valueOf(report.count(category)),
                    report.sharePercentFormatted(category)));
        }
        rows.add(new StatisticRow("Всего студентов", String.valueOf(report.totalStudents()), "—"));
        rows.add(new StatisticRow("Средний балл группы", report.averageScoreFormatted(), "—"));
        rows.add(new StatisticRow("Максимальная оценка", report.maxScoreFormatted(), "—"));
        rows.add(new StatisticRow("Допущено к экзамену", String.valueOf(report.admittedCount()), "—"));
        return rows;
    }

    /**
     * Формирует строки таблицы студентов.
     *
     * @param report результаты анализа
     * @return строки списка студентов в порядке отчёта
     */
    static List<StudentRow> students(GroupReport report) {
        List<StudentRow> rows = new ArrayList<>();
        int index = 0;
        for (StudentRecord record : report.records()) {
            index++;
            rows.add(new StudentRow(index,
                    record.fullName(),
                    record.admitted() ? String.valueOf(record.score()) : "не допущен",
                    record.category().title()));
        }
        return rows;
    }

    /**
     * Строка таблицы статистики.
     *
     * @param name     название показателя
     * @param value    значение
     * @param share    доля от группы
     */
    record StatisticRow(String name, String value, String share) {
    }

    /**
     * Строка таблицы студентов.
     *
     * @param number   порядковый номер
     * @param fullName ФИО студента
     * @param grade    оценка
     * @param category категория успеваемости
     */
    record StudentRow(int number, String fullName, String grade, String category) {
    }
}
