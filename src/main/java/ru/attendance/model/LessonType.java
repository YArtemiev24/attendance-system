package ru.attendance.model;

/**
 * Вид учебного занятия.
 */
public enum LessonType {
    LECTURE("Лекция"),
    PRACTICE("Практика"),
    LAB("Лабораторная работа");

    private final String title;

    LessonType(String title) {
        this.title = title;
    }

    public String getTitle() {
        return title;
    }

    @Override
    public String toString() {
        return title;
    }
}
