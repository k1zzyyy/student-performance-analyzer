package ru.spbgut.coursework.exception;

/**
 * Базовое проверяемое исключение приложения.
 *
 * <p>Все прикладные ошибки наследуются от этого класса, поэтому их можно
 * перехватывать одним блоком {@code catch} и выводить понятное пользователю
 * сообщение вместо аварийного завершения программы.</p>
 */
public class ApplicationException extends Exception {

    private static final long serialVersionUID = 1L;

    /**
     * Создаёт исключение с сообщением.
     *
     * @param message описание ошибки на русском языке
     */
    public ApplicationException(String message) {
        super(message);
    }

    /**
     * Создаёт исключение с сообщением и исходной причиной.
     *
     * @param message описание ошибки
     * @param cause   исходная причина
     */
    public ApplicationException(String message, Throwable cause) {
        super(message, cause);
    }
}
