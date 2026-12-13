package ru.spbgut.coursework.analysis;

import java.util.Arrays;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import ru.spbgut.coursework.excel.ParsedWorkbook;
import ru.spbgut.coursework.model.CalendarDate;
import ru.spbgut.coursework.model.GradeCategory;
import ru.spbgut.coursework.model.GroupReport;
import ru.spbgut.coursework.model.OrderingMode;
import ru.spbgut.coursework.model.ParsedStudent;
import ru.spbgut.coursework.model.StudentRecord;

/**
 * Анализ успеваемости группы по разобранной ведомости.
 *
 * <p>По требованиям задания вычисляются:</p>
 * <ul>
 *   <li>количество отличников, хорошистов и троечников;</li>
 *   <li>средний балл группы по предмету;</li>
 *   <li>ФИО студентов, получивших 5, 4 и 3 (для записи в отдельные столбцы);</li>
 *   <li>ФИО студентов, не допущенных к экзамену;</li>
 *   <li>максимальная оценка в ведомости и ФИО студента, получившего её;</li>
 *   <li>дата ведомости и сведения производственного календаря.</li>
 * </ul>
 *
 * <p>Группировка, фильтрация и поиск в коллекциях выполнены средствами
 * Stream API.</p>
 */
public final class PerformanceAnalyzer {

    private static final Logger LOG = LogManager.getLogger(PerformanceAnalyzer.class);

    /**
     * Анализирует ведомость в порядке записей.
     *
     * @param students разобранные строки ведомости
     * @param warnings замечания по исходному файлу
     * @return результаты анализа
     * @throws IllegalArgumentException если список записей пуст
     */
    public GroupReport analyze(List<ParsedStudent> students, List<String> warnings) {
        return analyze(students, warnings, OrderingMode.SOURCE);
    }

    /**
     * Анализирует ведомость с заданным порядком студентов.
     *
     * @param students разобранные строки ведомости
     * @param warnings замечания по исходному файлу
     * @param ordering режим сортировки студентов
     * @return результаты анализа
     * @throws IllegalArgumentException если список записей пуст
     */
    public GroupReport analyze(List<ParsedStudent> students, List<String> warnings,
                               OrderingMode ordering) {
        if (students == null || students.isEmpty()) {
            throw new IllegalArgumentException("Для анализа нужна хотя бы одна запись ведомости");
        }
        return analyze(students, warnings, ordering, null, null, null);
    }

    /**
     * Анализирует ведомость с указанием заголовочных сведений.
     *
     * @param students  разобранные строки ведомости
     * @param warnings  замечания по исходному файлу
     * @param ordering  режим сортировки студентов
     * @param parsed    разобранная книга (может быть {@code null})
     * @return результаты анализа
     * @throws IllegalArgumentException если список записей пуст
     */
    public GroupReport analyze(List<ParsedStudent> students, List<String> warnings,
                               OrderingMode ordering, ParsedWorkbook parsed) {
        String subject = parsed == null ? null : parsed.subject();
        String group = parsed == null ? null : parsed.groupName();
        CalendarDate date = parsed == null ? null : parsed.date();
        return analyze(students, warnings, ordering, subject, group, date);
    }

    /**
     * Анализирует ведомость с полным набором заголовочных сведений.
     *
     * @param students  разобранные строки ведомости
     * @param warnings  замечания по исходному файлу
     * @param ordering  режим сортировки студентов
     * @param subject   название дисциплины
     * @param groupName название группы
     * @param date      дата ведомости
     * @return результаты анализа
     * @throws IllegalArgumentException если список записей пуст
     */
    public GroupReport analyze(List<ParsedStudent> students, List<String> warnings,
                               OrderingMode ordering, String subject, String groupName,
                               CalendarDate date) {
        if (students == null || students.isEmpty()) {
            throw new IllegalArgumentException("Для анализа нужна хотя бы одна запись ведомости");
        }
        OrderingMode mode = ordering == null ? OrderingMode.SOURCE : ordering;
        List<StudentRecord> records = orderedRecords(students, mode);
        Map<GradeCategory, Integer> counts = countByCategory(records);
        Map<GradeCategory, List<String>> names = groupNames(records);
        GroupReport report = GroupReport.of(
                subject == null || subject.isBlank() ? "не указана" : subject,
                groupName == null || groupName.isBlank() ? "не указана" : groupName,
                date, records, counts, names, warnings == null ? List.of() : warnings);
        LOG.info("Анализ завершён: студентов {}, средний балл {}, максимум {}, пропущено строк {}",
                report.totalStudents(), report.averageScoreFormatted(),
                report.maxScoreFormatted(), report.warnings().size());
        LOG.debug("Распределение по категориям: {}", counts);
        LOG.debug("Порядок вывода студентов: {}", mode.title());
        return report;
    }

    /**
     * Приводит записи ведомости к записям студентов и сортирует их.
     *
     * @param students разобранные строки
     * @param ordering режим сортировки
     * @return неизменяемый упорядоченный список записей
     */
    public List<StudentRecord> orderedRecords(List<ParsedStudent> students, OrderingMode ordering) {
        return students.stream()
                .map(ParsedStudent::toStudentRecord)
                .collect(Collectors.toList())
                .stream()
                .sorted((ordering == null ? OrderingMode.SOURCE : ordering).comparator())
                .toList();
    }

    /**
     * Группирует записи по категориям и считает количество студентов.
     *
     * @param records записи ведомости
     * @return карта «категория — количество» для всех категорий
     */
    public Map<GradeCategory, Integer> countByCategory(List<StudentRecord> records) {
        Map<GradeCategory, Long> grouped = records.stream()
                .collect(Collectors.groupingBy(StudentRecord::category, Collectors.counting()));
        Map<GradeCategory, Integer> counts = new EnumMap<>(GradeCategory.class);
        Arrays.stream(GradeCategory.values()).forEach(category ->
                counts.put(category, grouped.getOrDefault(category, 0L).intValue()));
        return counts;
    }

    /**
     * Формирует списки ФИО по категориям в алфавитном порядке.
     *
     * @param records записи ведомости
     * @return карта «категория — отсортированный список ФИО»
     */
    public Map<GradeCategory, List<String>> groupNames(List<StudentRecord> records) {
        Map<GradeCategory, List<String>> names = new EnumMap<>(GradeCategory.class);
        Arrays.stream(GradeCategory.values()).forEach(category -> {
            List<String> categoryNames = records.stream()
                    .filter(record -> record.category() == category)
                    .map(StudentRecord::fullName)
                    .sorted(Comparator.comparing(name -> name.toLowerCase(Locale.ROOT)))
                    .toList();
            names.put(category, categoryNames);
        });
        return names;
    }
}
