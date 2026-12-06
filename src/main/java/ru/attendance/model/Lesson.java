package ru.attendance.model;

import java.time.LocalDate;

/**
 * Конкретное занятие: дисциплина, группа, дата и номер пары.
 */
public class Lesson extends Entity {

    private long subjectId;
    private long groupId;
    private LocalDate date;
    /** Номер пары в расписании (1–8). */
    private int pairNumber;
    private LessonType type;
    private String topic;

    public Lesson() {
    }

    public Lesson(long subjectId, long groupId, LocalDate date, int pairNumber,
                  LessonType type, String topic) {
        this.subjectId = subjectId;
        this.groupId = groupId;
        this.date = date;
        this.pairNumber = pairNumber;
        this.type = type;
        this.topic = topic;
    }

    public long getSubjectId() {
        return subjectId;
    }

    public void setSubjectId(long subjectId) {
        this.subjectId = subjectId;
    }

    public long getGroupId() {
        return groupId;
    }

    public void setGroupId(long groupId) {
        this.groupId = groupId;
    }

    public LocalDate getDate() {
        return date;
    }

    public void setDate(LocalDate date) {
        this.date = date;
    }

    public int getPairNumber() {
        return pairNumber;
    }

    public void setPairNumber(int pairNumber) {
        this.pairNumber = pairNumber;
    }

    public LessonType getType() {
        return type;
    }

    public void setType(LessonType type) {
        this.type = type;
    }

    public String getTopic() {
        return topic;
    }

    public void setTopic(String topic) {
        this.topic = topic;
    }
}
