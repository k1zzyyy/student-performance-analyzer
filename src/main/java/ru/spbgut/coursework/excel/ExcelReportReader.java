package ru.spbgut.coursework.excel;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.apache.poi.EncryptedDocumentException;
import org.apache.poi.UnsupportedFileFormatException;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.DateUtil;
import org.apache.poi.ss.usermodel.FormulaEvaluator;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.apache.poi.ss.util.CellRangeAddress;

import ru.spbgut.coursework.exception.InvalidReportException;
import ru.spbgut.coursework.exception.WorkbookException;
import ru.spbgut.coursework.model.CalendarDate;
import ru.spbgut.coursework.model.Grade;
import ru.spbgut.coursework.model.ParsedStudent;

/**
 * Чтение отчётной ведомости из файла Excel.
 *
 * <p>Разбор устойчив к разному оформлению ведомостей:</p>
 * <ol>
 *   <li>листы книги и строки листа перебираются сверху вниз, пока не
 *       встретится строка с колонками «ФИО» и «Оценка»: порядок колонок и
 *       лишние колонки допускаются;</li>
 *   <li>над шапкой ищутся название дисциплины, название группы и дата;</li>
 *   <li>разбираются строки таблицы до двух подряд пустых строк;</li>
 *   <li>если ФИО записаны в объединённой ячейке, студент из строки с оценкой
 *       получает своё ФИО из списка, записанного в ячейке;</li>
 *   <li>оценки, пометки «не допущен» и отметки в колонке «Допуск» (если она
 *       есть) распознаются автоматически;</li>
 *   <li>некорректные строки не прерывают обработку, а попадают в список
 *       замечаний {@link ParsedWorkbook#errors()}.</li>
 * </ol>
 */
public final class ExcelReportReader {

    private static final Logger LOG = LogManager.getLogger(ExcelReportReader.class);

    /** Максимальное число просматриваемых строк в поисках шапки. */
    private static final int HEADER_SEARCH_LIMIT = 80;

    /** Число подряд идущих пустых строк, после которого разбор листа останавливается. */
    private static final int EMPTY_STREAK_LIMIT = 2;

    /** Расширения файлов, поддерживаемые библиотекой Apache POI. */
    private static final List<String> SUPPORTED_EXTENSIONS = List.of(".xlsx", ".xlsm", ".xls");

    /** Ключевые слова перед названием дисциплины. */
    private static final List<String> SUBJECT_KEYS = List.of("дисциплина", "предмет", "subject");

    /** Ключевые слова перед названием группы. */
    private static final List<String> GROUP_KEYS = List.of("группа", "учебная группа", "group");

    /** Шаблон даты в тексте. */
    private static final Pattern DATE_PATTERN =
            Pattern.compile("(\\d{1,2})\\s*[.\\-/]\\s*(\\d{1,2})\\s*[.\\-/]\\s*(\\d{2,4})");

    /** Разделители нескольких ФИО в одной объединённой ячейке. */
    private static final String NAME_SEPARATORS = "[;\\n]";

    /** Признаки отказа в допуске к экзамену. */
    private static final List<String> REFUSAL_WORDS =
            List.of("НЕ ДОПУЩЕН", "НЕДОПУЩЕН", "НЕ ДОП", "НЕДОП", "НЕ ДОПУЩЕНА", "НЕТ", "Н", "-", "—", "НЕЯВКА");

    private final DataFormatter formatter = new DataFormatter(Locale.ROOT);

    /**
     * Читает ведомость из файла.
     *
     * @param file файл Excel с отчётной ведомостью
     * @return результат разбора
     * @throws WorkbookException      если файл не найден, повреждён или защищён паролем
     * @throws InvalidReportException если таблица не найдена или не содержит записей
     */
    public ParsedWorkbook read(File file) throws WorkbookException, InvalidReportException {
        validateFile(file);
        LOG.info("Чтение ведомости: {}", file.getAbsolutePath());
        try (Workbook workbook = WorkbookFactory.create(file, null, true)) {
            if (workbook.getNumberOfSheets() == 0) {
                throw new InvalidReportException("Книга Excel не содержит ни одного листа");
            }
            return readWorkbook(file.getName(), workbook);
        } catch (EncryptedDocumentException encrypted) {
            throw new WorkbookException("Файл защищён паролем и не может быть прочитан", encrypted);
        } catch (UnsupportedFileFormatException unsupported) {
            throw new WorkbookException("Файл «" + file.getName()
                    + "» не является книгой Excel или имеет неподдерживаемый формат", unsupported);
        } catch (FileNotFoundException notFound) {
            throw new WorkbookException("Файл ведомости недоступен: " + file.getName(), notFound);
        } catch (IOException broken) {
            throw new WorkbookException("Не удалось открыть файл «" + file.getName()
                    + "» как книгу Excel. Возможно, файл повреждён или имеет другой формат.", broken);
        }
    }

    /**
     * Проверяет расширение файла.
     *
     * @param file проверяемый файл
     * @return {@code true}, если расширение поддерживается
     */
    public static boolean hasSupportedExtension(File file) {
        if (file == null) {
            return false;
        }
        String name = file.getName().toLowerCase(Locale.ROOT);
        return SUPPORTED_EXTENSIONS.stream().anyMatch(name::endsWith);
    }

