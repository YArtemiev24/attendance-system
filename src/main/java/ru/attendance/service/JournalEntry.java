package ru.attendance.service;

import ru.attendance.model.AttendanceStatus;
import ru.attendance.model.Student;

/**
 * Строка журнала занятия: студент и его отметка (может отсутствовать).
 */
public class JournalEntry {

    private final Student student;
    private final AttendanceStatus status;
    private final String comment;

    public JournalEntry(Student student, AttendanceStatus status, String comment) {
        this.student = student;
        this.status = status;
        this.comment = comment;
    }

    public Student getStudent() {
        return student;
    }

    /** Статус или {@code null}, если отметка ещё не поставлена. */
    public AttendanceStatus getStatus() {
        return status;
    }

    public String getComment() {
        return comment;
    }

    public boolean isMarked() {
        return status != null;
    }
}
