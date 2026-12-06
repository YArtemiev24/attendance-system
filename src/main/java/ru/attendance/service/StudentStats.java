package ru.attendance.service;

import ru.attendance.model.Student;

/**
 * Статистика посещаемости одного студента за период.
 *
 * <p>Процент посещаемости = (присутствовал + опоздал) / (отмеченные занятия − уважительные) × 100.
 * Пропуски по уважительной причине не снижают процент.
 * Если учитываемых занятий нет, процент считается равным 100.
 */
public class StudentStats {

    /** Одна пара = 2 академических часа. */
    public static final int HOURS_PER_PAIR = 2;

    private final Student student;
    private int totalLessons;
    private int present;
    private int late;
    private int absent;
    private int excused;

    public StudentStats(Student student) {
        this.student = student;
    }

    void addLesson() {
        totalLessons++;
    }

    void addPresent() {
        present++;
    }

    void addLate() {
        late++;
    }

    void addAbsent() {
        absent++;
    }

    void addExcused() {
        excused++;
    }

    public Student getStudent() {
        return student;
    }

    /** Всего занятий группы за период (в том числе неотмеченных). */
    public int getTotalLessons() {
        return totalLessons;
    }

    public int getPresent() {
        return present;
    }

    public int getLate() {
        return late;
    }

    public int getAbsent() {
        return absent;
    }

    public int getExcused() {
        return excused;
    }

    public int getMarked() {
        return present + late + absent + excused;
    }

    public int getNotMarked() {
        return totalLessons - getMarked();
    }

    public int getAttended() {
        return present + late;
    }

    /** Пропущено академических часов без уважительной причины. */
    public int getMissedHours() {
        return absent * HOURS_PER_PAIR;
    }

    public double getAttendancePercent() {
        int base = getMarked() - excused;
        if (base <= 0) return 100.0;
        return getAttended() * 100.0 / base;
    }
}
