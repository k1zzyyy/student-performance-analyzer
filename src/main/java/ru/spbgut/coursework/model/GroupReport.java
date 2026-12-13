package ru.spbgut.coursework.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.OptionalInt;
import java.util.stream.Collectors;

/**
 * Результаты анализа успеваемости группы.
 *
 * <p>Объект неизменяемый. Он содержит количество студентов в каждой категории,
 * средний балл группы по предмету, максимальную оценку, упорядоченный список
 * студентов, ФИО студентов по категориям (для вывода в отдельных столбцах) и
 * замечания по исходной ведомости.</p>
 */
public final class GroupReport {

    private final String subject;
    private final String groupName;
    private final CalendarDate date;
    private final List<StudentRecord> records;
    private final Map<GradeCategory, Integer> counts;
    private final Map<GradeCategory, List<String>> names;
    private final List<String> warnings;

    /**
     * Создаёт отчёт по готовым данным.
     *
     * @param subject   название дисциплины
     * @param groupName название группы
     * @param date      дата ведомости и сведения календаря
     * @param records   записи ведомости
     * @param counts    количество студентов в каждой категории
     * @param names     ФИО студентов по категориям
     * @param warnings  замечания по исходному файлу
     */
    private GroupReport(String subject, String groupName, CalendarDate date,
                        List<StudentRecord> records,
                        Map<GradeCategory, Integer> counts,
                        Map<GradeCategory, List<String>> names,
                        List<String> warnings) {
        this.subject = subject;
        this.groupName = groupName;
        this.date = date;
        this.records = List.copyOf(records);
        this.counts = Collections.unmodifiableMap(new EnumMap<>(counts));
        this.names = Collections.unmodifiableMap(new EnumMap<>(names));
        this.warnings = List.copyOf(warnings);
    }

    /**
     * Создаёт отчёт на основе готовых данных.
     *
     * @param subject   название дисциплины
     * @param groupName название группы
     * @param date      дата ведомости или {@code null}
     * @param records   записи ведомости
     * @param counts    счётчики по категориям
     * @param names     ФИО по категориям
     * @param warnings  замечания по исходному файлу
     * @return неизменяемый отчёт
     */
    public static GroupReport of(String subject, String groupName, CalendarDate date,
                                 List<StudentRecord> records,
                                 Map<GradeCategory, Integer> counts,
                                 Map<GradeCategory, List<String>> names,
                                 List<String> warnings) {
        return new GroupReport(subject, groupName,
                date == null ? CalendarDate.of(null) : date,
                records, counts, names, warnings);
    }

    /**
     * Название дисциплины.
     *
     * @return дисциплина или текст «не указана»
     */
    public String subject() {
        return subject;
    }

    /**
     * Название учебной группы.
     *
     * @return группа или текст «не указана»
     */
    public String groupName() {
        return groupName;
    }

    /**
     * Дата ведомости и сведения календаря.
     *
     * @return дата ведомости
     */
    public CalendarDate date() {
        return date;
    }

    /**
     * Все записи ведомости в порядке, заданном пользователем.
     *
     * @return неизменяемый список записей
     */
    public List<StudentRecord> records() {
        return records;
    }

    /**
     * Количество студентов в категории.
     *
     * @param category категория успеваемости
     * @return количество студентов
     */
    public int count(GradeCategory category) {
        return counts.getOrDefault(category, 0);
    }

    /**
     * Счётчики по всем категориям.
     *
     * @return карта «категория — количество»
     */
    public Map<GradeCategory, Integer> counts() {
        return counts;
    }

    /**
     * ФИО студентов категории в алфавитном порядке.
     *
     * @param category категория успеваемости
     * @return неизменяемый список ФИО
     */
    public List<String> names(GradeCategory category) {
        return names.getOrDefault(category, List.of());
    }

    /**
     * Количество отличников.
     *
     * @return количество студентов с оценкой 5
     */
    public int excellentCount() {
        return count(GradeCategory.EXCELLENT);
    }

    /**
     * Количество хорошистов.
     *
     * @return количество студентов с оценкой 4
     */
    public int goodCount() {
        return count(GradeCategory.GOOD);
    }

    /**
     * Количество троечников.
     *
     * @return количество студентов с оценкой 3
     */
    public int satisfactoryCount() {
        return count(GradeCategory.SATISFACTORY);
    }

    /**
     * Количество двоечников.
     *
     * @return количество студентов с оценкой 2
     */
    public int unsatisfactoryCount() {
        return count(GradeCategory.UNSATISFACTORY);
    }

    /**
     * Количество студентов, не допущенных к экзамену.
     *
     * @return количество студентов без числовой оценки
     */
    public int notAdmittedCount() {
        return count(GradeCategory.NOT_ADMITTED);
    }

    /**
     * Общее количество студентов в обработанной ведомости.
     *
     * @return размер списка записей
     */
    public int totalStudents() {
        return records.size();
    }

    /**
     * Количество студентов, допущенных к экзамену (с числовой оценкой).
     *
     * @return количество студентов с оценкой 2–5
     */
    public long admittedCount() {
        return records.stream().filter(StudentRecord::admitted).count();
    }

    /**
     * Средний балл группы по предмету.
     *
     * <p>Рассчитывается только по студентам с числовой оценкой; студенты,
     * не допущенные к экзамену, в расчёт не входят.</p>
     *
     * @return средний балл либо пустое значение, если числовых оценок нет
     */
    public OptionalDouble averageScore() {
        return records.stream()
                .filter(StudentRecord::admitted)
                .mapToInt(StudentRecord::score)
                .average();
    }

