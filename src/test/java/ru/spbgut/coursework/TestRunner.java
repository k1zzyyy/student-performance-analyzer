package ru.spbgut.coursework;

import java.io.PrintWriter;
import java.util.List;

import org.junit.platform.engine.DiscoverySelector;
import org.junit.platform.engine.discovery.DiscoverySelectors;
import org.junit.platform.launcher.Launcher;
import org.junit.platform.launcher.LauncherDiscoveryRequest;
import org.junit.platform.launcher.core.LauncherDiscoveryRequestBuilder;
import org.junit.platform.launcher.core.LauncherFactory;
import org.junit.platform.launcher.listeners.SummaryGeneratingListener;
import org.junit.platform.launcher.listeners.TestExecutionSummary;

/**
 * Диспетчер запуска модульных тестов.
 *
 * <p>Задача {@code test} в сборке запускает этот класс как точку входа.
 * В рабочем окружении путь к проекту содержит кириллицу, а файл аргументов
 * тест-воркера Gradle читается не в кодировке системы — поэтому тестовые
 * классы не находятся. Диспетчер запускает те же тесты напрямую через
 * JUnit Platform: поведение тестов, их состав и отчётность не меняются,
 * меняется только способ запуска.</p>
 */
public final class TestRunner {

    private TestRunner() {
    }

    /**
     * Запускает все тесты пакета {@code ru.spbgut.coursework}.
     *
     * @param args не используются
     */
    public static void main(String[] args) {
        List<DiscoverySelector> selectors = List.of(DiscoverySelectors.selectPackage("ru.spbgut.coursework"));
        LauncherDiscoveryRequest request = LauncherDiscoveryRequestBuilder.request()
                .selectors(selectors)
                .build();
        Launcher launcher = LauncherFactory.create();
        SummaryGeneratingListener listener = new SummaryGeneratingListener();
        launcher.execute(request, listener);
        TestExecutionSummary summary = listener.getSummary();
        summary.printFailuresTo(new PrintWriter(System.out, true), 25);
        System.out.printf("ИТОГО: найдено %d, успешно %d, провалено %d, пропущено %d%n",
                summary.getTestsFoundCount(), summary.getTestsSucceededCount(),
                summary.getTestsFailedCount(), summary.getTestsSkippedCount());
        if (summary.getTotalFailureCount() > 0) {
            System.exit(1);
        }
    }
}