    /**
     * Проверяет корректность исходного файла.
     *
     * @param file проверяемый файл
     * @throws WorkbookException если файл отсутствует, недоступен или не является книгой Excel
     */
    private void validateFile(File file) throws WorkbookException {
        if (file == null) {
            throw new WorkbookException("Не указан файл ведомости");
        }
        if (!file.exists()) {
            throw new WorkbookException("Файл ведомости не найден: " + file.getAbsolutePath());
        }
        if (!file.isFile()) {
            throw new WorkbookException("Указанный путь не является файлом: " + file.getAbsolutePath());
        }
        if (!file.canRead()) {
            throw new WorkbookException("Нет прав на чтение файла: " + file.getAbsolutePath());
        }
        if (!hasSupportedExtension(file)) {
            throw new WorkbookException("Неподдерживаемый формат файла «" + file.getName()
                    + "». Ожидается книга Excel (.xlsx, .xlsm или .xls)");
        }
    }

    /**
     * Перебирает листы книги в поисках таблицы ведомости.
     *
     * @param fileName имя файла
     * @param workbook книга Excel
     * @return результат разбора
     * @throws InvalidReportException если таблица не найдена ни на одном листе
     */
    private ParsedWorkbook readWorkbook(String fileName, Workbook workbook)
            throws InvalidReportException {
        FormulaEvaluator evaluator = workbook.getCreationHelper().createFormulaEvaluator();
        List<String> skippedSheets = new ArrayList<>();
        for (int index = 0; index < workbook.getNumberOfSheets(); index++) {
            Sheet sheet = workbook.getSheetAt(index);
            Optional<SheetTable> table;
            try {
                table = findTable(sheet, evaluator);
            } catch (RuntimeException brokenSheet) {
                LOG.warn("Лист «{}» пропущен из-за ошибки чтения: {}",
                        sheet.getSheetName(), brokenSheet.getMessage());
                skippedSheets.add(sheet.getSheetName());
                continue;
            }
            if (table.isPresent()) {
                return readTable(fileName, table.get(), evaluator);
            }
        }
        throw new InvalidReportException("В книге не найдена таблица с колонками «ФИО» и «Оценка». "
                + "Убедитесь, что шапка таблицы содержит эти названия, а данные заполнены ниже шапки."
                + (skippedSheets.isEmpty() ? "" : " Листы с ошибками чтения: " + skippedSheets));
    }

    /**
     * Ищет таблицу с шапкой на листе.
     *
     * @param sheet лист книги
     * @return найденная таблица или пустое значение
     */
    private Optional<SheetTable> findTable(Sheet sheet, FormulaEvaluator evaluator) {
        int lastRow = Math.min(sheet.getLastRowNum(), HEADER_SEARCH_LIMIT);
        for (int rowIndex = sheet.getFirstRowNum(); rowIndex <= lastRow; rowIndex++) {
            String[] headers = readRowText(sheet, rowIndex, evaluator);
            if (!ColumnHeader.isCompleteHeader(headers)) {
                continue;
            }
            return Optional.of(buildTable(sheet, rowIndex, headers, evaluator));
        }
        return Optional.empty();
    }

    /**
     * Определяет колонки таблицы и сведения из шапки документа.
     *
     * @param sheet     лист книги
     * @param headerRow индекс строки шапки (с нуля)
     * @param headers   тексты ячеек шапки
     * @return описание найденной таблицы
     */
    private SheetTable buildTable(Sheet sheet, int headerRow, String[] headers, FormulaEvaluator evaluator) {
        int nameColumn = ColumnHeader.indexOf(headers, ColumnHeader.FULL_NAME).orElse(-1);
        List<Integer> gradeColumns = ColumnHeader.indicesOf(headers, ColumnHeader.GRADE);
        int gradeColumn = gradeColumns.isEmpty() ? -1 : gradeColumns.get(0);
        int extraGradeColumn = gradeColumns.size() > 1 ? gradeColumns.get(1) : -1;
        int admissionColumn = ColumnHeader.indexOf(headers, ColumnHeader.ADMISSION).orElse(-1);
        if (admissionColumn < 0) {
            admissionColumn = inferAdmissionColumn(sheet, headerRow, headers);
        }
        LOG.debug("Шапка в строке {}: ФИО — колонка {}, оценка — колонка {}, "
                        + "доп. оценка — {}, допуск — {}",
                headerRow + 1, nameColumn + 1, gradeColumn + 1, extraGradeColumn + 1,
                admissionColumn + 1);
        return new SheetTable(sheet, headerRow, nameColumn, gradeColumn, extraGradeColumn,
                admissionColumn, describeTitle(sheet, headerRow, evaluator));
    }

