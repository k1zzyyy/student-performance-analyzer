package ru.spbgut.coursework.excel;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Распознавание заголовков колонок отчётной ведомости.
 *
 * <p>Ведомости из разных деканатов отличаются оформлением: «ФИО», «Ф.И.О.»,
 * «Студент», «Оценка», «Оценка по предмету», «Балл», «Итоговый балл» и т. п.
 * Класс определяет назначение каждой колонки по тексту заголовка.</p>
 */
public enum ColumnHeader {

    /** Колонка с ФИО студента. */
    FULL_NAME(true),

    /** Колонка с итоговой оценкой. */
    GRADE(true),

    /** Колонка с отметкой о допуске к экзамену. */
    ADMISSION(false),

    /** Колонка с номером по списку. */
    ORDINAL(false),

    /** Колонка с номером зачётной книжки. */
    RECORD_BOOK(false),

    /** Колонка с датой ведомости. */
    DATE(false),

    /** Текст не является заголовком колонки. */
    UNKNOWN(false);

    private final boolean required;

    /**
     * Создаёт описание заголовка.
     *
     * @param required обязателен ли заголовок для обработки ведомости
     */
    ColumnHeader(boolean required) {
        this.required = required;
    }

    /**
     * Проверяет, обязательна ли колонка в таблице.
     *
     * @return {@code true} для колонок «ФИО» и «Оценка»
     */
    public boolean isRequired() {
        return required;
    }

    /**
     * Распознаёт назначение колонки по тексту заголовка.
     *
     * @param header текст ячейки шапки таблицы
     * @return распознанный заголовок или {@link #UNKNOWN}
     */
    public static ColumnHeader detect(String header) {
        String text = CellTextNormalizer.normalizeHeader(header);
        if (text.isEmpty()) {
            return UNKNOWN;
        }
        if (matchesFullName(text)) {
            return FULL_NAME;
        }
        if (matchesAdmission(text)) {
            return ADMISSION;
        }
        if (matchesGrade(text)) {
            return GRADE;
        }
        if (matchesDate(text)) {
            return DATE;
        }
        if (matchesOrdinal(text)) {
            return ORDINAL;
        }
        if (matchesRecordBook(text)) {
            return RECORD_BOOK;
        }
        return UNKNOWN;
    }

    /**
     * Ищет в строке шапки все распознанные заголовки.
     *
     * @param headers массив текстов ячеек шапки
     * @return распознанные заголовки; на нераспознанных позициях — {@link #UNKNOWN}
     */
    public static ColumnHeader[] detectAll(String[] headers) {
        ColumnHeader[] result = new ColumnHeader[headers.length];
        for (int index = 0; index < headers.length; index++) {
            result[index] = detect(headers[index]);
        }
        return result;
    }

    /**
     * Находит индекс первой колонки с нужным заголовком.
     *
     * @param headers массив текстов ячеек шапки
     * @param header  искомый заголовок
     * @return индекс колонки (с нуля) или пустое значение
     */
    public static Optional<Integer> indexOf(String[] headers, ColumnHeader header) {
        return indicesOf(headers, header).stream().findFirst();
    }

    /**
     * Находит индексы всех колонок с указанным заголовком.
     *
     * @param headers массив текстов ячеек шапки
     * @param header  искомый заголовок
     * @return индексы колонок в порядке следования
     */
    public static List<Integer> indicesOf(String[] headers, ColumnHeader header) {
        ColumnHeader[] detected = detectAll(headers);
        List<Integer> indices = new ArrayList<>();
        for (int index = 0; index < detected.length; index++) {
            if (detected[index] == header) {
                indices.add(index);
            }
        }
        return indices;
    }

    /**
     * Проверяет, является ли строка шапкой с обоими обязательными колонками.
     *
     * @param headers массив текстов ячеек строки
     * @return {@code true}, если найдены колонки «ФИО» и «Оценка»
     */
    public static boolean isCompleteHeader(String[] headers) {
        return indexOf(headers, FULL_NAME).isPresent() && indexOf(headers, GRADE).isPresent();
    }

    /**
     * Проверяет, является ли текст подписью колонки таблицы.
     *
     * <p>Помогает отличить подпись от значения: в строке
     * {@code Оценка | 5} текст «Оценка» — подпись, а «5» — значение.</p>
     *
     * @param text нормализованный текст в нижнем регистре
     * @return {@code true}, если текст распознан как заголовок любой колонки
     */
    public static boolean isHeaderLabel(String text) {
        return detect(text) != UNKNOWN;
    }

    /**
     * Проверяет, является ли текст заголовком ФИО.
     *
     * @param text нормализованный текст в нижнем регистре
     * @return {@code true}, если колонка содержит ФИО
     */
    private static boolean matchesFullName(String text) {
        return text.contains("фио")
                || text.contains("фамилия")
                || text.contains("ф и о")
                || text.equals("студент")
                || text.startsWith("студент ");
    }

    /**
     * Проверяет, является ли текст заголовком отметки о допуске.
     *
     * @param text нормализованный текст в нижнем регистре
     * @return {@code true}, если колонка содержит отметку о допуске
     */
    private static boolean matchesAdmission(String text) {
        return text.contains("допуск");
    }

    /**
     * Проверяет, является ли текст заголовком оценки.
     *
     * <p>«Экзаменационная оценка» не считается итоговой: итоговая оценка
     * выбирается первой, чтобы рейтинг группы считался по ней. Если итоговой
     * колонки нет, второй столбец оценок используется как дополнительный.</p>
     *
     * @param text нормализованный текст в нижнем регистре
     * @return {@code true}, если колонка содержит оценку или балл
     */
    private static boolean matchesGrade(String text) {
        return text.contains("оценк") || text.contains("балл") || text.contains("итог");
    }

    /**
     * Проверяет, является ли текст заголовком даты.
     *
     * @param text нормализованный текст в нижнем регистре
     * @return {@code true}, если колонка содержит дату
     */
    private static boolean matchesDate(String text) {
        return text.equals("дата") || text.startsWith("дата ") || text.endsWith(" дата");
    }

    /**
     * Проверяет, является ли текст заголовком номера по списку.
     *
     * @param text нормализованный текст в нижнем регистре
     * @return {@code true} для колонки с номером
     */
    private static boolean matchesOrdinal(String text) {
        return text.equals("№")
                || text.startsWith("№")
                || text.equals("номер")
                || text.equals("n")
                || text.startsWith("п/п")
                || text.startsWith("пп");
    }

    /**
     * Проверяет, является ли текст заголовком номера зачётной книжки.
     *
     * @param text нормализованный текст в нижнем регистре
     * @return {@code true} для колонки с номером зачётки
     */
    private static boolean matchesRecordBook(String text) {
        return text.contains("зачетк") || text.contains("зачетн");
    }
}
