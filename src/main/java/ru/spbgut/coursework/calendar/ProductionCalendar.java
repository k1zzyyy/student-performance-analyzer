package ru.spbgut.coursework.calendar;

import java.time.LocalDate;
import java.time.MonthDay;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Производственный календарь Российской Федерации.
 *
 * <p>Класс определяет, является ли конкретная дата государственным праздником
 * или нерабочим днём, и возвращает название праздника. Учитываются:</p>
 * <ul>
 *   <li>праздничные дни по статье 112 Трудового кодекса РФ (1–8 января,
 *       23 февраля, 8 марта, 1 мая, 9 мая, 12 июня, 4 ноября);</li>
 *   <li>перенос выходных дней согласно постановлениям Правительства РФ.</li>
 * </ul>
 * <p>Сведения о переносах заданы для лет, которые опубликованы официально
 * (см. {@link #hasTransferData(int)}). Для остальных лет учитываются только
 * праздничные даты, поэтому календарь не зависит от внешних сетевых сервисов
 * и не устаревает.</p>
 */
public final class ProductionCalendar {

    /** Минимальный год, для которого заданы переносы выходных дней. */
    public static final int FIRST_TRANSFER_YEAR = 2019;

    /** Максимальный год, для которого заданы переносы выходных дней. */
    public static final int LAST_TRANSFER_YEAR = 2025;

    /** Коды месяцев, в которые входят новогодние каникулы. */
    private static final int JANUARY = 1;

    private static final List<MonthDay> FIXED_HOLIDAYS = List.of(
            MonthDay.of(1, 1), MonthDay.of(1, 2), MonthDay.of(1, 3), MonthDay.of(1, 4),
            MonthDay.of(1, 5), MonthDay.of(1, 6), MonthDay.of(1, 7), MonthDay.of(1, 8),
            MonthDay.of(2, 23),
            MonthDay.of(3, 8),
            MonthDay.of(5, 1),
            MonthDay.of(5, 9),
            MonthDay.of(6, 12),
            MonthDay.of(11, 4)
    );

    /**
     * Дополнительные нерабочие дни, образовавшиеся при переносе выходных.
     * Ключ — дата, значение — название перенесённого дня.
     */
    private static final Map<LocalDate, String> TRANSFER_DAY_OFF = Map.ofEntries(
            Map.entry(LocalDate.of(2020, 12, 31), "Перенесённый выходной день"),
            Map.entry(LocalDate.of(2021, 1, 10), "Перенесённый выходной день"),
            Map.entry(LocalDate.of(2021, 2, 20), "Перенесённый выходной день"),
            Map.entry(LocalDate.of(2021, 11, 5), "Перенесённый выходной день"),
            Map.entry(LocalDate.of(2022, 1, 10), "Перенесённый выходной день"),
            Map.entry(LocalDate.of(2022, 2, 21), "Перенесённый выходной день"),
            Map.entry(LocalDate.of(2022, 5, 3), "Перенесённый выходной день"),
            Map.entry(LocalDate.of(2022, 5, 10), "Перенесённый выходной день"),
            Map.entry(LocalDate.of(2022, 11, 7), "Перенесённый выходной день"),
            Map.entry(LocalDate.of(2023, 11, 6), "Перенесённый выходной день"),
            Map.entry(LocalDate.of(2024, 12, 30), "Перенесённый выходной день"),
            Map.entry(LocalDate.of(2024, 12, 31), "Перенесённый выходной день"),
            Map.entry(LocalDate.of(2025, 5, 2), "Перенесённый выходной день"),
            Map.entry(LocalDate.of(2025, 11, 3), "Перенесённый выходной день"),
            Map.entry(LocalDate.of(2026, 1, 9), "Перенесённый выходной день"),
            Map.entry(LocalDate.of(2026, 12, 31), "Перенесённый выходной день")
    );

    private ProductionCalendar() {
    }

    /**
     * Определяет, является ли дата нерабочей по производственному календарю.
     *
     * @param date проверяемая дата
     * @return {@code true}, если это праздник, перенесённый выходной или обычный выходной
     */
    public static boolean isDayOff(LocalDate date) {
        if (date == null) {
            return false;
        }
        if (holidayName(date).isPresent()) {
            return true;
        }
        return date.getDayOfWeek() == java.time.DayOfWeek.SATURDAY
                || date.getDayOfWeek() == java.time.DayOfWeek.SUNDAY;
    }

    /**
     * Определяет, является ли дата государственным праздником.
     *
     * @param date проверяемая дата
     * @return {@code true}, если дата — праздник или перенесённый выходной
     */
    public static boolean isHoliday(LocalDate date) {
        return holidayName(date).isPresent();
    }

    /**
     * Возвращает название праздника для даты.
     *
     * @param date проверяемая дата
     * @return название праздника либо пустое значение, если дата не праздничная
     */
    public static Optional<String> holidayName(LocalDate date) {
        if (date == null) {
            return Optional.empty();
        }
        Optional<String> transferred = Optional.ofNullable(TRANSFER_DAY_OFF.get(date));
        if (transferred.isPresent()) {
            return transferred;
        }
        MonthDay monthDay = MonthDay.from(date);
        if (!FIXED_HOLIDAYS.contains(monthDay)) {
            return Optional.empty();
        }
        return Optional.of(nameOf(monthDay));
    }

    /**
     * Возвращает полное название праздника по праздничной дате.
     *
     * @param monthDay праздничный день и месяц
     * @return название праздника
     */
    private static String nameOf(MonthDay monthDay) {
        if (monthDay.getMonthValue() == JANUARY) {
            return "Новогодние каникулы";
        }
        if (monthDay.equals(MonthDay.of(2, 23))) {
            return "День защитника Отечества";
        }
        if (monthDay.equals(MonthDay.of(3, 8))) {
            return "Международный женский день";
        }
        if (monthDay.equals(MonthDay.of(5, 1))) {
            return "Праздник Весны и Труда";
        }
        if (monthDay.equals(MonthDay.of(5, 9))) {
            return "День Победы";
        }
        if (monthDay.equals(MonthDay.of(6, 12))) {
            return "День России";
        }
        if (monthDay.equals(MonthDay.of(11, 4))) {
            return "День народного единства";
        }
        return "Праздничный день";
    }

    /**
     * Описывает дату для отчёта.
     *
     * @param date проверяемая дата
     * @return например, «нерабочий день: День народного единства» или
     *         «рабочий день»
     */
    public static String describe(LocalDate date) {
        if (date == null) {
            return "дата не указана";
        }
        String dayType = isDayOff(date) ? "нерабочий день" : "рабочий день";
        return holidayName(date)
                .map(name -> dayType + ": " + name)
                .orElse(dayType);
    }

    /**
     * Проверяет, заданы ли в календаре переносы выходных дней для указанного года.
     *
     * @param year проверяемый год
     * @return {@code true}, если переносы для этого года учтены
     */
    public static boolean hasTransferData(int year) {
        return year >= FIRST_TRANSFER_YEAR && year <= LAST_TRANSFER_YEAR;
    }
}
