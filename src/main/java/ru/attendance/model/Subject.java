package ru.attendance.model;

/**
 * Учебная дисциплина и преподаватель, который её ведёт.
 */
public class Subject extends Entity {

    private String name;
    private String teacher;

    public Subject() {
    }

    public Subject(String name, String teacher) {
        this.name = name;
        this.teacher = teacher;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getTeacher() {
        return teacher;
    }

    public void setTeacher(String teacher) {
        this.teacher = teacher;
    }

    @Override
    public String toString() {
        return name;
    }
}
