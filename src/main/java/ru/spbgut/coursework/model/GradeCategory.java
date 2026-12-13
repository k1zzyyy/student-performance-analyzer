package ru.spbgut.coursework.model;

/**
 * Категории успеваемости, по которым ведётся статистика группы.
 *
 * <p>Порядок констант определяет порядок строк в сводной таблице отчёта и
 * порядок столбцов на диаграмме.</p>
 */
public enum GradeCategory {

    /** Отличники — итоговая оценка 5. */
    EXCELLENT("Отличники", "ФИО (оценка 5)"),

    /** Хорошисты — итоговая оценка 4. */
    GOOD("Хорошисты", "ФИО (оценка 4)"),

    /** Троечники — итоговая оценка 3. */
    SATISFACTORY("Троечники", "ФИО (оценка 3)"),

    /** Двоечники — итоговая оценка 2. */
    UNSATISFACTORY("Двоечники", "ФИО (оценка 2)"),

    /** Студенты, не допущенные к экзамену. */
    NOT_ADMITTED("Не допущены", "ФИО (не допущен)");

    private final String title;
    private final String listTitle;

    /**
     * Создаёт категорию с заголовками для отчёта.
     *
     * @param title     заголовок строки сводной таблицы
     * @param listTitle заголовок столбца со списком студентов
     */
    GradeCategory(String title, String listTitle) {
        this.title = title;
        this.listTitle = listTitle;
    }

    /**
     * Заголовок категории для сводной таблицы.
     *
     * @return название категории
     */
    public String title() {
        return title;
    }

    /**
     * Заголовок столбца со списком студентов категории.
     *
     * @return подпись вида «ФИО (оценка 5)»
     */
    public String listTitle() {
        return listTitle;
    }

    /**
     * Итоговая оценка, соответствующая категории.
     *
     * @return оценка либо пометка «не допущен» вместо числовой оценки
     */
    public Grade grade() {
        return switch (this) {
            case EXCELLENT -> Grade.EXCELLENT;
            case GOOD -> Grade.GOOD;
            case SATISFACTORY -> Grade.SATISFACTORY;
            case UNSATISFACTORY -> Grade.UNSATISFACTORY;
            case NOT_ADMITTED -> Grade.NOT_ADMITTED;
        };
    }
}