    /**
     * Средний балл группы, округлённый до двух знаков.
     *
     * @return строка со средним баллом, например «4,12», или «—», если оценок нет
     */
    public String averageScoreFormatted() {
        return averageScore().isPresent()
                ? formatNumber(averageScore().getAsDouble())
                : "—";
    }

    /**
     * Средний балл в виде числа для записи в Excel.
     *
     * @return средний балл с двумя знаками либо {@code null}, если оценок нет
     */
    public Double averageScoreValue() {
        return averageScore().isPresent() ? round(averageScore().getAsDouble()) : null;
    }

    /**
     * Максимальная оценка в ведомости.
     *
     * @return максимальный балл либо пустое значение, если числовых оценок нет
     */
    public OptionalInt maxScore() {
        return records.stream()
                .filter(StudentRecord::admitted)
                .mapToInt(StudentRecord::score)
                .max();
    }

    /**
     * Максимальная оценка в виде строки для отчёта.
     *
     * @return значение максимальной оценки или «—», если числовых оценок нет
     */
    public String maxScoreFormatted() {
        return maxScore().isPresent() ? String.valueOf(maxScore().getAsInt()) : "—";
    }

    /**
     * ФИО студента с максимальной оценкой — последнего в списке.
     *
     * <p>Метод возвращает последнего студента, получившего максимальную
     * оценку, а не первого: так при сортировке по убыванию оценки
     * результат не зависит от порядка равных записей.</p>
     *
     * @return ФИО студента либо текст «—», если числовых оценок нет
     */
    public String maxScoreHolder() {
        return records.stream()
                .filter(StudentRecord::admitted)
                .max(Comparator.comparingInt(StudentRecord::score))
                .map(StudentRecord::fullName)
                .orElse("—");
    }

    /**
     * Замечания по исходному файлу (пропущенные и некорректные строки).
     *
     * @return неизменяемый список замечаний
     */
    public List<String> warnings() {
        return warnings;
    }

    /**
     * Процент студентов категории от общего числа.
     *
     * @param category категория успеваемости
     * @return доля в процентах, округлённая до двух знаков
     */
    public double sharePercent(GradeCategory category) {
        if (records.isEmpty()) {
            return 0.0;
        }
        return round(count(category) * 100.0 / records.size());
    }

    /**
     * Доля студентов категории в виде строки.
     *
     * @param category категория успеваемости
     * @return например, «27,78 %»
     */
    public String sharePercentFormatted(GradeCategory category) {
        return formatNumber(sharePercent(category)) + " %";
    }

    /**
     * ФИО студентов категории, объединённые в одну строку.
     *
     * @param category  категория успеваемости
     * @param separator разделитель между ФИО
     * @return строка с ФИО в алфавитном порядке
     */
    public String namesJoined(GradeCategory category, String separator) {
        return names(category).stream().collect(Collectors.joining(separator));
    }

    /**
     * Полный список студентов по категориям с количеством и ФИО.
     *
     * @return например, «Отличники (5): Иванов И. И.; Петров П. П.»
     */
    public List<String> categorySummaryLines() {
        return Arrays.stream(GradeCategory.values())
                .map(category -> category.title() + " (" + count(category) + "): "
                        + (names(category).isEmpty() ? "нет студентов" : namesJoined(category, "; ")))
                .toList();
    }

    /**
     * Округляет значение до двух знаков после запятой.
     *
     * @param value исходное значение
     * @return округлённое значение
     */
    private static double round(double value) {
        return BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP).doubleValue();
    }

    /**
     * Форматирует число с двумя знаками после запятой и запятой как разделителем.
     *
     * @param value исходное значение
     * @return строка вида «4,12»
     */
    private static String formatNumber(double value) {
        return BigDecimal.valueOf(value)
                .setScale(2, RoundingMode.HALF_UP)
                .toPlainString()
                .replace('.', ',');
    }

    /**
     * Возвращает средний балл в виде значения, удобного для печати.
     *
     * @return строковое представление среднего балла
     */
    @Override
    public String toString() {
        return "Итоги analysis: группа " + groupName + ", студентов " + totalStudents()
                + ", средний балл " + averageScoreFormatted();
    }

    /**
     * Возвращает признак того, что в отчёте есть студенты.
     *
     * @return {@code true}, если список записей не пуст
     */
    public boolean isEmpty() {
        return records.isEmpty();
    }

    /**
     * Возвращает список записей, соответствующих категории.
     *
     * @param category категория успеваемости
     * @return неизменяемый список записей категории
     */
    public List<StudentRecord> recordsOf(GradeCategory category) {
        return records.stream()
                .filter(record -> record.category() == category)
                .toList();
    }

    /**
     * Проверяет, допущен ли хотя бы один студент.
     *
     * @return {@code true}, если есть студенты с числовой оценкой
     */
    public boolean hasAdmittedStudents() {
        return records.stream().anyMatch(StudentRecord::admitted);
    }

    /**
     * Возвращает порядковый номер студента в списке.
     *
     * @param record запись студента
     * @return номер в диапазоне от 1 до числа студентов или пустое значение
     */
    public Optional<Integer> rankOf(StudentRecord record) {
        int index = records.indexOf(record);
        return index < 0 ? Optional.empty() : Optional.of(index + 1);
    }
}
