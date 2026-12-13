package ru.spbgut.coursework.calendar;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Тесты производственного календаря Российской Федерации.
 */
@DisplayName("Производственный календарь")
class ProductionCalendarTest {

    /**
     * Все государственные праздники из статьи 112 ТК РФ узнаются в любом году.
     */
    @ParameterizedTest
    @CsvSource({
            "2025-01-01,Новогодние каникулы",
            "2025-01-07,Новогодние каникулы",
            "2025-02-23,День защитника Отечества",
            "2025-03-08,Международный женский день",
            "2025-05-01,Праздник Весны и Труда",
            "2025-05-09,День Победы",
            "2025-06-12,День России",
            "2025-11-04,День народного единства",
            "2024-11-04,День народного единства",
            "2026-06-12,День России"
    })
    @DisplayName("Праздники РФ распознаются с названием")
    void detectsHolidays(String date, String name) {
        LocalDate holiday = LocalDate.parse(date);
        assertTrue(ProductionCalendar.isHoliday(holiday));
        assertEquals(Optional.of(name), ProductionCalendar.holidayName(holiday));
    }

    /**
     * Обычный рабочий день не считается праздником.
     */
    @ParameterizedTest
    @ValueSource(strings = {"2025-11-05", "2025-03-14", "2025-06-11", "2025-09-01"})
    @DisplayName("Рабочие дни не являются праздниками")
    void weekdaysAreNotHolidays(String date) {
        LocalDate day = LocalDate.parse(date);
        assertFalse(ProductionCalendar.isHoliday(day));
        assertFalse(ProductionCalendar.isDayOff(day));
    }

    /**
     * Суббота и воскресенье — нерабочие дни, даже если это не праздник.
     */
    @ParameterizedTest
    @ValueSource(strings = {"2025-11-08", "2025-11-09"})
    @DisplayName("Выходные дни нерабочие")
    void weekendsAreDaysOff(String date) {
        assertTrue(ProductionCalendar.isDayOff(LocalDate.parse(date)));
        assertFalse(ProductionCalendar.isHoliday(LocalDate.parse(date)));
    }

    /**
     * Перенесённые выходные дни узнаются, если они заданы для года.
     */
    @ParameterizedTest
    @CsvSource({"2025-05-02", "2025-11-03", "2020-12-31", "2026-01-09"})
    @DisplayName("Перенесённые выходные дни нерабочие")
    void transferredDaysOff(String date) {
        LocalDate day = LocalDate.parse(date);
        assertTrue(ProductionCalendar.isHoliday(day));
        assertTrue(ProductionCalendar.isDayOff(day));
    }

    /**
     * Текст описания даты содержит тип дня и название праздника.
     */
    @Test
    @DisplayName("Описание даты для отчёта")
    void describesDate() {
        assertEquals("нерабочий день: День народного единства",
                ProductionCalendar.describe(LocalDate.of(2025, 11, 4)));
        assertEquals("рабочий день", ProductionCalendar.describe(LocalDate.of(2025, 11, 5)));
        assertEquals("дата не указана", ProductionCalendar.describe(null));
    }

    /**
     * {@code null} корректно обрабатывается во всех проверках.
     */
    @Test
    @DisplayName("Значение null обрабатывается")
    void handlesNull() {
        assertFalse(ProductionCalendar.isHoliday(null));
        assertFalse(ProductionCalendar.isDayOff(null));
        assertTrue(ProductionCalendar.holidayName(null).isEmpty());
    }

    /**
     * Годы переноса выходных ограничены таблицей календаря.
     */
    @Test
    @DisplayName("Поддержка переносов по годам")
    void transferYears() {
        assertTrue(ProductionCalendar.hasTransferData(2025));
        assertFalse(ProductionCalendar.hasTransferData(1990));
        assertFalse(ProductionCalendar.hasTransferData(2035));
    }
}