    /**
     * Определяет колонку «Допуск» по содержимому, если её заголовок не распознан.
     *
     * <p>Колонка считается колонкой допуска, если в строках данных она содержит
     * только слова «допущен»/«не допущен» и не содержит оценок.</p>
     *
     * @param sheet     лист книги
     * @param headerRow индекс строки шапки (с нуля)
     * @param headers   тексты ячеек шапки
     * @return индекс колонки допуска (с нуля) или -1
     */
    private int inferAdmissionColumn(Sheet sheet, int headerRow, String[] headers) {
        int lastRow = Math.min(sheet.getLastRowNum(), headerRow + 40);
        for (int column = 0; column < headers.length; column++) {
            if (ColumnHeader.detect(headers[column]) != ColumnHeader.UNKNOWN) {
                continue;
            }
            long admissionCells = 0;
            long gradeCells = 0;
            for (int rowIndex = headerRow + 1; rowIndex <= lastRow; rowIndex++) {
                Row row = sheet.getRow(rowIndex);
                String text = rowCellText(row, column).toUpperCase(Locale.ROOT);
                if (text.contains("ДОПУЩ")) {
                    admissionCells++;
                }
                if (Grade.parse(text).isPresent()) {
                    gradeCells++;
                }
            }
            if (admissionCells > 0 && gradeCells == 0) {
                return column;
            }
        }
        return -1;
    }

    /**
     * Разбирает строки таблицы.
     *
     * @param fileName  имя файла
     * @param table     найденная таблица
     * @param evaluator вычислитель формул
     * @return результат разбора
     * @throws InvalidReportException если в таблице нет ни одной корректной записи
     */
    private ParsedWorkbook readTable(String fileName, SheetTable table, FormulaEvaluator evaluator)
            throws InvalidReportException {
        List<ParsedStudent> students = new ArrayList<>();
        List<String> errors = new ArrayList<>();
        List<String> mergedNames = new ArrayList<>();
        int emptyStreak = 0;
        int lastRow = table.sheet().getLastRowNum();
        for (int rowIndex = table.headerRow() + 1; rowIndex <= lastRow; rowIndex++) {
            RowData data = readRowData(table, rowIndex, evaluator, mergedNames);
            if (data == null) {
                emptyStreak++;
                if (emptyStreak >= EMPTY_STREAK_LIMIT) {
                    break;
                }
                continue;
            }
            emptyStreak = 0;
            parseRow(data, students, errors);
        }
        if (students.isEmpty()) {
            throw new InvalidReportException("В таблице не найдено ни одной корректной записи: "
                    + String.join("; ", errors));
        }
        LOG.info("Разобрано записей: {}, пропущено строк: {}", students.size(), errors.size());
        errors.forEach(error -> LOG.warn(error));
        TableTitle title = table.title();
        return new ParsedWorkbook(title.subject(), title.groupName(), title.date(), students,
                errors, fileName, table.sheet().getSheetName(), table.headerRow() + 1,
                table.nameColumn() + 1, table.gradeColumn() + 1, table.extraGradeColumn() + 1);
    }

    /**
     * Собирает данные одной строки таблицы.
     *
     * @param table        найденная таблица
     * @param rowIndex     индекс строки (с нуля)
     * @param evaluator    вычислитель формул
     * @param mergedNames  ФИО, записанные в объединённой ячейке выше этой строки
     * @return данные строки или {@code null}, если строка полностью пустая
     */
    private RowData readRowData(SheetTable table, int rowIndex, FormulaEvaluator evaluator,
                                List<String> mergedNames) {
        Row row = table.sheet().getRow(rowIndex);
        String ownName = rowCellText(row, table.nameColumn());
        String rawGrade = rowCellText(row, table.gradeColumn());
        String rawExtra = table.extraGradeColumn() < 0 ? "" : rowCellText(row, table.extraGradeColumn());
        String rawAdmission = table.admissionColumn() < 0 ? "" : rowCellText(row, table.admissionColumn());
        String fullName = resolveName(table, rowIndex, row, ownName, rawGrade, mergedNames);
        RowData data = new RowData(rowIndex + 1, fullName, rawGrade, rawExtra, rawAdmission);
        return data.isEmpty() ? null : data;
    }

    /**
     * Определяет ФИО для строки таблицы с учётом объединённых ячеек.
     *
     * <p>Если ячейка с ФИО объединена по вертикали, её текст читается в первой
     * строке диапазона. ФИО распределяются между строками с оценками внутри
     * диапазона: первая строка получает первое ФИО, вторая — второе и т. д.</p>
     *
     * @param table       найденная таблица
     * @param rowIndex    индекс строки (с нуля)
     * @param row         строка листа
     * @param ownName     текст ячейки строки (может быть пустым для объединения)
     * @param rawGrade    текст оценки строки
     * @param mergedNames накопитель ФИО из объединённой ячейки
     * @return ФИО студента строки
     */
    private String resolveName(SheetTable table, int rowIndex, Row row, String ownName,
                               String rawGrade, List<String> mergedNames) {
        CellRangeAddress merged = mergedNameRegion(table.sheet(), rowIndex, table.nameColumn());
        if (merged == null) {
            return ownName;
        }
        Row firstRow = table.sheet().getRow(merged.getFirstRow());
        String mergedText = rowCellText(firstRow, table.nameColumn());
        List<String> parts = splitNames(mergedText);
        if (parts.size() <= 1) {
            return mergedText;
        }
        if (rowIndex == merged.getFirstRow()) {
            mergedNames.clear();
            mergedNames.addAll(parts);
        }
        if (rawGrade.isEmpty() || mergedNames.isEmpty()) {
            return mergedText;
        }
        int position = countGradesBefore(table, merged, rowIndex) - 1;
        return position >= 0 && position < mergedNames.size()
                ? mergedNames.get(position)
                : fallbackName(rowIndex, parts);
    }

