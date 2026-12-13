package ru.spbgut.coursework.model;

import java.util.Objects;

/**
 * Одна строка исходной ведомости до анализа.
 *
 * <p>В отличие от {@link StudentRecord}, хранит исходный текст оценок: он
 * используется в отчёте, в графическом интерфейсе и в журнале ошибок. Строка
 * всегда содержит распознанную основную (итоговую) оценку.</p>
 *
 * @param rowNumber номер строки в листе Excel (с единицы)
 * @param fullName  ФИО студента
 * @param grade     распознанная итоговая оценка
 * @param rawGrade  исходный текст итоговой оценки
 * @param extraGrade дополнительная оценка (например, оценка за экзамен), если
 *                   в ведомости есть второй столбец оценок; иначе {@code null}
 * @param extraRawGrade исходный текст дополнительной оценки; иначе пустая строка
 */
public record ParsedStudent(int rowNumber,
                            String fullName,
                            Grade grade,
                            String rawGrade,
                            Grade extraGrade,
                            String extraRawGrade) {

    /**
     * Создаёт запись с проверкой аргументов.
     *
     * @param rowNumber     номер строки в листе
     * @param fullName      ФИО студента
     * @param grade         распознанная итоговая оценка
     * @param rawGrade      исходный текст итоговой оценки
     * @param extraGrade    дополнительная оценка или {@code null}
     * @param extraRawGrade исходный текст дополнительной оценки
     */
    public ParsedStudent {
        Objects.requireNonNull(grade, "оценка не может быть null");
        if (fullName == null || fullName.isBlank()) {
            throw new IllegalArgumentException("ФИО студента не может быть пустым");
        }
        fullName = fullName.strip();
        rawGrade = rawGrade == null ? "" : rawGrade.strip();
        extraRawGrade = extraRawGrade == null ? "" : extraRawGrade.strip();
    }

    /**
     * Создаёт запись без дополнительной оценки.
     *
     * @param rowNumber номер строки в листе
     * @param fullName  ФИО студента
     * @param grade     распознанная итоговая оценка
     * @param rawGrade  исходный текст итоговой оценки
     */
    public ParsedStudent(int rowNumber, String fullName, Grade grade, String rawGrade) {
        this(rowNumber, fullName, grade, rawGrade, null, "");
    }

    /**
     * Признак наличия дополнительной оценки.
     *
     * @return {@code true}, если в строке распознана дополнительная оценка
     */
    public boolean hasExtraGrade() {
        return extraGrade != null;
    }

    /**
     * Преобразует строку ведомости в запись для анализа.
     *
     * @return запись с ФИО и итоговой оценкой
     */
    public StudentRecord toStudentRecord() {
        return new StudentRecord(fullName, grade);
    }
}
