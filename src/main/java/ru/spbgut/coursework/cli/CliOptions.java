package ru.spbgut.coursework.cli;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import ru.spbgut.coursework.exception.UsageException;
import ru.spbgut.coursework.model.OrderingMode;

/**
 * Параметры запуска приложения из командной строки.
 *
 * <p>Поддерживаются режимы:</p>
 * <ul>
 *   <li>анализ одной ведомости: {@code java -jar app.jar vedomost.xlsx};</li>
 *   <li>анализ с записью результата в указанный файл: {@code -o otchet.xlsx};</li>
 *   <li>только консольный отчёт без записи файла: {@code --console-only};</li>
 *   <li>выбор порядка вывода студентов: {@code --sort score|name|source};</li>
 *   <li>создание демонстрационных ведомостей: {@code --demo dir};</li>
 *   <li>справка: {@code --help}.</li>
 * </ul>
 * <p>Режим с ключами {@code --help} и {@code --demo} реализуется программой
 * без графического интерфейса, поэтому его параметры явно отделены от
 * графического окна.</p>
 */
public final class CliOptions {

    /** Допустимые расширения файла результата. */
    private static final String OUTPUT_EXTENSION = ".xlsx";

    private final List<File> inputs;
    private final File output;
    private final File demoDirectory;
    private final boolean consoleOnly;
    private final boolean help;
    private final boolean exportOnly;
    private final boolean demo;
    private final OrderingMode ordering;

    /**
     * Создаёт набор параметров.
     *
     * @param inputs        исходные ведомости
     * @param output        файл результатов
     * @param demoDirectory каталог для демонстрационных ведомостей
     * @param consoleOnly   печатать только консольный отчёт
     * @param help          запрос справки
     * @param exportOnly    запись без подробного отчёта
     * @param demo          создание демонстрационных ведомостей
     * @param ordering      порядок вывода студентов
     */
    private CliOptions(List<File> inputs, File output, File demoDirectory, boolean consoleOnly,
                       boolean help, boolean exportOnly, boolean demo, OrderingMode ordering) {
        this.inputs = List.copyOf(inputs);
        this.output = output;
        this.demoDirectory = demoDirectory;
        this.consoleOnly = consoleOnly;
        this.help = help;
        this.exportOnly = exportOnly;
        this.demo = demo;
        this.ordering = ordering;
    }

    /**
     * Разбирает аргументы командной строки.
     *
     * @param args аргументы, полученные в методе {@code main}
     * @return параметры запуска
     * @throws UsageException если аргументы заданы неверно
     */
    public static CliOptions parse(String[] args) throws UsageException {
        Builder builder = new Builder();
        String[] arguments = args == null ? new String[0] : args;
        for (int index = 0; index < arguments.length; index++) {
            String argument = arguments[index];
            switch (argument) {
                case "--help", "-h", "/?" -> builder.help = true;
                case "--console-only" -> builder.consoleOnly = true;
                case "--export-only" -> builder.exportOnly = true;
                case "--demo" -> builder.demo = true;
                case "--output", "-o" -> index = builder.output(arguments, index);
                case "--sort", "-s" -> index = builder.sort(arguments, index);
                case "--demo-dir" -> index = builder.demoDirectory(arguments, index);
                default -> builder.other(argument);
            }
        }
        return builder.build();
    }

    /**
     * Исходные ведомости.
     *
     * @return неизменяемый список файлов
     */
    public List<File> inputs() {
        return inputs;
    }

    /**
     * Файл результатов.
     *
     * @return файл результатов или пустое значение
     */
    public Optional<File> output() {
        return Optional.ofNullable(output);
    }

    /**
     * Каталог для демонстрационных ведомостей.
     *
     * @return каталог или пустое значение
     */
    public Optional<File> demoDirectory() {
        return Optional.ofNullable(demoDirectory);
    }

    /**
     * Признак режима «только консоль».
     *
     * @return {@code true}, если файл результатов не нужен
     */
    public boolean consoleOnly() {
        return consoleOnly;
    }

    /**
     * Признак запроса справки.
     *
     * @return {@code true}, если нужна справка
     */
    public boolean help() {
        return help;
    }

    /**
     * Признак режима «только экспорт».
     *
     * @return {@code true}, если подробный консольный отчёт не нужен
     */
    public boolean exportOnly() {
        return exportOnly;
    }

    /**
     * Признак режима создания демонстрационных ведомостей.
     *
     * @return {@code true}, если нужно создать примеры файлов
     */
    public boolean demo() {
        return demo;
    }

    /**
     * Порядок вывода студентов.
     *
     * @return выбранный режим сортировки
     */
    public OrderingMode ordering() {
        return ordering;
    }

    /**
     * Признак того, что запуск требует консольного режима.
     *
     * @return {@code true}, если заданы ключи, требующие консоли
     */
    public boolean requiresConsole() {
        return help || demo || !inputs.isEmpty() || consoleOnly || exportOnly
                || output != null || demoDirectory != null;
    }

