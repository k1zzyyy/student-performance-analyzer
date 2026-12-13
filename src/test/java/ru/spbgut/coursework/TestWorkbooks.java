package ru.spbgut.coursework;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

/**
 * Класс собирает книги Excel для тестов разбора: корректные ведомости с
 * разным оформлением, ведомости с ошибками, объединёнными ячейками и
 * пустыми книгами. Все файлы создаются в отдельном временном каталоге.
 */
public final class TestWorkbooks {

    /** Название дисциплины в тестовых ведомостях. */
    public static final String SUBJECT = "Разработка защищённых сетевых приложений";

    /** Название группы в тестовых ведомостях. */
    public static final String GROUP = "ИБ-2514";

    private TestWorkbooks() {
    }

    /**
     * Создаёт временный каталог для тестовых файлов.
     *
     * @param prefix префикс имени каталога
     * @return путь к созданному каталогу
     * @throws IOException если каталог не удалось создать
     */
    public static Path createDirectory(String prefix) throws IOException {
        return Files.createTempDirectory(prefix);
    }

    /**
     * Записывает книгу, заполненную по заданному описанию.
     *
     * @param file   целевой файл
     * @param filler действие, заполняющее книгу
     * @return тот же файл
     * @throws IOException если файл не удалось записать
     */
    public static File write(File file, Filler filler) throws IOException {
        try (XSSFWorkbook workbook = new XSSFWorkbook();
             java.io.OutputStream stream = Files.newOutputStream(file.toPath())) {
            filler.fill(workbook);
            workbook.write(stream);
        }
        return file;
    }

    /**
     * Создаёт корректную ведомость с шапкой документа и тремя студентами.
     *
     * @param file целевой файл
     * @return файл ведомости
     * @throws IOException если файл не удалось записать
     */
    public static File validReport(File file) throws IOException {
        return write(file, workbook -> {
            Sheet sheet = workbook.createSheet("Ведомость");
            Row group = sheet.createRow(0);
            group.createCell(0).setCellValue("Группа");
            group.createCell(1).setCellValue(GROUP);
            Row subject = sheet.createRow(1);
            subject.createCell(0).setCellValue("Дисциплина");
            subject.createCell(1).setCellValue(SUBJECT);
            Row date = sheet.createRow(2);
            date.createCell(0).setCellValue("Дата экзамена");
            date.createCell(1).setCellValue("04.11.2025");
            Row header = sheet.createRow(4);
            header.createCell(0).setCellValue("№");
            header.createCell(1).setCellValue("ФИО");
            header.createCell(2).setCellValue("Оценка");
            String[][] students = {
                    {"Иванов Иван Иванович", "5"},
                    {"Петров Пётр Петрович", "4"},
                    {"Сидорова Анна Сергеевна", "3"}
            };
            for (int index = 0; index < students.length; index++) {
                Row row = sheet.createRow(5 + index);
                row.createCell(0).setCellValue(index + 1);
                row.createCell(1).setCellValue(students[index][0]);
                row.createCell(2).setCellValue(students[index][1]);
            }
        });
    }

    /**
     * Создаёт ведомость с переставленными колонками и расширенным заголовком.
     *
     * @param file целевой файл
     * @return файл ведомости
     * @throws IOException если файл не удалось записать
     */
    public static File reorderedColumns(File file) throws IOException {
        return write(file, workbook -> {
            Sheet sheet = workbook.createSheet("Лист1");
            Row header = sheet.createRow(0);
            header.createCell(0).setCellValue("Оценка по предмету");
            header.createCell(1).setCellValue("Ф.И.О.");
            String[][] students = {
                    {"5", "Алексеев Антон Викторович"},
                    {"4,5", "Борисов Кирилл Дмитриевич"},
                    {"не допущен", "Васильева Ксения Олеговна"},
                    {"хор", "Григорьев Никита Сергеевич"},
                    {"удовл", "Дмитриева Анна Игоревна"}
            };
            for (int index = 0; index < students.length; index++) {
                Row row = sheet.createRow(1 + index);
                row.createCell(0).setCellValue(students[index][0]);
                row.createCell(1).setCellValue(students[index][1]);
            }
        });
    }

    /**
     * Создаёт ведомость с ошибочными и пропущенными значениями.
     *
     * @param file целевой файл
     * @return файл ведомости
     * @throws IOException если файл не удалось записать
     */
    public static File reportWithErrors(File file) throws IOException {
        return write(file, workbook -> {
            Sheet sheet = workbook.createSheet("Лист1");
            Row header = sheet.createRow(0);
            header.createCell(0).setCellValue("ФИО");
            header.createCell(1).setCellValue("Оценка");
            String[][] students = {
                    {"Алексеев Антон Викторович", "5"},
                    {"Борисов Кирилл Дмитриевич", "4"},
                    {"Васильева Ксения Олеговна", "хор"},
                    {"Григорьев Никита Сергеевич", ""},
                    {"", "3"},
                    {"Дмитриева Анна Игоревна", "ужас"},
                    {"Емельянов Олег Петрович", "неявка"},
                    {"Зайцев Виктор Леонидович", "7"},
                    {"Ильин Денис Валерьевич", "5"}
            };
            for (int index = 0; index < students.length; index++) {
                Row row = sheet.createRow(1 + index);
                row.createCell(0).setCellValue(students[index][0]);
                row.createCell(1).setCellValue(students[index][1]);
            }
        });
    }

