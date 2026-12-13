package ru.spbgut.coursework.ui;

/**
 * Оформление текстовых отчётов для консоли.
 *
 * <p>Содержит вспомогательные операции для построения аккуратных таблиц в
 * консоли: разделители, заголовки, строки «параметр — значение» и вывод в
 * заданной ширине.</p>
 */
public final class ConsoleFormatter {

    /** Символ горизонтального разделителя. */
    private static final char SEPARATOR_CHAR = '=';

    /** Символ тонкой линии. */
    private static final char THIN_CHAR = '-';

    /** Ширина консольного блока. */
    private static final int WIDTH = 78;

    /** Ширина колонки названия параметра. */
    private static final int NAME_WIDTH = 30;

    private ConsoleFormatter() {
    }

    /**
     * Формирует горизонтальную линию.
     *
     * @return строка из символов «=»
     */
    public static String separator() {
        return String.valueOf(SEPARATOR_CHAR).repeat(WIDTH);
    }

    /**
     * Формирует тонкую горизонтальную линию.
     *
     * @return строка из символов «-»
     */
    public static String thinLine() {
        return String.valueOf(THIN_CHAR).repeat(WIDTH);
    }

    /**
     * Оформляет заголовок отчёта в рамке.
     *
     * @param title заголовок
     * @return три строки: линия, заголовок по центру, линия
     */
    public static String title(String title) {
        return separator() + System.lineSeparator() + center(title)
                + System.lineSeparator() + separator();
    }

    /**
     * Оформляет заголовок раздела.
     *
     * @param title название раздела
     * @return строка с названием раздела и тонкой линией
     */
    public static String heading(String title) {
        return System.lineSeparator() + title + System.lineSeparator() + thinLine();
    }

    /**
     * Оформляет строку «параметр — значение».
     *
     * @param name  название параметра
     * @param value значение
     * @return выровненная строка
     */
    public static String field(String name, String value) {
        return padRight(" " + name, NAME_WIDTH) + ": " + (value == null ? "" : value);
    }

    /**
     * Оформляет строку таблицы с числовым значением.
     *
     * @param name  название строки
     * @param value число
     * @return выровненная строка
     */
    public static String metric(String name, long value) {
        return padRight(" " + name, NAME_WIDTH) + ": " + value;
    }

    /**
     * Оформляет строку таблицы с числом и пояснением.
     *
     * @param name    название строки
     * @param value   число
     * @param comment пояснение
     * @return выровненная строка
     */
    public static String metric(String name, long value, String comment) {
        return padRight(" " + name, NAME_WIDTH) + ": " + padRight(String.valueOf(value), 6) + comment;
    }

    /**
     * Выравнивает текст по правому краю с пробелами слева.
     *
     * @param text  текст
     * @param width итоговая ширина
     * @return дополненная строка
     */
    public static String padLeft(String text, int width) {
        String value = text == null ? "" : text;
        return value.length() >= width ? value : " ".repeat(width - value.length()) + value;
    }

    /**
     * Выравнивает текст по левому краю с пробелами справа.
     *
     * @param text  текст
     * @param width итоговая ширина
     * @return дополненная строка
     */
    public static String padRight(String text, int width) {
        String value = text == null ? "" : text;
        return value.length() >= width ? value : value + " ".repeat(width - value.length());
    }

    /**
     * Центрирует текст в пределах ширины блока.
     *
     * @param text текст
     * @return строка с отступами
     */
    public static String center(String text) {
        String value = text == null ? "" : text;
        int padding = Math.max(0, (WIDTH - value.length()) / 2);
        return " ".repeat(padding) + value;
    }

    /**
     * Переносит длинную строку по словам.
     *
     * @param text  исходный текст
     * @param width максимальная ширина строки
     * @return массив строк
     */
    public static String[] wrap(String text, int width) {
        if (text == null || text.isBlank()) {
            return new String[] {""};
        }
        java.util.List<String> lines = new java.util.ArrayList<>();
        StringBuilder current = new StringBuilder();
        for (String word : text.trim().split("\\s+")) {
            if (current.length() > 0 && current.length() + 1 + word.length() > width) {
                lines.add(current.toString());
                current.setLength(0);
            }
            if (current.length() > 0) {
                current.append(' ');
            }
            current.append(word);
        }
        if (current.length() > 0) {
            lines.add(current.toString());
        }
        return lines.toArray(String[]::new);
    }
}
