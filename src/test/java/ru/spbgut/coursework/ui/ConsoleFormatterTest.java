package ru.spbgut.coursework.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Тесты оформления консольного отчёта.
 */
@DisplayName("Оформление консольного отчёта")
class ConsoleFormatterTest {

    /**
     * Разделители имеют одинаковую длину.
     */
    @Test
    @DisplayName("Разделители")
    void separators() {
        assertEquals(78, ConsoleFormatter.separator().length());
        assertEquals(78, ConsoleFormatter.thinLine().length());
        assertTrue(ConsoleFormatter.separator().chars().allMatch(character -> character == '='));
    }

    /**
     * Заголовок выводится в рамке из трёх строк.
     */
    @Test
    @DisplayName("Заголовок в рамке")
    void title() {
        String title = ConsoleFormatter.title("АНАЛИЗ");
        assertEquals(3, title.split(System.lineSeparator()).length);
        assertTrue(title.contains("АНАЛИЗ"));
    }

    /**
     * Строка «параметр — значение» выровнена по колонке.
     */
    @Test
    @DisplayName("Строка параметра")
    void field() {
        String field = ConsoleFormatter.field("Группа", "ИБ-2514");
        assertTrue(field.startsWith(" Группа"));
        assertTrue(field.endsWith(": ИБ-2514"));
        assertEquals(30, field.indexOf(':'));
    }

    /**
     * Значение {@code null} не приводит к ошибке.
     */
    @Test
    @DisplayName("null вместо значения")
    void nullValue() {
        assertTrue(ConsoleFormatter.field("Ведомость", null).endsWith(": "));
        assertEquals("", ConsoleFormatter.padRight(null, 0));
    }

    /**
     * Длинный текст не обрезается, а выравнивается до минимальной ширины.
     */
    @Test
    @DisplayName("Выравнивание и перенос")
    void paddingAndWrap() {
        assertEquals("abc   ", ConsoleFormatter.padRight("abc", 6));
        assertEquals("   abc", ConsoleFormatter.padLeft("abc", 6));
        assertEquals("abcdefgh", ConsoleFormatter.padRight("abcdefgh", 3));
        String[] wrapped = ConsoleFormatter.wrap("один два три четыре", 7);
        assertTrue(wrapped.length >= 3);
        assertEquals("", ConsoleFormatter.wrap(null, 10)[0]);
    }
}