    /**
     * Выбирает ФИО, если в объединённой ячейке записано больше имён, чем строк
     * с оценками.
     *
     * @param rowIndex индекс строки (с нуля)
     * @param parts    ФИО из объединённой ячейки
     * @return ФИО, соответствующее номеру строки, или последнее ФИО списка
     */
    private static String fallbackName(int rowIndex, List<String> parts) {
        return rowIndex < parts.size() ? parts.get(rowIndex) : parts.get(parts.size() - 1);
    }

    /**
     * Ищет объединённый диапазон в колонке ФИО, в который входит строка.
     *
     * @param sheet      лист
     * @param rowIndex   индекс строки (с нуля)
     * @param nameColumn индекс колонки с ФИО (с нуля)
     * @return объединённый диапазон по вертикали или {@code null}
     */
    private CellRangeAddress mergedNameRegion(Sheet sheet, int rowIndex, int nameColumn) {
        for (int index = 0; index < sheet.getNumMergedRegions(); index++) {
            CellRangeAddress region = sheet.getMergedRegion(index);
            if (region.isInRange(rowIndex, nameColumn) && region.getFirstRow() != region.getLastRow()) {
                return region;
            }
        }
        return null;
    }

    /**
     * Находит первую строку диапазона, в которой стоит оценка.
     *
     * @param table  таблица
     * @param region объединённый диапазон
     * @return индекс следующей строки (с нуля) или индекс последней строки диапазона
     */
    int firstRowWithGrade(SheetTable table, CellRangeAddress region) {
        for (int rowIndex = region.getFirstRow(); rowIndex <= region.getLastRow(); rowIndex++) {
            if (!rowCellText(table.sheet().getRow(rowIndex), table.gradeColumn()).isEmpty()) {
                return rowIndex;
            }
        }
        return region.getFirstRow();
    }

    /**
     * Считает строки с оценками до указанной строки включительно.
     *
     * @param table  таблица
     * @param region объединённый диапазон
     * @param until  индекс строки (с нуля)
     * @return количество строк с оценками
     */
    private int countGradesBefore(SheetTable table, CellRangeAddress region, int until) {
        int count = 0;
        for (int rowIndex = region.getFirstRow(); rowIndex <= until; rowIndex++) {
            if (!rowCellText(table.sheet().getRow(rowIndex), table.gradeColumn()).isEmpty()) {
                count++;
            }
        }
        return count;
    }

    /**
     * Разбирает одну строку таблицы и добавляет запись или замечание.
     *
     * @param data     данные строки
     * @param students накопитель корректных записей
     * @param errors   накопитель замечаний
     */
    private void parseRow(RowData data, List<ParsedStudent> students, List<String> errors) {
        if (data.fullName().isEmpty()) {
            errors.add("Строка " + data.rowNumber() + ": не указано ФИО"
                    + gradeSuffix(data.rawGrade(), data.rawExtra()));
            return;
        }
        Grade primary = resolveGrade(data);
        if (primary == null) {
            errors.add("Строка " + data.rowNumber() + ": у студента «" + data.fullName()
                    + "» нераспознанная оценка «" + gradeText(data) + "»");
            return;
        }
        Grade extra = data.rawExtra().isEmpty() ? null : Grade.parse(data.rawExtra()).orElse(null);
        students.add(new ParsedStudent(data.rowNumber(), data.fullName(), primary,
                data.rawGrade(), extra, data.rawExtra()));
    }

    /**
     * Распознаёт итоговую оценку строки с учётом отметки о допуске.
     *
     * @param data данные строки
     * @return оценка либо {@code null}, если текст оценки не распознан
     */
    private Grade resolveGrade(RowData data) {
        Optional<Grade> parsed = Grade.parse(data.rawGrade());
        if (parsed.isPresent() && parsed.get().isAdmitted() && refusalInAdmission(data.rawAdmission())) {
            return Grade.NOT_ADMITTED;
        }
        if (parsed.isPresent()) {
            return parsed.get();
        }
        if (refusalInAdmission(data.rawAdmission())) {
            return Grade.NOT_ADMITTED;
        }
        return admittedFromAdmission(data.rawAdmission()).orElse(null);
    }

    /**
     * Определяет оценку по отметке о допуске, если в колонке оценки стоит
     * пометка «не допущен», а колонка допуска сообщает о допуске.
     *
     * @param rawAdmission текст отметки о допуске
     * @return оценка из отметки «допущен (5)» либо пустое значение
     */
    private static Optional<Grade> admittedFromAdmission(String rawAdmission) {
        String value = rawAdmission.trim().toUpperCase(Locale.ROOT);
        if (!value.contains("ДОПУЩ") || value.contains("НЕ ДОПУЩ") || value.contains("НЕДОПУЩ")) {
            return Optional.empty();
        }
        String digits = value.replaceAll("\\D", "");
        return digits.isEmpty() ? Optional.empty() : Grade.parse(digits);
    }

    /**
     * Проверяет, содержит ли отметка о допуске отказ в допуске.
     *
     * @param rawAdmission текст отметки о допуске
     * @return {@code true}, если в отметке указано «не допущен»
     */
    private static boolean refusalInAdmission(String rawAdmission) {
        if (rawAdmission.isBlank()) {
            return false;
        }
        String value = rawAdmission.trim().toUpperCase(Locale.ROOT);
        return REFUSAL_WORDS.stream().anyMatch(value::equals);
    }

