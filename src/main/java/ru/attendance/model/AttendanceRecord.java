package ru.attendance.model;

/**
 * Отметка о посещении: какой студент на каком занятии и с каким статусом.
 * Для пары (занятие, студент) существует не более одной отметки.
 */
public class AttendanceRecord extends Entity {

    private long lessonId;
    private long studentId;
    private AttendanceStatus status;
    private String comment;

    public AttendanceRecord() {
    }

    public AttendanceRecord(long lessonId, long studentId, AttendanceStatus status, String comment) {
        this.lessonId = lessonId;
        this.studentId = studentId;
        this.status = status;
        this.comment = comment;
    }

    public long getLessonId() {
        return lessonId;
    }

    public void setLessonId(long lessonId) {
        this.lessonId = lessonId;
    }

    public long getStudentId() {
        return studentId;
    }

    public void setStudentId(long studentId) {
        this.studentId = studentId;
    }

    public AttendanceStatus getStatus() {
        return status;
    }

    public void setStatus(AttendanceStatus status) {
        this.status = status;
    }

    public String getComment() {
        return comment;
    }

    public void setComment(String comment) {
        this.comment = comment;
    }
}
