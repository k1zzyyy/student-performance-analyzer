package ru.spbgut.coursework.excel;

import java.util.List;

import org.apache.poi.ss.util.CellReference;

import ru.spbgut.coursework.model.CalendarDate;
import ru.spbgut.coursework.model.OrderingMode;
import ru.spbgut.coursework.model.ParsedStudent;

/**
 * Результат разбора отчётной ведомости.
 *
 * @param subject          название дисциплины, найденное в шапке ведомости
 * @param groupName        название группы, найденное в шапке ведомости
 * @param date             дата ведомости и сведения производственного календаря
 * @param students         успешно разобранные строки
 * @param errors           описание пропущенных и некорректных строк
 * @param sourceFile       имя исходного файла
 * @param sheetName        лист, из которого взята таблица
 * @param headerRow        номер строки шапки (с единицы)
 * @param fullNameColumn   номер колонки с ФИО (с единицы)
 * @param gradeColumn      номер колонки с итоговой оценкой (с единицы)
 * @param extraGradeColumn номер колонки с дополнительной оценкой (с единицы); 0 — колонки нет
 */
public record ParsedWorkbook(String subject,
                             String groupName,
                             CalendarDate date,
                             List<ParsedStudent> students,
                             List<String> errors,
                             String sourceFile,
                             String sheetName,
                             int headerRow,
                             int fullNameColumn,
                             int gradeColumn,
                             int extraGradeColumn) {

    /**
     * Создаёт неизменяемый результат разбора, подставляя значения по умолчанию.
     */
    public ParsedWorkbook {
        if (students == null) {
            throw new IllegalArgumentException("список студентов не может быть пустым");
        }
        students = List.copyOf(students);
        errors = errors == null ? List.of() : List.copyOf(errors);
        subject = subject == null || subject.isBlank() ? "не указана" : subject.strip();
        groupName = groupName == null || groupName.isBlank() ? "не указана" : groupName.strip();
        date = date == null ? CalendarDate.of(null) : date;
        sourceFile = sourceFile == null ? "" : sourceFile;
        sheetName = sheetName == null ? "" : sheetName;
    }

    /**
     * Признак наличия хотя бы одной корректной записи.
     *
     * @return {@code true}, если найдена хотя бы одна строка с оценкой
     */
    public boolean hasStudents() {
        return !students.isEmpty();
    }

    /**
     * Признак наличия дополнительной колонки с оценками.
     *
     * @return {@code true}, если в ведомости есть второй столбец оценок
     */
    public boolean hasExtraGradeColumn() {
        return extraGradeColumn > 0;
    }

    /**
     * Описание расположения таблицы на листе.
     *
     * @return строка вида «шапка в строке 5, колонка ФИО — B, колонка оценки — D»
     */
    public String layoutDescription() {
        StringBuilder text = new StringBuilder("шапка в строке ").append(headerRow)
                .append(", колонка ФИО — ").append(columnLetter(fullNameColumn))
                .append(", колонка оценки — ").append(columnLetter(gradeColumn));
        if (hasExtraGradeColumn()) {
            text.append(", дополнительная оценка — ").append(columnLetter(extraGradeColumn));
        }
        return text.toString();
    }

    /**
     * Возвращает копию результата с другим порядком студентов.
     *
     * @param mode режим сортировки
     * @return новый результат разбора с упорядоченным списком строк
     */
    public ParsedWorkbook withOrdering(OrderingMode mode) {
        OrderingMode ordering = mode == null ? OrderingMode.SOURCE : mode;
        List<ParsedStudent> ordered = students.stream()
                .sorted((first, second) -> ordering.comparator().compare(
                        first.toStudentRecord(), second.toStudentRecord()))
                .toList();
        return new ParsedWorkbook(subject, groupName, date, ordered, errors, sourceFile,
                sheetName, headerRow, fullNameColumn, gradeColumn, extraGradeColumn);
    }

    /**
     * Буквенное обозначение колонки Excel.
     *
     * @param columnIndex номер колонки с единицы
     * @return буква колонки или «—» для несуществующей колонки
     */
    private static String columnLetter(int columnIndex) {
        return columnIndex <= 0
                ? "—"
                : CellReference.convertNumToColString(columnIndex - 1);
    }
}
