package ru.attendance.model;

/**
 * Учебная группа (например, «ИВТ-21»).
 */
public class Group extends Entity {

    private String name;
    private int course;

    public Group() {
    }

    public Group(String name, int course) {
        this.name = name;
        this.course = course;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public int getCourse() {
        return course;
    }

    public void setCourse(int course) {
        this.course = course;
    }

    @Override
    public String toString() {
        return name;
    }
}