    /**
     * Справка по работе с приложением.
     *
     * @return текст справки
     */
    public static String usage() {
        String nl = System.lineSeparator();
        return String.join(nl,
                "Анализ успеваемости студентов в группе по отчётной ведомости",
                "Курсовой проект по дисциплине «Разработка защищённых сетевых приложений»",
                "",
                "Использование:",
                "  java -jar student-performance-analyzer-1.0.0.jar [параметры] [ведомость.xlsx ...]",
                "",
                "Параметры:",
                "  -o, --output <файл.xlsx>   файл, в который записывается результат анализа",
                "      --console-only         вывести отчёт только в консоль, без записи файла",
                "      --export-only          записать результат без подробного вывода в консоль",
                "  -s, --sort <режим>         порядок вывода студентов:",
                "                               source — порядок ведомости (по умолчанию);",
                "                               score  — по убыванию оценки;",
                "                               name   — по алфавиту",
                "      --demo                 создать демонстрационные ведомости",
                "      --demo-dir <каталог>   каталог для демонстрационных ведомостей",
                "  -h, --help                 показать эту справку",
                "",
                "Примеры:",
                "  java -jar student-performance-analyzer-1.0.0.jar --demo --demo-dir demo",
                "  java -jar student-performance-analyzer-1.0.0.jar demo/vedomost.xlsx -o otchet.xlsx",
                "  java -jar student-performance-analyzer-1.0.0.jar demo/vedomost.xlsx --sort score -o otchet.xlsx",
                "  java -jar student-performance-analyzer-1.0.0.jar demo/vedomost.xlsx --console-only",
                "  java -jar student-performance-analyzer-1.0.0.jar",
                "",
                "Без параметров приложение открывает графическое окно для выбора файла.",
                "Требуется Java 17 или новее.");
    }

    /**
     * Пошаговый разбор аргументов командной строки.
     *
     * <p>Вложенный класс хранит промежуточные значения, чтобы сам метод
     * разбора оставался коротким и читаемым.</p>
     */
    private static final class Builder {

        private final List<File> inputs = new ArrayList<>();
        private File output;
        private File demoDirectory;
        private boolean consoleOnly;
        private boolean help;
        private boolean exportOnly;
        private boolean demo;
        private OrderingMode ordering = OrderingMode.SOURCE;

        /**
         * Обрабатывает параметр с путём к файлу результата.
         *
         * @param arguments все аргументы командной строки
         * @param index     индекс текущего аргумента
         * @return индекс последнего использованного аргумента
         * @throws UsageException если значение параметра отсутствует
         */
        private int output(String[] arguments, int index) throws UsageException {
            String value = valueOf(arguments, index, "--output");
            output = new File(value);
            return index + 1;
        }

        /**
         * Обрабатывает параметр с порядком вывода студентов.
         *
         * @param arguments все аргументы командной строки
         * @param index     индекс текущего аргумента
         * @return индекс последнего использованного аргумента
         * @throws UsageException если значение параметра не распознано
         */
        private int sort(String[] arguments, int index) throws UsageException {
            String value = valueOf(arguments, index, "--sort").toLowerCase(java.util.Locale.ROOT);
            ordering = switch (value) {
                case "source", "ведомость" -> OrderingMode.SOURCE;
                case "score", "оценка" -> OrderingMode.SCORE_DESC;
                case "name", "алфавит" -> OrderingMode.NAME_ASC;
                default -> throw new UsageException("Неизвестный порядок вывода «" + value
                        + "». Допустимо: source, score, name");
            };
            return index + 1;
        }

        /**
         * Обрабатывает параметр с каталогом демонстрационных ведомостей.
         *
         * @param arguments все аргументы командной строки
         * @param index     индекс текущего аргумента
         * @return индекс последнего использованного аргумента
         * @throws UsageException если значение параметра отсутствует
         */
        private int demoDirectory(String[] arguments, int index) throws UsageException {
            demoDirectory = new File(valueOf(arguments, index, "--demo-dir"));
            demo = true;
            return index + 1;
        }

        /**
         * Обрабатывает остальные аргументы: имя файла или ошибка.
         *
         * @param argument текущий аргумент
         * @throws UsageException если аргумент похож на неизвестный параметр
         */
        private void other(String argument) throws UsageException {
            if (argument.startsWith("-")) {
                throw new UsageException("Неизвестный параметр: " + argument);
            }
            inputs.add(new File(argument));
        }

        /**
         * Проверяет собранные параметры и создаёт объект.
         *
         * @return параметры запуска
         * @throws UsageException если параметры противоречат друг другу
         */
        private CliOptions build() throws UsageException {
            if (output != null && !output.getName().toLowerCase(java.util.Locale.ROOT)
                    .endsWith(OUTPUT_EXTENSION)) {
                throw new UsageException("Файл результатов должен иметь расширение "
                        + OUTPUT_EXTENSION + ": " + output.getName());
            }
            if (consoleOnly && output != null) {
                throw new UsageException("Параметры --console-only и --output несовместимы");
            }
            return new CliOptions(inputs, output, demoDirectory, consoleOnly, help, exportOnly,
                    demo, ordering);
        }

        /**
         * Возвращает значение параметра, следующее за текущим аргументом.
         *
         * @param arguments все аргументы командной строки
         * @param index     индекс текущего аргумента
         * @param name      имя параметра для сообщения об ошибке
         * @return значение параметра
         * @throws UsageException если значение отсутствует
         */
        private static String valueOf(String[] arguments, int index, String name)
                throws UsageException {
            if (index + 1 >= arguments.length) {
                throw new UsageException("После параметра " + name + " нужно указать значение");
            }
            return arguments[index + 1];
        }
    }
}
