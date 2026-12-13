package ru.spbgut.coursework.cli;

import java.nio.charset.Charset;

/**
 * Сведения о кодировке, в которой Java выводит текст в консоль.
 *
 * <p>Java выводит текст в кодировке консоли (для русской Windows это cp866 —
 * как показывает команда {@code chcp}); при перенаправлении вывода в файл
 * используется UTF-8. Приложению, запущенному из консоли, не нужно менять
 * эти настройки. Класс лишь сообщает текущую кодировку, чтобы сообщения об
 * ошибках и подсказки в отчёте соответствовали реальному окружению.</p>
 */
public final class ConsoleEncoding {

    private ConsoleEncoding() {
    }

    /**
     * Определяет, запущено ли приложение из интерактивной консоли.
     *
     * @return {@code true}, если стандартный ввод связан с консолью
     */
    public static boolean isInteractiveConsole() {
        return System.console() != null;
    }

    /**
     * Возвращает кодировку, в которой Java пишет в стандартный поток.
     *
     * @return например, «UTF-8» или «Cp866»
     */
    public static String standardOutputCharset() {
        return Charset.defaultCharset().name();
    }

    /**
     * Формирует пояснение для отчёта о кодировке консоли.
     *
     * @return например, «консоль: Cp866»
     */
    public static String describe() {
        return (isInteractiveConsole() ? "консоль: " : "поток вывода: ")
                + standardOutputCharset();
    }
}
