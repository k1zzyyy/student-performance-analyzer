package ru.spbgut.coursework.demo;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.util.List;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.apache.poi.ss.usermodel.BorderStyle;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.HorizontalAlignment;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import ru.spbgut.coursework.exception.WorkbookException;

/**
 * Генерация демонстрационных отчётных ведомостей.
 *
 * <p>Класс создаёт примеры файлов, которые используются при защите работы и
 * для скриншотов отчёта:</p>
 * <ul>
 *   <li>корректная ведомость группы ИБ-2514 с датой-праздником (4 ноября);</li>
 *   <li>ведомость без даты и группы, с переставленными колонками, расширенным
 *       заголовком «Оценка по предмету» и доп. колонкой оценок.</li>
 * </ul>
 */
public final class DemoDataGenerator {

    private static final Logger LOG = LogManager.getLogger(DemoDataGenerator.class);

    /** Имя файла корректной ведомости. */
    static final String VALID_FILE_NAME = "vedomost-ИБ-2514.xlsx";

    /** Имя файла ведомости с расширенным оформлением. */
    static final String EXTENDED_FILE_NAME = "vedomost-переставленные-колонки.xlsx";

    /** Дисциплина демонстрационной ведомости. */
    private static final String SUBJECT = "Разработка защищённых сетевых приложений";

    /** Группа демонстрационной ведомости. */
    private static final String GROUP = "ИБ-2514";

    /** Дата демонстрационной ведомости (4 ноября — праздник). */
    private static final String DATE = "04.11.2025";

    /** Студенты демонстрационной ведомости и их оценки. */
    private static final List<String[]> STUDENTS = List.of(
            new String[] {"Иванов Иван Иванович", "5"},
            new String[] {"Петров Пётр Петрович", "4"},
            new String[] {"Сидорова Анна Сергеевна", "5"},
            new String[] {"Кузнецов Артём Олегович", "3"},
            new String[] {"Смирнова Ольга Дмитриевна", "4"},
            new String[] {"Волков Денис Андреевич", "5"},
            new String[] {"Морозова Екатерина Ильинична", "4"},
            new String[] {"Новиков Сергей Валерьевич", "3"},
            new String[] {"Фёдорова Мария Александровна", "5"},
            new String[] {"Соколов Кирилл Романович", "2"},
            new String[] {"Попова Виктория Павловна", "4"},
            new String[] {"Лебедев Максим Юрьевич", "3"},
            new String[] {"Козлова Алина Витальевна", "5"},
            new String[] {"Никитин Павел Сергеевич", "4"},
            new String[] {"Егорова Дарья Олеговна", "не допущен"},
            new String[] {"Медведев Роман Владимирович", "3"},
            new String[] {"Орлова Софья Евгеньевна", "4"},
            new String[] {"Захаров Илья Николаевич", "не допущен"},
            new String[] {"Соловьёва Полина Максимовна", "5"},
            new String[] {"Белов Григорий Артёмович", "3"});

    /**
     * Создаёт демонстрационные ведомости в указанном каталоге.
     *
     * @param directory каталог для файлов
     * @return список созданных файлов
     * @throws WorkbookException если файлы не удалось записать
     */
    public List<File> writeDemoFiles(File directory) throws WorkbookException {
        if (directory == null) {
            throw new WorkbookException("Не указан каталог для демонстрационных ведомостей");
        }
        if (!directory.exists() && !directory.mkdirs()) {
            throw new WorkbookException("Не удалось создать каталог: " + directory.getAbsolutePath());
        }
        File valid = new File(directory, VALID_FILE_NAME);
        File extended = new File(directory, EXTENDED_FILE_NAME);
        writeValidReport(valid);
        writeExtendedReport(extended);
        return List.of(valid, extended);
    }

    /**
     * Создаёт корректную демонстрационную ведомость группы ИБ-2514.
     *
     * @param output файл ведомости
     * @throws WorkbookException если файл не удалось записать
     */
    public void writeValidReport(File output) throws WorkbookException {
        write(output, workbook -> {
            Sheet sheet = workbook.createSheet("Ведомость");
            int row = writeTitle(sheet, 0, GROUP, SUBJECT, DATE);
            row = writeHeaderRow(sheet, row, new String[] {"№", "ФИО", "Оценка"});
            for (int index = 0; index < STUDENTS.size(); index++) {
                Row dataRow = sheet.createRow(row + index);
                dataRow.createCell(0).setCellValue(index + 1);
                dataRow.createCell(1).setCellValue(STUDENTS.get(index)[0]);
                dataRow.createCell(2).setCellValue(STUDENTS.get(index)[1]);
            }
            sheet.setColumnWidth(0, 6 * 256);
            sheet.setColumnWidth(1, 42 * 256);
            sheet.setColumnWidth(2, 18 * 256);
        });
    }

