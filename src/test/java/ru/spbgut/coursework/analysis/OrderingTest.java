package ru.spbgut.coursework.analysis;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import ru.spbgut.coursework.model.Grade;
import ru.spbgut.coursework.model.GroupReport;
import ru.spbgut.coursework.model.OrderingMode;
import ru.spbgut.coursework.model.ParsedStudent;
import ru.spbgut.coursework.model.StudentRecord;

/**
 * Тесты порядка вывода студентов и сортировки записей.
 */
@DisplayName("Порядок вывода студентов")
class OrderingTest {

    /**
     * Готовит записи в порядке ведомости: 3, 5, 4, не допущен.
     *
     * @return записи ведомости
     */
    private static List<ParsedStudent> sample() {
        return List.of(
                new ParsedStudent(2, "Кузнецов Артём Олегович", Grade.SATISFACTORY, "3"),
                new ParsedStudent(3, "Иванов Иван Иванович", Grade.EXCELLENT, "5"),
                new ParsedStudent(4, "Петров Пётр Петрович", Grade.GOOD, "4"),
                new ParsedStudent(5, "Егорова Дарья Олеговна", Grade.NOT_ADMITTED, "не допущен"));
    }

    /**
     * Без сортировки сохраняется порядок ведомости.
     */
    @Test
    @DisplayName("Порядок ведомости сохраняется")
    void keepsSourceOrder() {
        List<StudentRecord> records = new PerformanceAnalyzer()
                .orderedRecords(sample(), OrderingMode.SOURCE);
        assertEquals(List.of("Кузнецов Артём Олегович", "Иванов Иван Иванович",
                "Петров Пётр Петрович", "Егорова Дарья Олеговна"),
                records.stream().map(StudentRecord::fullName).toList());
    }

    /**
     * Сортировка по оценке ставит лучшие оценки первыми.
     */
    @Test
    @DisplayName("Сортировка по убыванию оценки")
    void sortsByScore() {
        List<StudentRecord> records = new PerformanceAnalyzer()
                .orderedRecords(sample(), OrderingMode.SCORE_DESC);
        assertEquals("5", String.valueOf(records.get(0).score()));
        assertEquals("4", String.valueOf(records.get(1).score()));
        assertEquals("3", String.valueOf(records.get(2).score()));
        assertEquals("Не допущен", records.get(3).grade().displayName());
    }

    /**
     * Сортировка по алфавиту.
     */
    @Test
    @DisplayName("Сортировка по алфавиту")
    void sortsByName() {
        List<StudentRecord> records = new PerformanceAnalyzer()
                .orderedRecords(sample(), OrderingMode.NAME_ASC);
        assertEquals("Егорова Дарья Олеговна", records.get(0).fullName());
        assertEquals("Петров Пётр Петрович", records.get(3).fullName());
    }

    /**
     * Режим сортировки передаётся в отчёт и не меняет статистику.
     */
    @Test
    @DisplayName("Режим сортировки не влияет на статистику")
    void orderingDoesNotChangeStatistics() {
        PerformanceAnalyzer analyzer = new PerformanceAnalyzer();
        GroupReport source = analyzer.analyze(sample(), List.of(), OrderingMode.SOURCE);
        GroupReport sorted = analyzer.analyze(sample(), List.of(), OrderingMode.SCORE_DESC);
        assertEquals(source.averageScoreFormatted(), sorted.averageScoreFormatted());
        assertEquals(source.counts(), sorted.counts());
        assertEquals("5", String.valueOf(sorted.records().get(0).score()));
    }

    /**
     * Каждому режиму соответствует понятный заголовок.
     */
    @Test
    @DisplayName("Заголовки режимов сортировки")
    void titles() {
        assertEquals(3, OrderingMode.values().length);
        assertEquals("Порядок ведомости", OrderingMode.SOURCE.title());
        assertTrue(OrderingMode.SCORE_DESC.title().contains("оценки"));
        assertTrue(OrderingMode.NAME_ASC.title().contains("алфавит"));
    }

    /**
     * Исходный список записей не изменяется при анализе.
     */
    @Test
    @DisplayName("Анализ не изменяет исходный список")
    void doesNotModifyInput() {
        List<ParsedStudent> input = new ArrayList<>(sample());
        List<ParsedStudent> copy = List.copyOf(input);
        new PerformanceAnalyzer().analyze(input, List.of(), OrderingMode.NAME_ASC);
        assertEquals(copy, input);
    }
}
