package ru.spbgut.coursework.model;

import java.util.Objects;

/**
 * Одна запись отчётной ведомости: студент и его итоговая оценка.
 *
 * <p>Экземпляр всегда валиден: пустое ФИО создать нельзя.</p>
 *
 * @param fullName ФИО студента в том виде, в котором оно попало в ведомость
 * @param grade    итоговая оценка
 */
public record StudentRecord(String fullName, Grade grade) {

    /**
     * Создаёт запись ведомости с проверкой аргументов.
     *
     * @param fullName ФИО студента
     * @param grade    итоговая оценка
     * @throws NullPointerException     если оценка равна {@code null}
     * @throws IllegalArgumentException если ФИО пустое
     */
    public StudentRecord {
        Objects.requireNonNull(grade, "оценка не может быть null");
        if (fullName == null || fullName.isBlank()) {
            throw new IllegalArgumentException("ФИО студента не может быть пустым");
        }
        fullName = fullName.strip();
    }

    /**
     * Числовой балл студента.
     *
     * @return балл от 2 до 5 либо {@code 0}, если студент не допущен
     */
    public int score() {
        return grade.score();
    }

    /**
     * Категория успеваемости студента.
     *
     * @return группа, к которой относится оценка
     */
    public GradeCategory category() {
        return grade.category();
    }

    /**
     * Признак допуска студента к экзамену.
     *
     * @return {@code true}, если оценка числовая
     */
    public boolean admitted() {
        return grade.isAdmitted();
    }
}