    /**
     * Формирует текст оценки для сообщения об ошибке.
     *
     * @param data данные строки
     * @return текст оценки либо «пусто», если оценка не указана
     */
    private static String gradeText(RowData data) {
        if (!data.rawGrade().isEmpty()) {
            return data.rawGrade();
        }
        if (!data.rawExtra().isEmpty()) {
            return data.rawExtra();
        }
        return "пусто";
    }

    /**
     * Формирует хвост сообщения с текстом оценки.
     *
     * @param rawGrade текст итоговой оценки
     * @param rawExtra текст дополнительной оценки
     * @return например, « (оценка «5»)»
     */
    private static String gradeSuffix(String rawGrade, String rawExtra) {
        String text = !rawGrade.isEmpty() ? rawGrade : rawExtra;
        return text.isEmpty() ? "" : " (оценка «" + text + "»)";
    }

    /**
     * Делит текст объединённой ячейки на отдельные ФИО.
     *
     * @param fullName текст ячейки с ФИО
     * @return список ФИО без пустых значений
     */
    private static List<String> splitNames(String fullName) {
        List<String> parts = Arrays.stream(normalizeNames(fullName).split(NAME_SEPARATORS))
                .map(String::strip)
                .filter(name -> !name.isEmpty())
                .toList();
        return parts.isEmpty() ? List.of(normalizeNames(fullName)) : parts;
    }

    /**
     * Приводит текст ячейки с ФИО к одной строке без лишних пробелов.
     *
     * @param fullName текст ячейки
     * @return нормализованный текст
     */
    private static String normalizeNames(String fullName) {
        return fullName == null ? "" : CellTextNormalizer.normalize(fullName);
    }

    /**
     * Возвращает текст ячейки строки с учётом формата, формул и дат.
     *
     * @param row    строка листа или {@code null}
     * @param column индекс колонки (с нуля)
     * @return нормализованный текст ячейки
     */
    private String rowCellText(Row row, int column) {
        if (row == null || column < 0) {
            return "";
        }
        Cell cell = row.getCell(column);
        if (cell == null) {
            return "";
        }
        return CellTextNormalizer.textOf(cell, null);
    }

    /**
     * Извлекает тексты ячеек строки для поиска шапки и сведений документа.
     *
     * @param sheet    лист книги
     * @param rowIndex индекс строки (с нуля)
     * @return массив нормализованных текстов
     */
    private String[] readRowText(Sheet sheet, int rowIndex, FormulaEvaluator evaluator) {
        Row row = sheet.getRow(rowIndex);
        if (row == null) {
            return new String[0];
        }
        int cells = Math.max(0, row.getLastCellNum());
        String[] texts = new String[cells];
        for (int index = 0; index < cells; index++) {
            Cell cell = row.getCell(index);
            if (cell != null && cell.getCellType() == CellType.FORMULA) {
                texts[index] = CellTextNormalizer.textOf(cell, null);
            } else {
                texts[index] = cell == null ? "" : CellTextNormalizer.textOf(cell, evaluator);
            }
        }
        return texts;
    }

    /**
     * Определяет дисциплину, группу и дату по строкам над шапкой.
     *
     * @param sheet     лист книги
     * @param headerRow индекс строки шапки (с нуля)
     * @return сведения из шапки документа
     */
    private TableTitle describeTitle(Sheet sheet, int headerRow, FormulaEvaluator evaluator) {
        String subject = "";
        String group = "";
        String dateText = "";
        for (int rowIndex = 0; rowIndex < headerRow; rowIndex++) {
            String[] texts = readRowText(sheet, rowIndex, evaluator);
            subject = subject.isEmpty() ? subjectFrom(texts) : subject;
            group = group.isEmpty() ? groupFrom(texts) : group;
            dateText = dateText.isEmpty() ? dateFrom(texts) : dateText;
        }
        if (subject.isEmpty() || group.isEmpty() || dateText.isEmpty()) {
            TitleCells headerTitle = titleBesideHeader(sheet, headerRow, evaluator);
            subject = subject.isEmpty() ? headerTitle.subject() : subject;
            group = group.isEmpty() ? headerTitle.groupName() : group;
            dateText = dateText.isEmpty() ? headerTitle.dateText() : dateText;
            LOG.debug("Сведения рядом с шапкой: дисциплина «{}», группа «{}», дата «{}»",
                    headerTitle.subject(), headerTitle.groupName(), headerTitle.dateText());
        }
        LOG.debug("Сведения из шапки: дисциплина «{}», группа «{}», дата «{}»", subject, group, dateText);
        return new TableTitle(subject, group, CalendarDate.of(parseDate(dateText)));
    }

