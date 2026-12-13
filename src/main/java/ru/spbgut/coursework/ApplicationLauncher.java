package ru.spbgut.coursework;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import ru.spbgut.coursework.cli.CliOptions;
import ru.spbgut.coursework.cli.CommandLineRunner;
import ru.spbgut.coursework.exception.UsageException;

/**
 * Выбор режима работы приложения.
 *
 * <p>Если переданы параметры командной строки, приложение работает в консольном
 * режиме. Без параметров открывается графическое окно (JavaFX). Если окно
 * открыть невозможно (нет графической библиотеки или рабочего стола),
 * приложение выводит понятную подсказку и завершается с кодом ошибки, но не
 * аварийно.</p>
 */
public final class ApplicationLauncher {

    private static final Logger LOG = LogManager.getLogger(ApplicationLauncher.class);

    /** Код ошибки запуска графического интерфейса. */
    public static final int EXIT_GUI_UNAVAILABLE = 3;

    private ApplicationLauncher() {
    }

    /**
     * Запускает приложение в нужном режиме.
     *
     * @param args параметры командной строки
     * @return код возврата процесса
     */
    public static int start(String[] args) {
        LOG.info("Запуск приложения, параметров: {}", args == null ? 0 : args.length);
        CliOptions options;
        try {
            options = CliOptions.parse(args);
        } catch (UsageException exception) {
            LOG.error("Ошибка параметров запуска: {}", exception.getMessage());
            System.err.println("Ошибка: " + exception.getMessage());
            System.err.println();
            System.err.println(CliOptions.usage());
            return CommandLineRunner.EXIT_USAGE;
        }
        if (options.requiresConsole()) {
            return new CommandLineRunner().run(options);
        }
        return startGraphicalMode();
    }

    /**
     * Открывает графический интерфейс.
     *
     * @return код возврата процесса
     */
    private static int startGraphicalMode() {
        if (!isJavaFxAvailable()) {
            LOG.error("Библиотека JavaFX не найдена в пути к классам");
            printGuiUnavailable("не найдена библиотека JavaFX");
            return EXIT_GUI_UNAVAILABLE;
        }
        try {
            javafx.application.Application.launch(ru.spbgut.coursework.ui.gui.MainWindow.class);
            return CommandLineRunner.EXIT_SUCCESS;
        } catch (IllegalStateException | UnsupportedOperationException exception) {
            LOG.error("Графический режим недоступен в этой среде", exception);
            printGuiUnavailable(exception.getMessage());
            return EXIT_GUI_UNAVAILABLE;
        } catch (NoClassDefFoundError | ExceptionInInitializerError unavailable) {
            LOG.error("Не удалось загрузить классы JavaFX", unavailable);
            printGuiUnavailable(String.valueOf(unavailable.getMessage()));
            return EXIT_GUI_UNAVAILABLE;
        }
    }

    /**
     * Проверяет доступность библиотеки JavaFX.
     *
     * @return {@code true}, если классы JavaFX загружаются
     */
    private static boolean isJavaFxAvailable() {
        try {
            Class.forName("javafx.application.Application");
            return true;
        } catch (ClassNotFoundException | LinkageError unavailable) {
            return false;
        }
    }

    /**
     * Печатает подсказку о недоступности графического режима.
     *
     * @param reason причина недоступности
     */
    private static void printGuiUnavailable(String reason) {
        System.err.println("Не удалось открыть графическое окно: " + reason + ".");
        System.err.println("Запустите приложение с файлом ведомости:");
        System.err.println("  java -jar student-performance-analyzer-1.0.0.jar vedomost.xlsx -o otchet.xlsx");
        System.err.println("Полная справка: --help");
    }
}
