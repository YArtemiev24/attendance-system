package ru.attendance.service;

import ru.attendance.model.Subject;

/**
 * Сводка посещаемости группы по одной дисциплине.
 */
public class SubjectStats {

    private final Subject subject;
    private final int lessons;
    private final int attended;
    private final int absent;
    private final double averagePercent;

    public SubjectStats(Subject subject, int lessons, int attended, int absent, double averagePercent) {
        this.subject = subject;
        this.lessons = lessons;
        this.attended = attended;
        this.absent = absent;
        this.averagePercent = averagePercent;
    }

    public Subject getSubject() {
        return subject;
    }

    public int getLessons() {
        return lessons;
    }

    /** Суммарное число посещений (присутствовал + опоздал) по всем студентам. */
    public int getAttended() {
        return attended;
    }

    /** Суммарное число пропусков без уважительной причины. */
    public int getAbsent() {
        return absent;
    }

    public double getAveragePercent() {
        return averagePercent;
    }
}
