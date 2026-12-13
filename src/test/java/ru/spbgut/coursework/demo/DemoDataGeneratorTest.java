package ru.spbgut.coursework.demo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import ru.spbgut.coursework.analysis.PerformanceAnalyzer;
import ru.spbgut.coursework.excel.ExcelReportReader;
import ru.spbgut.coursework.excel.ParsedWorkbook;
import ru.spbgut.coursework.exception.WorkbookException;
import ru.spbgut.coursework.model.Grade;
import ru.spbgut.coursework.model.GroupReport;
import ru.spbgut.coursework.model.OrderingMode;

/**
 * Тесты генерации и разбора демонстрационных ведомостей.
 */
@DisplayName("Демонстрационные ведомости")
class DemoDataGeneratorTest {

    private Path directory;
    private final DemoDataGenerator generator = new DemoDataGenerator();

    /**
     * Создаёт временный каталог для демонстрационных файлов.
     *
     * @throws IOException если каталог не удалось создать
     */
    @BeforeEach
    void createDirectory() throws IOException {
        directory = Files.createTempDirectory("demo-test");
    }

    /**
     * Удаляет временные файлы.
     *
     * @throws IOException если файлы не удалось удалить
     */
    @AfterEach
    void removeDirectory() throws IOException {
        if (directory == null || !Files.exists(directory)) {
            return;
        }
        try (var paths = Files.walk(directory)) {
            paths.sorted(java.util.Comparator.reverseOrder()).forEach(path -> {
                try {
                    Files.deleteIfExists(path);
                } catch (IOException ignored) {
                    path.toFile().deleteOnExit();
                }
            });
        }
    }

    /**
     * Создаются два файла, и они читаются приложением.
     *
     * @throws Exception если файлы не удалось создать или прочитать
     */
    @Test
    @DisplayName("Демонстрационные ведомости создаются и читаются")
    void createsReadableReports() throws Exception {
        List<File> files = generator.writeDemoFiles(directory.toFile());
        assertEquals(2, files.size());
        assertTrue(files.stream().allMatch(file -> file.length() > 0));
        ParsedWorkbook parsed = new ExcelReportReader().read(files.get(0));
        assertEquals(20, parsed.students().size());
        assertTrue(parsed.errors().isEmpty());
        assertEquals("ИБ-2514", parsed.groupName());
        assertEquals("Разработка защищённых сетевых приложений", parsed.subject());
        assertTrue(parsed.date().isHoliday());
    }

    /**
     * Демонстрационная ведомость даёт ожидаемую статистику.
     *
     * @throws Exception если файлы не удалось создать или прочитать
     */
    @Test
    @DisplayName("Статистика демонстрационной группы")
    void demoStatistics() throws Exception {
        List<File> files = generator.writeDemoFiles(directory.toFile());
        ParsedWorkbook parsed = new ExcelReportReader().read(files.get(0));
        GroupReport report = new PerformanceAnalyzer()
                .analyze(parsed.students(), parsed.errors(), OrderingMode.SOURCE, parsed);
        assertEquals(6, report.excellentCount());
        assertEquals(6, report.goodCount());
        assertEquals(5, report.satisfactoryCount());
        assertEquals(1, report.unsatisfactoryCount());
        assertEquals(2, report.notAdmittedCount());
        assertEquals("3,94", report.averageScoreFormatted());
        assertEquals(5, report.maxScore().getAsInt());
        assertEquals(Grade.EXCELLENT, report.records().get(0).grade());
    }

    /**
     * Каталог создаётся, если его не существует.
     *
     * @throws Exception если файлы не удалось создать
     */
    @Test
    @DisplayName("Каталог создаётся автоматически")
    void createsDirectory() throws Exception {
        File nested = new File(directory.toFile(), "a/b/c");
        List<File> files = generator.writeDemoFiles(nested);
        assertTrue(files.get(0).exists());
    }

    /**
     * Пустой каталог отклоняется.
     */
    @Test
    @DisplayName("Пустой каталог отклоняется")
    void rejectsNullDirectory() {
        assertThrows(WorkbookException.class, () -> generator.writeDemoFiles(null));
    }
}
