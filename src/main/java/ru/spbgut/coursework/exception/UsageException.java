package ru.spbgut.coursework.exception;

/**
 * Ошибка параметров командной строки.
 *
 * <p>Возникает при отсутствии значения у параметра, неизвестной опции или
 * противоречивом сочетании параметров.</p>
 */
public class UsageException extends ApplicationException {

    private static final long serialVersionUID = 1L;

    /**
     * Создаёт исключение с сообщением.
     *
     * @param message описание ошибки
     */
    public UsageException(String message) {
        super(message);
    }
}
