package ru.spbgut.coursework.model;

import java.time.LocalDate;
import java.util.Optional;

/**
 * Дата отчётной ведомости и сведения о ней по производственному календарю.
 *
 * <p>Дата берётся из шапки ведомости (например, «Дата экзамена: 04.11.2025»).
 * Если дата в ведомости не указана, экземпляр содержит {@code null}.</p>
 *
 * @param date       дата ведомости или {@code null}
 * @param holiday    название праздника, если дата праздничная
 * @param dayOff     признак нерабочего дня
 */
public record CalendarDate(LocalDate date, Optional<String> holiday, boolean dayOff) {

    /**
     * Создаёт запись, подставляя пустое название праздника для {@code null}.
     *
     * @param date    дата или {@code null}
     * @param holiday название праздника
     * @param dayOff  признак нерабочего дня
     */
    public CalendarDate {
        holiday = holiday == null ? Optional.empty() : holiday;
    }

    /**
     * Создаёт запись по дате и вычисляется сведения календаря.
     *
     * @param date дата ведомости или {@code null}
     * @return запись со сведениями о рабочем дне
     */
    public static CalendarDate of(LocalDate date) {
        if (date == null) {
            return new CalendarDate(null, Optional.empty(), false);
        }
        return new CalendarDate(date,
                ru.spbgut.coursework.calendar.ProductionCalendar.holidayName(date),
                ru.spbgut.coursework.calendar.ProductionCalendar.isDayOff(date));
    }

    /**
     * Признак наличия даты.
     *
     * @return {@code true}, если дата указана
     */
    public boolean isPresent() {
        return date != null;
    }

    /**
     * Признак того, что дата является праздником.
     *
     * @return {@code true}, если дата праздничная
     */
    public boolean isHoliday() {
        return holiday.isPresent();
    }

    /**
     * Возвращает описание даты для отчёта.
     *
     * @return например, «04.11.2025 (нерабочий день: День народного единства)»
     *         или «дата не указана»
     */
    public String describe() {
        if (date == null) {
            return "дата не указана";
        }
        String dayType = dayOff ? "нерабочий день" : "рабочий день";
        return holiday
                .map(name -> dayType + ": " + name)
                .orElse(dayType);
    }
}
