package ru.spbgut.coursework.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Тесты распознавания оценок.
 */
@DisplayName("Оценка ведомости")
class GradeTest {

    /**
     * Числовые оценки 2–5 распознаются и участвуют в статистике.
     */
    @Test
    @DisplayName("Числовые оценки распознаются")
    void parsesNumericGrades() {
        assertEquals(Optional.of(Grade.EXCELLENT), Grade.parse("5"));
        assertEquals(Optional.of(Grade.GOOD), Grade.parse("4"));
        assertEquals(Optional.of(Grade.SATISFACTORY), Grade.parse("3"));
        assertEquals(Optional.of(Grade.UNSATISFACTORY), Grade.parse("2"));
    }

    /**
     * Пробелы по краям, запятая как разделитель и дробные значения.
     */
    @ParameterizedTest
    @ValueSource(strings = {" 5 ", "5.0", "4,5", "4.9", "4.0"})
    @DisplayName("Дробные записи округляются до целой оценки")
    void parsesFractionalGrades(String raw) {
        int expected = raw.trim().startsWith("5") ? 5 : 4;
        assertEquals(expected, Grade.parse(raw).orElseThrow().score());
    }

    /**
     * Пометки об отсутствии допуска распознаются как отдельная оценка.
     */
    @ParameterizedTest
    @ValueSource(strings = {"не допущен", "НЕ ДОПУЩЕН", "недопущен", "н/д", "неявка", "-", "—"})
    @DisplayName("Пометки «не допущен» распознаются")
    void parsesNotAdmitted(String raw) {
        assertEquals(Optional.of(Grade.NOT_ADMITTED), Grade.parse(raw));
        assertFalse(Grade.NOT_ADMITTED.isAdmitted());
    }

    /**
     * Словесные оценки распознаются по первым буквам.
     */
    @ParameterizedTest
    @CsvSource({"отлично,5", "ОТЛ,5", "хор,4", "хорошо,4", "удовл,3", "удовлетворительно,3",
            "неуд,2", "неудачно,2"})
    @DisplayName("Словесные оценки распознаются")
    void parsesWords(String raw, int score) {
        assertEquals(score, Grade.parse(raw).orElseThrow().score());
    }

    /**
     * Нераспознанные тексты и пустые значения дают пустой результат.
     */
    @ParameterizedTest
    @ValueSource(strings = {"", "  ", "ужас", "7", "1", "0", "-5", "оценка"})
    @DisplayName("Нераспознанные значения не превращаются в оценку")
    void rejectsUnknownValues(String raw) {
        assertTrue(Grade.parse(raw).isEmpty());
    }

    /**
     * {@code null} не приводит к ошибке.
     */
    @Test
    @DisplayName("Значение null не является оценкой")
    void rejectsNull() {
        assertTrue(Grade.parse(null).isEmpty());
    }

    /**
     * Оценки вне диапазона не распознаются при поиске по баллу.
     */
    @Test
    @DisplayName("Оценка по баллу вне диапазона не найдена")
    void scoreOutsideRangeIsEmpty() {
        assertTrue(Grade.ofScore(6).isEmpty());
        assertTrue(Grade.ofScore(1).isEmpty());
        assertTrue(Grade.ofScore(0).isEmpty());
        assertEquals(Grade.EXCELLENT, Grade.ofScore(5).orElseThrow());
    }

    /**
     * Подписи и категории оценок.
     */
    @Test
    @DisplayName("Подписи оценок и их категории")
    void displayNamesAndCategories() {
        assertEquals("Отлично (5)", Grade.EXCELLENT.displayName());
        assertEquals("Не допущен", Grade.NOT_ADMITTED.displayName());
        assertEquals(GradeCategory.EXCELLENT, Grade.EXCELLENT.category());
        assertEquals(GradeCategory.NOT_ADMITTED, Grade.NOT_ADMITTED.category());
        assertEquals(4, Grade.numericGrades().size());
    }

    /**
     * Для числовой оценки возвращается балл, для «не допущен» — пустое значение.
     */
    @Test
    @DisplayName("Числовое значение оценки")
    void numericValue() {
        assertEquals(Optional.of(5), Grade.EXCELLENT.numericValue());
        assertTrue(Grade.NOT_ADMITTED.numericValue().isEmpty());
        assertEquals(0, Grade.NOT_ADMITTED.score());
    }
}
