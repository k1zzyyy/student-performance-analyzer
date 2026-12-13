package ru.spbgut.coursework.model;

import java.util.Comparator;
import java.util.Locale;

/**
 * Порядок вывода студентов в отчёте.
 *
 * <p>По умолчанию студенты выводятся так же, как записаны в ведомости.
 * Пользователь может выбрать сортировку по убыванию оценки (рейтинг группы)
 * или по алфавиту.</p>
 */
public enum OrderingMode {

    /** Порядок записей в исходной ведомости. */
    SOURCE("Порядок ведомости") {

        /**
         * Компаратор сохраняет порядок записей: все записи равны друг другу.
         */
        @Override
        public Comparator<StudentRecord> comparator() {
            return (first, second) -> 0;
        }
    },

    /** Сортировка по убыванию оценки, при равных оценках — по алфавиту. */
    SCORE_DESC("По убыванию оценки") {

        /**
         * Компаратор сравнивает записи по убыванию оценки, при равных оценках — по алфавиту.
         */
        @Override
        public Comparator<StudentRecord> comparator() {
            return Comparator.comparingInt(StudentRecord::score).reversed()
                    .thenComparing(record -> record.fullName().toLowerCase(Locale.ROOT));
        }
    },

    /** Сортировка по алфавиту. */
    NAME_ASC("По алфавиту") {

        /**
         * Компаратор сравнивает записи по ФИО в алфавитном порядке без учёта регистра.
         */
        @Override
        public Comparator<StudentRecord> comparator() {
            return Comparator.comparing(record -> record.fullName().toLowerCase(Locale.ROOT));
        }
    };

    private final String title;

    /**
     * Создаёт режим сортировки с заголовком.
     *
     * @param title заголовок режима для интерфейса
     */
    OrderingMode(String title) {
        this.title = title;
    }

    /**
     * Компаратор для режима сортировки.
     *
     * @return правило сравнения записей ведомости
     */
    public abstract Comparator<StudentRecord> comparator();

    /**
     * Заголовок режима сортировки.
     *
     * @return название для графического интерфейса и отчёта
     */
    public String title() {
        return title;
    }
}