    /**
     * Создаёт ведомость с другим оформлением: колонки переставлены, заголовок
     * оценки расширен, добавлены колонки «Допуск» и «Экзаменационная оценка».
     *
     * @param output файл ведомости
     * @throws WorkbookException если файл не удалось записать
     */
    public void writeExtendedReport(File output) throws WorkbookException {
        write(output, workbook -> {
            Sheet sheet = workbook.createSheet("Лист1");
            int row = 0;
            row = writeHeaderRow(sheet, row, new String[] {"Оценка по предмету", "ФИО", "Допуск"});
            for (String[] student : STUDENTS) {
                Row dataRow = sheet.createRow(row);
                dataRow.createCell(0).setCellValue(student[1]);
                dataRow.createCell(1).setCellValue(student[0]);
                dataRow.createCell(2).setCellValue("не допущен".equals(student[1])
                        ? "не допущен" : "допущен");
                row++;
            }
            sheet.setColumnWidth(0, 22 * 256);
            sheet.setColumnWidth(1, 42 * 256);
            sheet.setColumnWidth(2, 16 * 256);
        });
    }

    /**
     * Записывает книгу по описанию содержимого.
     *
     * @param output файл
     * @param filler действие, заполняющее книгу
     * @throws WorkbookException если файл не удалось записать
     */
    private void write(File output, WorkbookFiller filler) throws WorkbookException {
        File parent = output.getAbsoluteFile().getParentFile();
        if (parent != null && !parent.exists() && !parent.mkdirs()) {
            throw new WorkbookException("Не удалось создать каталог: " + parent);
        }
        try (XSSFWorkbook workbook = new XSSFWorkbook();
             OutputStream stream = new FileOutputStream(output)) {
            filler.fill(workbook);
            workbook.write(stream);
            LOG.info("Создана демонстрационная ведомость: {}", output.getAbsolutePath());
        } catch (IOException exception) {
            throw new WorkbookException("Не удалось записать ведомость: " + output.getName(), exception);
        }
    }

    /**
     * Записывает шапку документа: группу, дисциплину и дату.
     *
     * @param sheet   лист
     * @param row     номер строки (с нуля)
     * @param group   название группы
     * @param subject название дисциплины
     * @param date    дата ведомости
     * @return номер следующей строки
     */
    private int writeTitle(Sheet sheet, int row, String group, String subject, String date) {
        Font bold = sheet.getWorkbook().createFont();
        bold.setBold(true);
        CellStyle style = sheet.getWorkbook().createCellStyle();
        style.setFont(bold);
        int current = row;
        current = writePair(sheet, current, "Группа", group, style);
        current = writePair(sheet, current, "Дисциплина", subject, style);
        current = writePair(sheet, current, "Дата экзамена", date, style);
        return current + 1;
    }

    /**
     * Записывает строку «название — значение».
     *
     * @param sheet лист
     * @param row   номер строки (с нуля)
     * @param name  название
     * @param value значение
     * @param style стиль
     * @return номер следующей строки
     */
    private int writePair(Sheet sheet, int row, String name, String value, CellStyle style) {
        Row dataRow = sheet.createRow(row);
        dataRow.createCell(0).setCellValue(name);
        dataRow.createCell(1).setCellValue(value);
        dataRow.getCell(0).setCellStyle(style);
        return row + 1;
    }

    /**
     * Записывает шапку таблицы.
     *
     * @param sheet   лист
     * @param row     номер строки (с нуля)
     * @param columns названия колонок
     * @return номер следующей строки
     */
    private int writeHeaderRow(Sheet sheet, int row, String[] columns) {
        Font bold = sheet.getWorkbook().createFont();
        bold.setBold(true);
        CellStyle style = sheet.getWorkbook().createCellStyle();
        style.setFont(bold);
        style.setAlignment(HorizontalAlignment.CENTER);
        style.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        style.setBorderTop(BorderStyle.THIN);
        style.setBorderBottom(BorderStyle.THIN);
        Row headerRow = sheet.createRow(row);
        for (int column = 0; column < columns.length; column++) {
            headerRow.createCell(column).setCellValue(columns[column]);
            headerRow.getCell(column).setCellStyle(style);
        }
        return row + 1;
    }

    /**
     * Заполнение книги демонстрационными данными.
     */
    @FunctionalInterface
    private interface WorkbookFiller {

        /**
         * Заполняет книгу.
         *
         * @param workbook книга Excel
         */
        void fill(XSSFWorkbook workbook);
    }
}