    /**
     * Ищет сведения о группе, дисциплине и дате прямо в строке шапки таблицы.
     *
     * <p>Часто ведомость оформляют так, что служебные подписи стоят в той же
     * строке, что и колонки таблицы, правее них:
     * {@code № | ФИО | Оценка | | Группа | Дисциплина | Дата}, а значения —
     * строкой ниже. Такую пару «подпись — значение» тоже нужно распознать,
     * иначе отчёт останется без группы и дисциплины.</p>
     *
     * @param sheet     лист книги
     * @param headerRow индекс строки шапки таблицы (с нуля)
     * @param evaluator вычислитель формул
     * @return найденные сведения (отсутствующие значения — пустые строки)
     */
    private TitleCells titleBesideHeader(Sheet sheet, int headerRow, FormulaEvaluator evaluator) {
        TitleCells beside = searchLabels(sheet, headerRow, evaluator);
        String subject = beside.subject();
        String group = beside.groupName();
        String dateText = beside.dateText();
        if (dateText.isEmpty()) {
            dateText = dateFrom(readRowText(sheet, headerRow + 1, evaluator));
        }
        if (subject.isEmpty()) {
            subject = subjectFrom(readRowText(sheet, headerRow, evaluator));
        }
        return new TitleCells(subject, group, dateText);
    }

    /**
     * Ищет подписи «Группа» и «Дисциплина» в строках шапки и берёт значения
     * из ячеек справа.
     *
     * @param sheet     лист книги
     * @param headerRow индекс строки шапки (с нуля)
     * @param evaluator вычислитель формул
     * @return найденные сведения
     */
    private TitleCells searchLabels(Sheet sheet, int headerRow, FormulaEvaluator evaluator) {
        String group = "";
        String subject = "";
        String dateText = "";
        int firstRow = Math.max(0, headerRow - 3);
        for (int rowIndex = firstRow; rowIndex <= headerRow + 3; rowIndex++) {
            String[] cells = readRowText(sheet, rowIndex, evaluator);
            for (int column = 0; column < cells.length; column++) {
                String label = cells[column].toLowerCase(Locale.ROOT);
                if (label.isEmpty() || ColumnHeader.isHeaderLabel(label)) {
                    continue;
                }
                boolean isGroupLabel = GROUP_KEYS.stream().anyMatch(label::contains);
                boolean isSubjectLabel = SUBJECT_KEYS.stream().anyMatch(label::contains);
                boolean isDateLabel = label.contains("дата");
                if (isDateLabel && dateText.isEmpty()) {
                    String cellDate = dateFromCell(sheet, rowIndex, column);
                    if (!cellDate.isEmpty()) {
                        dateText = cellDate;
                        continue;
                    }
                }
                if (!isGroupLabel && !isSubjectLabel && !isDateLabel) {
                    continue;
                }
                String neighbour = nextValue(cells, column);
                if (isDateLabel && dateText.isEmpty()) {
                    String found = dateIn(neighbour);
                    dateText = found.isEmpty() ? dateText : found;
                    continue;
                }
                if (neighbour.isEmpty()) {
                    continue;
                }
                if (isGroupLabel && group.isEmpty()) {
                    group = neighbour;
                } else if (isSubjectLabel && subject.isEmpty() && isTitleValue(neighbour)) {
                    subject = neighbour;
                }
            }
        }
        if (group.isEmpty() || subject.isEmpty() || dateText.isEmpty()) {
            TitleCells vertical = searchBelowLabels(sheet, headerRow, evaluator);
            group = group.isEmpty() ? vertical.groupName() : group;
            subject = subject.isEmpty() ? vertical.subject() : subject;
            dateText = dateText.isEmpty() ? vertical.dateText() : dateText;
            LOG.debug("Вертикальный поиск: группа «{}», дисциплина «{}», дата «{}»",
                    vertical.groupName(), vertical.subject(), vertical.dateText());
        }
        return new TitleCells(subject, group, dateText);
    }

    /**
     * Ищет подписи, записанные в столбик, а значения — справа от них.
     *
     * <p>Встречается оформление, где служебные подписи идут вниз по одной
     * колонке, а справа от них стоят значения:
     * {@code Группа | ИБ-2514}, {@code Дисциплина | РЗСП}, {@code Дата | 12.12.2026}.</p>
     *
     * @param sheet     лист книги
     * @param headerRow индекс строки шапки (с нуля)
     * @param evaluator вычислитель формул
     * @return найденные сведения
     */
    private TitleCells searchBelowLabels(Sheet sheet, int headerRow, FormulaEvaluator evaluator) {
        String group = "";
        String subject = "";
        String dateText = "";
        int firstRow = Math.max(0, headerRow - 3);
        for (int rowIndex = firstRow; rowIndex <= headerRow + 3; rowIndex++) {
            Row row = sheet.getRow(rowIndex);
            if (row == null) {
                continue;
            }
            int lastCell = Math.max(0, row.getLastCellNum());
            for (int column = 0; column < lastCell; column++) {
                String label = rowCellText(row, column).toLowerCase(Locale.ROOT);
                if (label.isEmpty()) {
                    continue;
                }
                boolean isDateLabel = label.contains("дата");
                boolean isGroupLabel = GROUP_KEYS.stream().anyMatch(label::contains);
                boolean isSubjectLabel = SUBJECT_KEYS.stream().anyMatch(label::contains);
                if (isDateLabel && dateText.isEmpty()) {
                    String parsed = dateFromCell(sheet, rowIndex, column);
                    if (parsed.isEmpty()) {
                        parsed = dateIn(valueInNextCells(sheet, rowIndex, column, false));
                    }
                    if (!parsed.isEmpty()) {
                        dateText = parsed;
                        continue;
                    }
                }
                if (ColumnHeader.isHeaderLabel(label)) {
                    continue;
                }
                if (!isGroupLabel && !isSubjectLabel) {
                    continue;
                }
                String right = valueInNextCells(sheet, rowIndex, column, false);
                if (isGroupLabel && group.isEmpty() && !right.isEmpty()) {
                    group = right;
                } else if (isSubjectLabel && subject.isEmpty() && isTitleValue(right)) {
                    subject = right;
                }
            }
        }
        return new TitleCells(subject, group, dateText);
    }

