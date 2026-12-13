package ru.spbgut.coursework.exception;

/**
 * Ошибка чтения или записи книги Excel.
 *
 * <p>Возникает, если файл не найден, повреждён, защищён паролем, имеет
 * неподдерживаемый формат или недоступен для записи.</p>
 */
public class WorkbookException extends ApplicationException {

    private static final long serialVersionUID = 1L;

    /**
     * Создаёт исключение с сообщением.
     *
     * @param message описание ошибки
     */
    public WorkbookException(String message) {
        super(message);
    }

    /**
     * Создаёт исключение с сообщением и исходной причиной.
     *
     * @param message описание ошибки
     * @param cause   исходная причина
     */
    public WorkbookException(String message, Throwable cause) {
        super(message, cause);
    }
}
