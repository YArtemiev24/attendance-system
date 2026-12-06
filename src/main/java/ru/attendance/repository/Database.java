package ru.attendance.repository;

import ru.attendance.model.AttendanceRecord;
import ru.attendance.model.Group;
import ru.attendance.model.Lesson;
import ru.attendance.model.Student;
import ru.attendance.model.Subject;

/**
 * Единая точка доступа ко всем репозиториям приложения.
 */
public class Database {

    private final Repository<Group> groups = new InMemoryRepository<>();
    private final Repository<Student> students = new InMemoryRepository<>();
    private final Repository<Subject> subjects = new InMemoryRepository<>();
    private final Repository<Lesson> lessons = new InMemoryRepository<>();
    private final Repository<AttendanceRecord> records = new InMemoryRepository<>();

    public Repository<Group> groups() {
        return groups;
    }

    public Repository<Student> students() {
        return students;
    }

    public Repository<Subject> subjects() {
        return subjects;
    }

    public Repository<Lesson> lessons() {
        return lessons;
    }

    public Repository<AttendanceRecord> records() {
        return records;
    }

    public boolean isEmpty() {
        return groups.count() == 0 && students.count() == 0 && subjects.count() == 0;
    }

    public void clear() {
        records.clear();
        lessons.clear();
        students.clear();
        subjects.clear();
        groups.clear();
    }
}
