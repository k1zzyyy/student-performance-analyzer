package ru.spbgut.coursework.exception;

/**
 * Ошибка разбора отчётной ведомости.
 *
 * <p>Возникает, если анализ невозможен в принципе: не найдена таблица с
 * колонками «ФИО» и «Оценка», не распознано ни одной записи и т. п.
 * Отдельные некорректные строки не прерывают обработку и попадают в список
 * замечаний отчёта.</p>
 */
public class InvalidReportException extends ApplicationException {

    private static final long serialVersionUID = 1L;

    /**
     * Создаёт исключение с сообщением.
     *
     * @param message описание ошибки
     */
    public InvalidReportException(String message) {
        super(message);
    }

    /**
     * Создаёт исключение с сообщением и исходной причиной.
     *
     * @param message описание ошибки
     * @param cause   исходная причина
     */
    public InvalidReportException(String message, Throwable cause) {
        super(message, cause);
    }
}
