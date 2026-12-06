package ru.attendance.model;

/**
 * Статус присутствия студента на занятии.
 */
public enum AttendanceStatus {
    /** Присутствовал на занятии. */
    PRESENT("Присутствовал", "+"),
    /** Отсутствовал без уважительной причины. */
    ABSENT("Отсутствовал", "н"),
    /** Опоздал (считается присутствием). */
    LATE("Опоздал", "оп"),
    /** Отсутствовал по уважительной причине (болезнь, справка и т. п.). */
    EXCUSED("Уважительная причина", "у");

    private final String title;
    private final String mark;

    AttendanceStatus(String title, String mark) {
        this.title = title;
        this.mark = mark;
    }

    public String getTitle() {
        return title;
    }

    /** Краткая отметка для журнала. */
    public String getMark() {
        return mark;
    }

    /** Был ли студент фактически на занятии. */
    public boolean isAttended() {
        return this == PRESENT || this == LATE;
    }

    @Override
    public String toString() {
        return title;
    }
}