    /**
     * Читает дату из числовой ячейки справа от подписи.
     *
     * <p>Дата в ведомости часто записана не текстом, а датой Excel: тогда в
     * ячейке хранится число, отформатированное как дата. Такой ячейке
     * сразу возвращается текст {@code dd.MM.yyyy}.</p>
     *
     * @param sheet    лист книги
     * @param rowIndex индекс строки подписи (с нуля)
     * @param column   индекс колонки подписи (с нуля)
     * @return текст даты в формате {@code dd.MM.yyyy} или пустая строка
     */
    private String dateFromCell(Sheet sheet, int rowIndex, int column) {
        Row row = sheet.getRow(rowIndex);
        if (row == null) {
            return "";
        }
        for (int right = column + 1; right <= column + 2; right++) {
            Cell cell = row.getCell(right);
            if (cell == null || cell.getCellType() != CellType.NUMERIC
                    || !DateUtil.isCellDateFormatted(cell)) {
                continue;
            }
            LocalDate date = cell.getLocalDateTimeCellValue().toLocalDate();
            return date.format(DateTimeFormatter.ofPattern("dd.MM.yyyy"));
        }
        return "";
    }

    /**
     * Возвращает первое непустое значение справа от ячейки подписи.
     *
     * @param cells  тексты ячеек строки
     * @param column индекс колонки подписи
     * @return значение или пустая строка
     */
    private static String nextValue(String[] cells, int column) {
        for (int right = column + 1; right < cells.length; right++) {
            String candidate = cells[right].strip();
            if (!candidate.isEmpty()) {
                return candidate;
            }
        }
        return "";
    }

    /**
     * Читает значение из ячейки справа от подписи.
     *
     * @param sheet     лист книги
     * @param rowIndex  индекс строки подписи (с нуля)
     * @param column    индекс колонки подписи (с нуля)
     * @param onlyDate  {@code true}, если значение должно быть датой
     * @return значение или пустая строка
     */
    private String valueInNextCells(Sheet sheet, int rowIndex, int column, boolean onlyDate) {
        Row row = sheet.getRow(rowIndex);
        if (row == null) {
            return "";
        }
        for (int right = column + 1; right <= column + 2; right++) {
            String text = rowCellText(row, right).strip();
            if (text.isEmpty()) {
                continue;
            }
            if (!onlyDate) {
                return text;
            }
            if (!dateIn(text).isEmpty()) {
                return dateIn(text);
            }
        }
        return "";
    }

    /**
     * Извлекает значение, идущее после ключевого слова в тексте одной ячейки.
     *
     * @param text текст ячейки
     * @param keys ключевые слова в любом регистре
     * @return значение после ключа или пустая строка
     */
    private static String valueAfterKey(String text, List<String> keys) {
        String lower = text.toLowerCase(Locale.ROOT);
        return keys.stream()
                .filter(lower::contains)
                .min(Comparator.comparingInt(lower::indexOf))
                .map(key -> cleanValue(text.substring(lower.indexOf(key) + key.length())))
                .filter(value -> !value.isEmpty())
                .orElse("");
    }

    /**
     * Убирает разделитель и лишние пробелы между ключевым словом и значением.
     *
     * @param value текст, следующий за ключевым словом
     * @return значение без ведущих «:», «-» и пробелов
     */
    private static String cleanValue(String value) {
        String cleaned = value.strip();
        while (!cleaned.isEmpty() && (cleaned.charAt(0) == ':' || cleaned.charAt(0) == '-'
                || cleaned.charAt(0) == '–' || cleaned.charAt(0) == '—')) {
            cleaned = cleaned.substring(1).strip();
        }
        return cleaned;
    }

    /**
     * Ищет название дисциплины в строке над шапкой.
     *
     * <p>Строка ведомости обычно состоит из пары ячеек «название — значение»
     * (например, A1 = «Дисциплина», B1 = «Информатика»). Если ключевое слово
     * и значение записаны в одной ячейке («Дисциплина: Информатика»), значение
     * берётся после ключа. Текст «Оценка по предмету: 5» дисциплиной не
     * считается: значение содержит цифру, то есть это оценка.</p>
     *
     * @param cells тексты ячеек строки
     * @return название дисциплины или пустая строка
     */
    private static String subjectFrom(String[] cells) {
        for (int column = 0; column < cells.length; column++) {
            String current = cells[column].toLowerCase(Locale.ROOT);
            if (current.isEmpty() || !SUBJECT_KEYS.stream().anyMatch(current::contains)) {
                continue;
            }
            if (ColumnHeader.isHeaderLabel(current)) {
                continue;
            }
            String next = column + 1 < cells.length ? cells[column + 1] : "";
            if (isTitleValue(next)) {
                return next;
            }
            String inline = valueAfterKey(cells[column], SUBJECT_KEYS);
            if (isTitleValue(inline)) {
                return inline;
            }
        }
        return "";
    }

