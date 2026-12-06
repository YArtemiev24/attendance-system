package ru.attendance.model;

/**
 * Студент, состоящий в одной учебной группе.
 */
public class Student extends Entity {

    private String lastName;
    private String firstName;
    private String middleName;
    private long groupId;
    /** Номер зачётной книжки — уникален в пределах системы. */
    private String recordBookNumber;

    public Student() {
    }

    public Student(String lastName, String firstName, String middleName,
                   long groupId, String recordBookNumber) {
        this.lastName = lastName;
        this.firstName = firstName;
        this.middleName = middleName;
        this.groupId = groupId;
        this.recordBookNumber = recordBookNumber;
    }

    /** Полное ФИО: «Иванов Иван Иванович». */
    public String getFullName() {
        StringBuilder sb = new StringBuilder(lastName).append(' ').append(firstName);
        if (middleName != null && !middleName.isBlank()) {
            sb.append(' ').append(middleName);
        }
        return sb.toString();
    }

    /** Краткое ФИО: «Иванов И. И.». */
    public String getShortName() {
        StringBuilder sb = new StringBuilder(lastName).append(' ')
                .append(firstName.charAt(0)).append('.');
        if (middleName != null && !middleName.isBlank()) {
            sb.append(' ').append(middleName.charAt(0)).append('.');
        }
        return sb.toString();
    }

    public String getLastName() {
        return lastName;
    }

    public void setLastName(String lastName) {
        this.lastName = lastName;
    }

    public String getFirstName() {
        return firstName;
    }

    public void setFirstName(String firstName) {
        this.firstName = firstName;
    }

    public String getMiddleName() {
        return middleName;
    }

    public void setMiddleName(String middleName) {
        this.middleName = middleName;
    }

    public long getGroupId() {
        return groupId;
    }

    public void setGroupId(long groupId) {
        this.groupId = groupId;
    }

    public String getRecordBookNumber() {
        return recordBookNumber;
    }

    public void setRecordBookNumber(String recordBookNumber) {
        this.recordBookNumber = recordBookNumber;
    }

    @Override
    public String toString() {
        return getFullName();
    }
}
