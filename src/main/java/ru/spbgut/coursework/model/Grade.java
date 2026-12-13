package ru.spbgut.coursework.model;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Итоговая оценка студента по предмету.
 *
 * <p>Оценки 2–5 используются при расчёте среднего балла и максимальной оценки.
 * Кроме числовой оценки, в отчётной ведомости допускается пометка
 * «не допущен» (варианты «не допущен», «н/д», «неявка», «отсутствует»).
 * В этом случае {@link #numericValue()} возвращает {@link Optional#empty()},
 * а {@link #isAdmitted()} — {@code false}; такая оценка не участвует в расчёте
 * среднего балла и максимальной оценки.</p>
 */
public enum Grade {

    /** Оценка 5 — «отлично». */
    EXCELLENT(5, true),

    /** Оценка 4 — «хорошо». */
    GOOD(4, true),

    /** Оценка 3 — «удовлетворительно». */
    SATISFACTORY(3, true),

    /** Оценка 2 — «неудовлетворительно». */
    UNSATISFACTORY(2, true),

    /** Студент не допущен к экзамену либо оценка отсутствует. */
    NOT_ADMITTED(0, false);

    /** Минимальная допустимая числовая оценка. */
    public static final int MIN_VALUE = 2;

    /** Максимальная допустимая числовая оценка. */
    public static final int MAX_VALUE = 5;

    /**
     * Пометки, которыми в ведомости обозначают отсутствие допуска к экзамену.
     * Сравнение выполняется с текстом, приведённым к верхнему регистру.
     */
    private static final List<String> NOT_ADMITTED_MARKERS = List.of(
            "НЕ ДОПУЩЕН", "НЕДОПУЩЕН", "НЕ ДОП", "НЕДОП", "Н/Д", "НД", "НЕЯВКА",
            "ОТСУТСТВУЕТ", "НЕТ ОЦЕНКИ", "-", "—", "?"
    );

    /**
     * Запись вида «балл, десятая доля» — например, «4,5» или «4.9». В таких
     * записях оценка определяется целой частью балла, а десятая доля лишь
     * уточняет её. Одно целое число («5») тоже считается оценкой.
     */
    private static final Pattern FRACTIONAL_GRADE = Pattern.compile("(\\d{1,2})(,|\\.)(\\d{1,2})");

    private final int numericValue;
    private final boolean admitted;

    /**
     * Создаёт значение перечисления с числовым баллом.
     *
     * @param numericValue числовой балл (0 для пометки «не допущен»)
     * @param admitted     допущен ли студент к экзамену
     */
    Grade(int numericValue, boolean admitted) {
        this.numericValue = numericValue;
        this.admitted = admitted;
    }

    /**
     * Числовой балл оценки.
     *
     * @return балл от 2 до 5 либо пустое значение, если студент не допущен
     */
    public Optional<Integer> numericValue() {
        return admitted ? Optional.of(numericValue) : Optional.empty();
    }

    /**
     * Числовой балл оценки без обёртки {@link Optional}.
     *
     * @return балл от 2 до 5 либо {@code 0}, если студент не допущен
     */
    public int score() {
        return numericValue;
    }

    /**
     * Признак допуска студента к экзамену.
     *
     * @return {@code true}, если в ведомости стоит числовая оценка
     */
    public boolean isAdmitted() {
        return admitted;
    }

    /**
     * Подпись оценки для вывода в отчёте и графическом интерфейсе.
     *
     * @return человекочитаемое название оценки
     */
    public String displayName() {
        return switch (this) {
            case EXCELLENT -> "Отлично (5)";
            case GOOD -> "Хорошо (4)";
            case SATISFACTORY -> "Удовлетворительно (3)";
            case UNSATISFACTORY -> "Неудовлетворительно (2)";
            case NOT_ADMITTED -> "Не допущен";
        };
    }

    /**
     * Категория успеваемости, к которой относится оценка.
     *
     * @return категория для статистики группы
     */
    public GradeCategory category() {
        return switch (this) {
            case EXCELLENT -> GradeCategory.EXCELLENT;
            case GOOD -> GradeCategory.GOOD;
            case SATISFACTORY -> GradeCategory.SATISFACTORY;
            case UNSATISFACTORY -> GradeCategory.UNSATISFACTORY;
            case NOT_ADMITTED -> GradeCategory.NOT_ADMITTED;
        };
    }

    /**
     * Находит числовую оценку по баллу.
     *
     * @param value балл от 2 до 5
     * @return оценка либо пустое значение, если балл вне допустимого диапазона
     */
    public static Optional<Grade> ofScore(int value) {
        return Arrays.stream(values())
                .filter(grade -> grade.admitted && grade.numericValue == value)
                .findFirst();
    }

    /**
     * Распознаёт оценку из текста ячейки ведомости.
     *
     * <p>Допускаются числа («5», «4», «4,5»), словесные записи («отлично»,
     * «хор», «удовл», «неуд») и пометки об отсутствии допуска («не допущен»,
     * «н/д», «неявка»). Число вне диапазона 2–5 считается нераспознанным,
     * чтобы не искажать статистику группы.</p>
     *
     * @param raw исходный текст ячейки
     * @return оценка либо пустое значение, если текст не распознан
     */
    public static Optional<Grade> parse(String raw) {
        if (raw == null) {
            return Optional.empty();
        }
        String value = raw.trim().toUpperCase(java.util.Locale.ROOT);
        if (value.isEmpty() || value.equals("-") || value.equals("—") || value.equals("–")) {
            return value.isEmpty() ? Optional.empty() : Optional.of(NOT_ADMITTED);
        }
        if (matchesNotAdmittedMarker(value)) {
            return Optional.of(NOT_ADMITTED);
        }
        if (Character.isDigit(value.charAt(value.length() - 1))) {
            Optional<Grade> grade = ofScore(scaledGrade(value));
            return grade.isPresent() ? grade : parseByWord(value);
        }
        return parseByWord(value);
    }

    /**
     * Список числовых оценок 2–5 в порядке убывания.
     *
     * @return неизменяемый список числовых оценок
     */
    public static List<Grade> numericGrades() {
        return Arrays.stream(values())
                .filter(Grade::isAdmitted)
                .collect(Collectors.toUnmodifiableList());
    }

    /**
     * Приводит запись числа к оценке.
     *
     * <p>Дробные записи в ведомостях встречаются как «4,5» и «4.9»: это
     * средний балл, и оценкой служит его целая часть. Записи «5», «5.0»
     * означают оценку 5. Число вне диапазона 2–5 остаётся нераспознанным,
     * чтобы не искажать статистику группы.</p>
     *
     * @param value текст оценки (в верхнем регистре, без пробелов по краям)
     * @return целое значение оценки либо {@code -1}, если число не распознано
     */
    private static int scaledGrade(String value) {
        String digits = value.replace(",", ".").strip();
        Matcher fractional = FRACTIONAL_GRADE.matcher(digits);
        if (fractional.matches()) {
            return parseWhole(fractional.group(1));
        }
        return parseWhole(digits.replaceAll("\\.0+$", ""));
    }

    /**
     * Разбирает запись целого числа, совместимую с оценкой.
     *
     * @param whole запись числа без дробной части
     * @return значение оценки либо {@code -1}, если число не распознано
     */
    private static int parseWhole(String whole) {
        if (whole.isEmpty() || whole.length() > 2 || !whole.chars().allMatch(Character::isDigit)) {
            return -1;
        }
        return Integer.parseInt(whole);
    }

    /**
     * Проверяет, является ли текст пометкой об отсутствии допуска.
     *
     * @param value текст в верхнем регистре
     * @return {@code true}, если текст совпадает с одной из известных пометок
     */
    private static boolean matchesNotAdmittedMarker(String value) {
        return NOT_ADMITTED_MARKERS.stream().anyMatch(value::equals);
    }

    /**
     * Распознаёт оценку по словесной записи.
     *
     * @param value текст в верхнем регистре
     * @return оценка либо пустое значение, если слово неизвестно
     */
    private static Optional<Grade> parseByWord(String value) {
        if (value.startsWith("ОТЛ")) {
            return Optional.of(EXCELLENT);
        }
        if (value.startsWith("ХОР")) {
            return Optional.of(GOOD);
        }
        if (value.startsWith("УДОВ")) {
            return Optional.of(SATISFACTORY);
        }
        if (value.startsWith("НЕУД")) {
            return Optional.of(UNSATISFACTORY);
        }
        return Optional.empty();
    }
}
