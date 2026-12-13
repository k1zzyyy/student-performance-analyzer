package ru.spbgut.coursework.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import ru.spbgut.coursework.analysis.PerformanceAnalyzer;

/**
 * Тесты анализа успеваемости и модели результатов.
 */
@DisplayName("Результаты анализа группы")
class GroupReportTest {

    private static final List<String> NO_WARNINGS = List.of();

    /**
     * Готовит записи для анализа: 5, 4, 4, 3, 2 и не допущенный студент.
     *
     * @return записи ведомости
     */
    private static List<ParsedStudent> sample() {
        return List.of(
                new ParsedStudent(2, "Иванов Иван Иванович", Grade.EXCELLENT, "5"),
                new ParsedStudent(3, "Петров Пётр Петрович", Grade.GOOD, "4"),
                new ParsedStudent(4, "Сидорова Анна Сергеевна", Grade.GOOD, "4"),
                new ParsedStudent(5, "Кузнецов Артём Олегович", Grade.SATISFACTORY, "3"),
                new ParsedStudent(6, "Соколов Кирилл Романович", Grade.UNSATISFACTORY, "2"),
                new ParsedStudent(7, "Егорова Дарья Олеговна", Grade.NOT_ADMITTED, "не допущен"));
    }

    /**
     * Анализирует подготовленные записи.
     *
     * @return результаты анализа
     */
    private static GroupReport analyze() {
        return new PerformanceAnalyzer().analyze(sample(), NO_WARNINGS);
    }

    /**
     * Категории считаются правильно.
     */
    @Test
    @DisplayName("Количество отличников, хорошистов и троечников")
    void countsCategories() {
        GroupReport report = analyze();
        assertEquals(1, report.excellentCount());
        assertEquals(2, report.goodCount());
        assertEquals(1, report.satisfactoryCount());
        assertEquals(1, report.unsatisfactoryCount());
        assertEquals(1, report.notAdmittedCount());
        assertEquals(6, report.totalStudents());
        assertEquals(5, report.admittedCount());
    }

    /**
     * Средний балл считается только по числовым оценкам.
     */
    @Test
    @DisplayName("Средний балл группы")
    void calculatesAverage() {
        GroupReport report = analyze();
        assertEquals(3.6, report.averageScore().getAsDouble(), 1e-9);
        assertEquals("3,60", report.averageScoreFormatted());
        assertEquals(3.6, report.averageScoreValue(), 1e-9);
    }

    /**
     * Максимальная оценка и студент, получивший её.
     */
    @Test
    @DisplayName("Максимальная оценка")
    void calculatesMaximum() {
        GroupReport report = analyze();
        assertEquals(5, report.maxScore().getAsInt());
        assertEquals("5", report.maxScoreFormatted());
        assertEquals("Иванов Иван Иванович", report.maxScoreHolder());
    }

    /**
     * Доля категорий считается от общего числа студентов.
     */
    @Test
    @DisplayName("Доля категории от группы")
    void calculatesShare() {
        GroupReport report = analyze();
        assertEquals(16.67, report.sharePercent(GradeCategory.EXCELLENT), 1e-9);
        assertEquals("16,67 %", report.sharePercentFormatted(GradeCategory.EXCELLENT));
        assertEquals(16.67, report.sharePercent(GradeCategory.NOT_ADMITTED), 1e-9);
    }

    /**
     * ФИО по категориям выводятся в алфавитном порядке.
     */
    @Test
    @DisplayName("Списки ФИО по категориям")
    void groupsNames() {
        GroupReport report = analyze();
        assertEquals(List.of("Петров Пётр Петрович", "Сидорова Анна Сергеевна"),
                report.names(GradeCategory.GOOD));
        assertEquals("Иванов Иван Иванович", report.namesJoined(GradeCategory.EXCELLENT, "; "));
        assertEquals(1, report.names(GradeCategory.NOT_ADMITTED).size());
        assertTrue(report.categorySummaryLines().get(0).startsWith("Отличники (1)"));
    }

