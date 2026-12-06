package ru.attendance.util;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

/**
 * Преобразование дат в привычный формат «дд.мм.гггг» и обратно.
 */
public final class DateUtil {

    public static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("dd.MM.yyyy");

    private DateUtil() {
    }

    public static String format(LocalDate date) {
        return date == null ? "" : FORMAT.format(date);
    }

    /**
     * Разбирает дату в формате «дд.мм.гггг».
     *
     * @throws IllegalArgumentException если строка не является корректной датой
     */
    public static LocalDate parse(String text) {
        try {
            return LocalDate.parse(text.trim(), FORMAT);
        } catch (DateTimeParseException | NullPointerException e) {
            throw new IllegalArgumentException("Неверный формат даты: «" + text
                    + "». Ожидается дд.мм.гггг");
        }
    }
}
