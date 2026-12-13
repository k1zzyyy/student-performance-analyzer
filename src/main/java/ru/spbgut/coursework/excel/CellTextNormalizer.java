package ru.spbgut.coursework.excel;

import java.util.Locale;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.CellValue;
import org.apache.poi.ss.usermodel.DateUtil;
import org.apache.poi.ss.usermodel.FormulaEvaluator;

/**
 * Извлечение текста из ячеек книги Excel.
 *
 * <p>Класс приводит содержимое ячейки к единому виду: заменяет неразрывные и
 * невидимые пробелы, схлопывает повторяющиеся пробелы, убирает пробелы по
 * краям, а числа выводит без лишней дробной части. Благодаря этому заголовки
 * колонок и оценки распознаются одинаково во всех поддерживаемых форматах
 * книг (xlsx, xlsm, xls).</p>
 */
public final class CellTextNormalizer {

    /** Невидимые и неразрывные символы, встречающиеся в ведомостях. */
    private static final String[] INVISIBLE_MARKS = {"\u00A0", "\u2007", "\u202F", "\u200B", "\uFEFF"};

    /** Регулярное выражение для повторяющихся пробельных символов. */
    private static final String WHITESPACE = "\\s+";

    /** Погрешность сравнения чисел при выводе целых значений. */
    private static final double INTEGER_TOLERANCE = 1e-9;

    private CellTextNormalizer() {
    }

    /**
     * Возвращает нормализованный текст ячейки.
     *
     * <p>Для формулы используется вычисленный результат. Даты выводятся в
     * виде {@code dd.MM.yyyy}, чтобы их можно было распознать в шапке
     * ведомости.</p>
     *
     * @param cell      ячейка или {@code null}
     * @param evaluator вычислитель формул или {@code null}
     * @return нормализованный текст; пустая строка для пустой ячейки
     */
    public static String textOf(Cell cell, FormulaEvaluator evaluator) {
        if (cell == null) {
            return "";
        }
        return switch (effectiveType(cell)) {
            case STRING -> normalize(cell.getRichStringCellValue().getString());
            case NUMERIC -> numericText(cell);
            case BOOLEAN -> normalize(String.valueOf(cell.getBooleanCellValue()));
            case FORMULA -> formulaText(cell, evaluator);
            default -> "";
        };
    }

    /**
     * Приводит строку к нормализованному виду.
     *
     * @param raw исходная строка
     * @return строка без лишних пробелов по краям либо пустая строка
     */
    public static String normalize(String raw) {
        if (raw == null) {
            return "";
        }
        String result = raw;
        for (String mark : INVISIBLE_MARKS) {
            result = result.replace(mark, " ");
        }
        result = result.replace("\r", " ").replace("\n", " ").replace("\t", " ");
        return result.replaceAll(WHITESPACE, " ").strip();
    }

    /**
     * Приводит заголовок колонки к виду, пригодному для сравнения.
     *
     * @param raw текст заголовка
     * @return заголовок в нижнем регистре без точек и буквы «ё»
     */
    public static String normalizeHeader(String raw) {
        return normalize(raw).toLowerCase(Locale.ROOT)
                .replace(".", "")
                .replace("ё", "е");
    }

    /**
     * Форматирует число: целые значения без дробной части.
     *
     * @param value число
     * @return строка вида «5» или «4.5»
     */
    public static String formatNumber(double value) {
        if (Math.abs(value - Math.rint(value)) < INTEGER_TOLERANCE) {
            return String.valueOf((long) Math.rint(value));
        }
        return String.valueOf(value);
    }

    /**
     * Возвращает текст числовой ячейки с учётом формата даты.
     *
     * @param cell числовая ячейка
     * @return дата в формате {@code dd.MM.yyyy} либо число в виде текста
     */
    private static String numericText(Cell cell) {
        if (DateUtil.isCellDateFormatted(cell)) {
            java.time.LocalDateTime moment = cell.getLocalDateTimeCellValue();
            String time = moment.toLocalTime().toString();
            if ("00:00".equals(time)) {
                return normalize(moment.format(java.time.format.DateTimeFormatter.ofPattern("dd.MM.yyyy")));
            }
            return normalize(moment.format(java.time.format.DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm")));
        }
        return normalize(formatNumber(cell.getNumericCellValue()));
    }

    /**
     * Определяет фактический тип ячейки с учётом результата формулы.
     *
     * @param cell ячейка
     * @return тип содержимого
     */
    private static CellType effectiveType(Cell cell) {
        CellType type = cell.getCellType();
        if (type != CellType.FORMULA) {
            return type;
        }
        return switch (cell.getCachedFormulaResultType()) {
            case STRING, NUMERIC, BOOLEAN -> cell.getCachedFormulaResultType();
            default -> CellType.STRING;
        };
    }

    /**
     * Возвращает текст ячейки с формулой.
     *
     * @param cell      ячейка с формулой
     * @param evaluator вычислитель формул
     * @return нормализованный текст результата формулы
     */
    private static String formulaText(Cell cell, FormulaEvaluator evaluator) {
        if (evaluator != null) {
            try {
                CellValue value = evaluator.evaluate(cell);
                if (value != null && value.getCellType() == CellType.NUMERIC) {
                    return normalize(formatNumber(value.getNumberValue()));
                }
                if (value != null && value.getCellType() == CellType.STRING) {
                    return normalize(value.getStringValue());
                }
            } catch (RuntimeException brokenFormula) {
                // Повреждённая формула — используем сохранённый результат.
            }
        }
        if (cell.getCachedFormulaResultType() == CellType.NUMERIC) {
            return normalize(formatNumber(cell.getNumericCellValue()));
        }
        if (cell.getCachedFormulaResultType() == CellType.STRING) {
            return normalize(cell.getStringCellValue());
        }
        return "";
    }
}