    /**
     * Записи категории и порядковый номер студента.
     */
    @Test
    @DisplayName("Записи категории и номер студента")
    void recordsOfCategory() {
        GroupReport report = analyze();
        assertEquals(2, report.recordsOf(GradeCategory.GOOD).size());
        assertEquals(1, report.rankOf(report.records().get(0)).orElseThrow());
        assertTrue(report.hasAdmittedStudents());
        assertFalse(report.isEmpty());
    }

    /**
     * Сведения о дате ведомости передаются в отчёт.
     */
    @Test
    @DisplayName("Дата и праздник в отчёте")
    void storesDateAndHoliday() {
        CalendarDate date = CalendarDate.of(LocalDate.of(2025, 11, 4));
        List<StudentRecord> records = sample().stream().map(ParsedStudent::toStudentRecord).toList();
        GroupReport report = GroupReport.of("Дисциплина", "Группа", date, records,
                new PerformanceAnalyzer().countByCategory(records),
                new PerformanceAnalyzer().groupNames(records), NO_WARNINGS);
        assertTrue(report.date().isHoliday());
        assertEquals("День народного единства", report.date().holiday().orElseThrow());
        assertEquals("нерабочий день: День народного единства", report.date().describe());
        assertEquals("Дисциплина", report.subject());
    }

    /**
     * Обработка ведомости только из недопущенных студентов.
     */
    @Test
    @DisplayName("Средний балл отсутствует, если нет числовых оценок")
    void averageWithoutNumericGrades() {
        List<ParsedStudent> students = List.of(
                new ParsedStudent(2, "Егорова Дарья Олеговна", Grade.NOT_ADMITTED, "не допущен"));
        GroupReport report = new PerformanceAnalyzer().analyze(students, NO_WARNINGS);
        assertTrue(report.averageScore().isEmpty());
        assertEquals("—", report.averageScoreFormatted());
        assertTrue(report.maxScore().isEmpty());
        assertEquals("—", report.maxScoreFormatted());
        assertEquals("—", report.maxScoreHolder());
        assertFalse(report.hasAdmittedStudents());
    }

    /**
     * Пустой список записей является ошибкой анализа.
     */
    @Test
    @DisplayName("Анализ невозможен без записей")
    void rejectsEmptyList() {
        PerformanceAnalyzer analyzer = new PerformanceAnalyzer();
        assertThrows(IllegalArgumentException.class, () -> analyzer.analyze(List.of(), NO_WARNINGS));
        assertThrows(IllegalArgumentException.class, () -> analyzer.analyze(null, NO_WARNINGS));
    }

    /**
     * Запись студента не может существовать с пустым ФИО.
     */
    @Test
    @DisplayName("Запись студента проверяет аргументы")
    void studentRecordValidation() {
        assertThrows(IllegalArgumentException.class,
                () -> new StudentRecord("   ", Grade.EXCELLENT));
        assertThrows(NullPointerException.class,
                () -> new StudentRecord("Иванов Иван Иванович", null));
        StudentRecord record = new StudentRecord(" Иванов Иван Иванович ", Grade.GOOD);
        assertEquals("Иванов Иван Иванович", record.fullName());
        assertEquals(4, record.score());
        assertEquals(GradeCategory.GOOD, record.category());
        assertTrue(record.admitted());
    }

    /**
     * Строка ведомости хранит исходный текст оценок.
     */
    @Test
    @DisplayName("Запись разобранной строки")
    void parsedStudentExtraGrade() {
        ParsedStudent student = new ParsedStudent(2, "Иванов Иван", Grade.EXCELLENT, "5",
                Grade.GOOD, "4");
        assertTrue(student.hasExtraGrade());
        assertEquals(Grade.GOOD, student.extraGrade());
        assertEquals("4", student.extraRawGrade());
        assertFalse(new ParsedStudent(3, "Петров Пётр", Grade.GOOD, "4").hasExtraGrade());
    }
}