    /**
     * Создаёт книгу без таблицы ведомости.
     *
     * @param file целевой файл
     * @return файл книги
     * @throws IOException если файл не удалось записать
     */
    public static File emptyWorkbook(File file) throws IOException {
        return write(file, workbook -> {
            Sheet sheet = workbook.createSheet("Пусто");
            sheet.createRow(0).createCell(0).setCellValue("Ведомость не заполнена");
        });
    }

    /**
     * Создаёт ведомость с отдельной колонкой «Допуск».
     *
     * @param file целевой файл
     * @return файл ведомости
     * @throws IOException если файл не удалось записать
     */
    public static File admissionColumn(File file) throws IOException {
        return write(file, workbook -> {
            Sheet sheet = workbook.createSheet("Ведомость");
            Row header = sheet.createRow(0);
            header.createCell(0).setCellValue("ФИО");
            header.createCell(1).setCellValue("Оценка");
            header.createCell(2).setCellValue("Допуск");
            String[][] students = {
                    {"Алексеев Антон Викторович", "5", "допущен"},
                    {"Борисов Кирилл Дмитриевич", "4", "не допущен"},
                    {"Васильева Ксения Олеговна", "3", "допущен"}
            };
            for (int index = 0; index < students.length; index++) {
                Row row = sheet.createRow(1 + index);
                row.createCell(0).setCellValue(students[index][0]);
                row.createCell(1).setCellValue(students[index][1]);
                row.createCell(2).setCellValue(students[index][2]);
            }
        });
    }

    /**
     * Создаёт ведомость с двумя столбцами оценок.
     *
     * @param file целевой файл
     * @return файл ведомости
     * @throws IOException если файл не удалось записать
     */
    public static File twoGradeColumns(File file) throws IOException {
        return write(file, workbook -> {
            Sheet sheet = workbook.createSheet("Ведомость");
            Row header = sheet.createRow(0);
            header.createCell(0).setCellValue("ФИО");
            header.createCell(1).setCellValue("Итоговая оценка");
            header.createCell(2).setCellValue("Оценка за экзамен");
            Row row = sheet.createRow(1);
            row.createCell(0).setCellValue("Иванов Иван Иванович");
            row.createCell(1).setCellValue("5");
            row.createCell(2).setCellValue("4");
        });
    }

    /**
     * Создаёт ведомость с объединённой ячейкой ФИО и двумя оценками.
     *
     * @param file целевой файл
     * @return файл ведомости
     * @throws IOException если файл не удалось записать
     */
    public static File mergedNames(File file) throws IOException {
        return write(file, workbook -> {
            Sheet sheet = workbook.createSheet("Ведомость");
            Row header = sheet.createRow(0);
            header.createCell(0).setCellValue("ФИО");
            header.createCell(1).setCellValue("Оценка");
            Row first = sheet.createRow(1);
            first.createCell(0).setCellValue("Иванов Иван Иванович; Петров Пётр Петрович");
            first.createCell(1).setCellValue("5");
            Row second = sheet.createRow(2);
            second.createCell(1).setCellValue("4");
            sheet.addMergedRegion(new CellRangeAddress(1, 2, 0, 0));
        });
    }

    /**
     * Создаёт ведомость, в которой много строк и хватает данных для статистики.
     *
     * @param file     целевой файл
     * @param students список строк «ФИО; оценка»
     * @return файл ведомости
     * @throws IOException если файл не удалось записать
     */
    public static File reportFrom(File file, List<String> students) throws IOException {
        return write(file, workbook -> {
            Sheet sheet = workbook.createSheet("Ведомость");
            Row header = sheet.createRow(0);
            header.createCell(0).setCellValue("ФИО");
            header.createCell(1).setCellValue("Оценка");
            int row = 1;
            for (String student : students) {
                String[] parts = student.split(";", -1);
                Row dataRow = sheet.createRow(row++);
                dataRow.createCell(0).setCellValue(parts[0]);
                dataRow.createCell(1).setCellValue(parts.length > 1 ? parts[1] : "");
            }
        });
    }

    /**
     * Заполнение книги тестовыми данными.
     */
    @FunctionalInterface
    public interface Filler {

        /**
         * Заполняет книгу.
         *
         * @param workbook книга Excel
         */
        void fill(XSSFWorkbook workbook);
    }
}
