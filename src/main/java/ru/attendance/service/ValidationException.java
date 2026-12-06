package ru.attendance.service;

/**
 * Ошибка проверки данных: сообщение предназначено для показа пользователю.
 */
public class ValidationException extends RuntimeException {

    public ValidationException(String message) {
        super(message);
    }
}
