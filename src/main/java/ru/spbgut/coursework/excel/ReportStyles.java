package ru.spbgut.coursework.excel;

import org.apache.poi.ss.usermodel.BorderStyle;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.HorizontalAlignment;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.VerticalAlignment;
import org.apache.poi.ss.usermodel.Workbook;

/**
 * Набор стилей оформления книги результатов.
 *
 * <p>Стили создаются один раз на книгу и переиспользуются во всех таблицах:
 * это уменьшает размер файла и обеспечивает единое оформление отчёта.</p>
 */
final class ReportStyles {

    /** Формат числа с двумя знаками после запятой. */
    private static final String DECIMAL_FORMAT = "0.00";

    /** Формат доли в процентах. */
    private static final String PERCENT_FORMAT = "0.00\" %\"";

    private final CellStyle title;
    private final CellStyle parameter;
    private final CellStyle value;
    private final CellStyle header;
    private final CellStyle number;
    private final CellStyle share;
    private final CellStyle warning;

    /**
     * Создаёт набор стилей для книги.
     *
     * @param workbook книга результатов
     */
    ReportStyles(Workbook workbook) {
        Font titleFont = boldFont(workbook, (short) 14);
        Font boldFont = boldFont(workbook, (short) 11);
        Font regularFont = regularFont(workbook);

        title = create(workbook, titleFont, HorizontalAlignment.LEFT);
        parameter = create(workbook, boldFont, HorizontalAlignment.LEFT);
        value = create(workbook, regularFont, HorizontalAlignment.LEFT);
        header = create(workbook, boldFont, HorizontalAlignment.CENTER);
        header.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
        header.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        header.setWrapText(true);
        applyBorders(header);

        number = create(workbook, regularFont, HorizontalAlignment.CENTER);
        applyBorders(number);

        share = create(workbook, regularFont, HorizontalAlignment.CENTER);
        share.setDataFormat(workbook.createDataFormat().getFormat(PERCENT_FORMAT));

        warning = create(workbook, regularFont, HorizontalAlignment.LEFT);
        warning.setWrapText(true);
    }

    /**
     * Стиль заголовка документа.
     *
     * @return стиль ячейки
     */
    CellStyle title() {
        return title;
    }

    /**
     * Стиль названия параметра.
     *
     * @return стиль ячейки
     */
    CellStyle parameter() {
        return parameter;
    }

    /**
     * Стиль значения.
     *
     * @return стиль ячейки
     */
    CellStyle value() {
        return value;
    }

    /**
     * Стиль заголовка таблицы.
     *
     * @return стиль ячейки
     */
    CellStyle header() {
        return header;
    }

    /**
     * Стиль целого числа.
     *
     * @return стиль ячейки
     */
    CellStyle number() {
        return number;
    }

    /**
     * Стиль доли в процентах.
     *
     * @return стиль ячейки
     */
    CellStyle share() {
        return share;
    }

    /**
     * Стиль замечания.
     *
     * @return стиль ячейки
     */
    CellStyle warning() {
        return warning;
    }

    /**
     * Создаёт базовый стиль ячейки.
     *
     * @param workbook  книга
     * @param font      шрифт
     * @param alignment выравнивание
     * @return стиль ячейки
     */
    private static CellStyle create(Workbook workbook, Font font, HorizontalAlignment alignment) {
        CellStyle style = workbook.createCellStyle();
        style.setFont(font);
        style.setAlignment(alignment);
        style.setVerticalAlignment(VerticalAlignment.CENTER);
        return style;
    }

    /**
     * Создаёт жирный шрифт.
     *
     * @param workbook книга
     * @param size     размер шрифта в пунктах
     * @return шрифт
     */
    private static Font boldFont(Workbook workbook, short size) {
        Font font = workbook.createFont();
        font.setFontName("Calibri");
        font.setFontHeightInPoints(size);
        font.setBold(true);
        return font;
    }

    /**
     * Создаёт обычный шрифт.
     *
     * @param workbook книга
     * @return шрифт
     */
    private static Font regularFont(Workbook workbook) {
        Font font = workbook.createFont();
        font.setFontName("Calibri");
        font.setFontHeightInPoints((short) 11);
        return font;
    }

    /**
     * Добавляет стилю тонкие границы по всем сторонам.
     *
     * @param style стиль ячейки
     */
    private static void applyBorders(CellStyle style) {
        style.setBorderTop(BorderStyle.THIN);
        style.setBorderBottom(BorderStyle.THIN);
        style.setBorderLeft(BorderStyle.THIN);
        style.setBorderRight(BorderStyle.THIN);
    }
}