    /**
     * Проверяет, похоже ли значение на название дисциплины.
     *
     * <p>Название не пустое, не состоит из цифр и не совпадает с подписью
     * колонки: в строке {@code Оценка | 5} значение «5» оценкой является, а
     * не дисциплиной.</p>
     *
     * @param value проверяемый текст
     * @return {@code true}, если текст можно считать названием дисциплины
     */
    private static boolean isTitleValue(String value) {
        if (value == null || value.isBlank()) {
            return false;
        }
        String text = value.strip();
        if (text.chars().allMatch(Character::isDigit)) {
            return false;
        }
        String lower = text.toLowerCase(Locale.ROOT);
        return !ColumnHeader.isHeaderLabel(lower);
    }

    /**
     * Ищет название учебной группы в строке над шапкой.
     *
     * @param cells тексты ячеек строки
     * @return название группы или пустая строка
     */
    private static String groupFrom(String[] cells) {
        return valueAfterKey(cells, GROUP_KEYS, "группа");
    }

    /**
     * Ищет дату в строке над шапкой.
     *
     * @param cells тексты ячеек строки
     * @return текст даты или пустая строка
     */
    private static String dateFrom(String[] cells) {
        return Arrays.stream(cells).map(ExcelReportReader::dateIn).filter(date -> !date.isEmpty())
                .findFirst().orElse("");
    }

    /**
     * Извлекает значение по паре «ключ — значение» или из одной ячейки.
     *
     * @param cells    тексты ячеек строки
     * @param keys     ключевые слова в любом регистре
     * @param fallback ключевое слово для поиска внутри одной ячейки
     * @return значение после ключа или пустая строка
     */
    private static String valueAfterKey(String[] cells, List<String> keys, String fallback) {
        for (int column = 0; column < cells.length - 1; column++) {
            String current = cells[column].toLowerCase(Locale.ROOT);
            boolean isLabel = keys.stream().anyMatch(current::contains);
            if (isLabel && !cells[column + 1].isEmpty()) {
                return cells[column + 1];
            }
        }
        return Arrays.stream(cells).map(cell -> valueAfterKey(cell, List.of(fallback)))
                .filter(value -> !value.isEmpty()).findFirst().orElse("");
    }

    /**
     * Ищет дату в тексте ячейки.
     *
     * @param text текст ячейки
     * @return текст даты или пустая строка
     */
    private static String dateIn(String text) {
        Matcher matcher = DATE_PATTERN.matcher(text);
        return matcher.find() ? matcher.group() : "";
    }

    /**
     * Преобразует текст даты в значение {@link java.time.LocalDate}.
     *
     * @param text текст даты
     * @return дата либо {@code null}, если текст не является датой
     */
    private static java.time.LocalDate parseDate(String text) {
        Matcher matcher = DATE_PATTERN.matcher(text == null ? "" : text);
        if (!matcher.find()) {
            return null;
        }
        try {
            int day = Integer.parseInt(matcher.group(1));
            int month = Integer.parseInt(matcher.group(2));
            int year = Integer.parseInt(matcher.group(3));
            int fullYear = year < 100 ? 2000 + year : year;
            return java.time.LocalDate.of(fullYear, month, day);
        } catch (NumberFormatException | java.time.DateTimeException impossibleDate) {
            LOG.warn("Не удалось распознать дату «{}»: {}", text, impossibleDate.getMessage());
            return null;
        }
    }

    /**
     * Данные одной строки таблицы.
     *
     * @param rowNumber    номер строки (с единицы)
     * @param fullName     ФИО студента
     * @param rawGrade     текст итоговой оценки
     * @param rawExtra     текст дополнительной оценки
     * @param rawAdmission текст отметки о допуске
     */
    private record RowData(int rowNumber, String fullName, String rawGrade,
                           String rawExtra, String rawAdmission) {

        /**
         * Признак полностью пустой строки.
         *
         * @return {@code true}, если в строке нет значимых данных
         */
        boolean isEmpty() {
            return fullName.isEmpty() && rawGrade.isEmpty() && rawExtra.isEmpty()
                    && rawAdmission.isEmpty();
        }
    }

    /**
     * Найденная на листе таблица.
     *
     * @param sheet            лист книги
     * @param headerRow        индекс строки шапки (с нуля)
     * @param nameColumn       индекс колонки с ФИО (с нуля)
     * @param gradeColumn      индекс колонки с итоговой оценкой (с нуля)
     * @param extraGradeColumn индекс колонки с дополнительной оценкой (с нуля) или -1
     * @param admissionColumn  индекс колонки с отметкой о допуске (с нуля) или -1
     * @param title            сведения из шапки документа
     */
    private record SheetTable(Sheet sheet, int headerRow, int nameColumn, int gradeColumn,
                              int extraGradeColumn, int admissionColumn, TableTitle title) {
    }

    /**
     * Сведения, найденные в строке шапки таблицы.
     *
     * @param subject   название дисциплины
     * @param groupName название группы
     * @param dateText  текст даты
     */
    private record TitleCells(String subject, String groupName, String dateText) {
    }

    /**
     * Сведения, извлечённые из шапки ведомости.
     *
     * @param subject   название дисциплины
     * @param groupName название группы
     * @param date      дата ведомости и сведения производственного календаря
     */
    private record TableTitle(String subject, String groupName, CalendarDate date) {
    }
}
