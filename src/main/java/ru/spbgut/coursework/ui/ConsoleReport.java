package ru.spbgut.coursework.ui;

import java.io.PrintStream;
import java.util.List;

import ru.spbgut.coursework.model.GradeCategory;
import ru.spbgut.coursework.model.GroupReport;
import ru.spbgut.coursework.model.StudentRecord;
import ru.spbgut.coursework.report.ReportService;

/**
 * Формирование текстового отчёта для консоли.
 *
 * <p>Отчёт содержит исходные данные ведомости, статистику успеваемости,
 * средний балл, максимальную оценку, списки ФИО по оценкам, сведения о
 * рабочем дне ведомости и замечания по файлу. Эти же данные записываются
 * в книгу Excel, поэтому консольный режим и файл результата совпадают.</p>
 */
public final class ConsoleReport {

    private final PrintStream out;

    /**
     * Создаёт отчёт, выводящий данные в указанный поток.
     *
     * @param out поток вывода (обычно {@code System.out})
     */
    public ConsoleReport(PrintStream out) {
        this.out = out;
    }

    /**
     * Печатает полный отчёт по одной ведомости.
     *
     * @param result  результаты анализа
     * @param savedTo путь к сохранённому файлу либо {@code null}
     */
    public void print(ReportService.Result result, String savedTo) {
        GroupReport report = result.report();
        out.println(ConsoleFormatter.title("АНАЛИЗ УСПЕВАЕМОСТИ СТУДЕНТОВ"));
        printSource(result);
        printSummary(report);
        printCategories(report);
        printWarnings(result.warnings());
        if (savedTo != null) {
            out.println();
            out.println("Результат сохранён в файл: " + savedTo);
        }
        out.println(ConsoleFormatter.separator());
    }

    /**
     * Печатает сведения об исходной ведомости.
     *
     * @param result результаты анализа
     */
    private void printSource(ReportService.Result result) {
        out.println(ConsoleFormatter.heading("Исходные данные"));
        out.println(ConsoleFormatter.field("Ведомость", result.parsed().sourceFile()));
        out.println(ConsoleFormatter.field("Лист", result.parsed().sheetName()));
        out.println(ConsoleFormatter.field("Дисциплина", result.report().subject()));
        out.println(ConsoleFormatter.field("Группа", result.report().groupName()));
        out.println(ConsoleFormatter.field("Расположение таблицы", result.parsed().layoutDescription()));
        out.println(ConsoleFormatter.field("Порядок вывода", result.ordering().title()));
        String date = result.report().date().isPresent()
                ? result.report().date().date()
                        .format(java.time.format.DateTimeFormatter.ofPattern("dd.MM.yyyy"))
                        + " (" + result.report().date().describe() + ")"
                : "дата не указана";
        out.println(ConsoleFormatter.field("Дата ведомости", date));
        out.println(ConsoleFormatter.field("Студентов обработано",
                String.valueOf(result.report().totalStudents())));
        out.println(ConsoleFormatter.field("Строк пропущено",
                String.valueOf(result.warnings().size())));
        if (result.report().date().isHoliday()) {
            out.println(ConsoleFormatter.field("Праздник", result.report().date().holiday().orElse("")));
        }
    }

    /**
     * Печатает статистику успеваемости.
     *
     * @param report результаты анализа
     */
    private void printSummary(GroupReport report) {
        out.println(ConsoleFormatter.heading("Результаты анализа"));
        out.println(ConsoleFormatter.metric(GradeCategory.EXCELLENT.title(),
                report.excellentCount(), share(report, GradeCategory.EXCELLENT)));
        out.println(ConsoleFormatter.metric(GradeCategory.GOOD.title(),
                report.goodCount(), share(report, GradeCategory.GOOD)));
        out.println(ConsoleFormatter.metric(GradeCategory.SATISFACTORY.title(),
                report.satisfactoryCount(), share(report, GradeCategory.SATISFACTORY)));
        out.println(ConsoleFormatter.metric(GradeCategory.UNSATISFACTORY.title(),
                report.unsatisfactoryCount(), share(report, GradeCategory.UNSATISFACTORY)));
        out.println(ConsoleFormatter.metric(GradeCategory.NOT_ADMITTED.title(),
                report.notAdmittedCount(), share(report, GradeCategory.NOT_ADMITTED)));
        out.println(ConsoleFormatter.thinLine());
        out.println(ConsoleFormatter.metric("Всего студентов", report.totalStudents()));
        out.println(ConsoleFormatter.metric("Допущено к экзамену", report.admittedCount()));
        out.println(ConsoleFormatter.field("Средний балл группы", report.averageScoreFormatted()));
        out.println(ConsoleFormatter.field("Максимальная оценка", report.maxScoreFormatted()));
        out.println(ConsoleFormatter.field("Студент с максимальной оценкой", report.maxScoreHolder()));
    }

    /**
     * Печатает списки ФИО по категориям.
     *
     * @param report результаты анализа
     */
    private void printCategories(GroupReport report) {
        for (GradeCategory category : GradeCategory.values()) {
            List<StudentRecord> records = report.recordsOf(category);
            out.println(ConsoleFormatter.heading(category.listTitle() + " — " + records.size()));
            if (records.isEmpty()) {
                out.println("  нет студентов");
                continue;
            }
            for (StudentRecord record : records) {
                out.println("  " + record.fullName());
            }
        }
    }

    /**
     * Печатает замечания по исходному файлу.
     *
     * @param warnings замечания
     */
    private void printWarnings(List<String> warnings) {
        if (warnings.isEmpty()) {
            return;
        }
        out.println(ConsoleFormatter.heading("Пропущенные и некорректные строки"));
        warnings.forEach(warning -> out.println("  • " + warning));
    }

    /**
     * Формирует текст доли категории.
     *
     * @param report   результаты анализа
     * @param category категория успеваемости
     * @return строка вида «1 из 20 — 5,00 %»
     */
    private String share(GroupReport report, GradeCategory category) {
        return "из " + report.totalStudents() + " — " + report.sharePercentFormatted(category);
    }
}
