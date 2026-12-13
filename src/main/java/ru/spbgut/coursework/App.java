package ru.spbgut.coursework;

/**
 * Точка входа приложения.
 *
 * <p>Метод {@code main} находится в классе, который не наследуется от
 * {@code javafx.application.Application}. Это сделано намеренно: JavaFX не
 * позволяет запускать подклассы {@code Application} напрямую при обычном пути
 * к классам, поэтому графическое окно открывается через
 * {@link ApplicationLauncher}, а консольный анализ работает без JavaFX.</p>
 */
public final class App {

    private App() {
    }

    /**
     * Точка входа программы.
     *
     * @param args параметры командной строки
     */
    public static void main(String[] args) {
        int code = ApplicationLauncher.start(args);
        System.exit(code);
    }
}
