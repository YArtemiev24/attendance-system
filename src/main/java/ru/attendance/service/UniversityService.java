package ru.attendance.service;

import ru.attendance.model.Group;
import ru.attendance.model.Student;
import ru.attendance.model.Subject;
import ru.attendance.repository.Database;

import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Управление справочниками: группы, студенты, дисциплины.
 * Выполняет проверку корректности и целостности данных.
 */
public class UniversityService {

    public static final int MIN_COURSE = 1;
    public static final int MAX_COURSE = 6;

    private final Database db;

    public UniversityService(Database db) {
        this.db = db;
    }

    // ================================================================== группы

    public List<Group> getAllGroups() {
        return db.groups().findAll().stream()
                .sorted(Comparator.comparing(Group::getName, String.CASE_INSENSITIVE_ORDER))
                .collect(Collectors.toList());
    }

    public Group getGroup(long id) {
        return db.groups().findById(id)
                .orElseThrow(() -> new ValidationException("Группа не найдена (id=" + id + ")"));
    }

    public Group addGroup(String name, int course) {
        return saveGroup(new Group(), name, course);
    }

    public Group updateGroup(long id, String name, int course) {
        return saveGroup(getGroup(id), name, course);
    }

    private Group saveGroup(Group group, String name, int course) {
        String n = requireText(name, "Название группы");
        if (course < MIN_COURSE || course > MAX_COURSE) {
            throw new ValidationException("Курс должен быть от " + MIN_COURSE + " до " + MAX_COURSE);
        }
        boolean duplicate = db.groups().findAll().stream()
                .anyMatch(g -> g.getId() != group.getId() && g.getName().equalsIgnoreCase(n));
        if (duplicate) {
            throw new ValidationException("Группа «" + n + "» уже существует");
        }
        group.setName(n);
        group.setCourse(course);
        return db.groups().save(group);
    }

    /** Группу можно удалить, только если в ней нет студентов и занятий. */
    public void deleteGroup(long id) {
        getGroup(id);
        if (!db.students().findBy(s -> s.getGroupId() == id).isEmpty()) {
            throw new ValidationException("Нельзя удалить группу, в которой есть студенты");
        }
        if (!db.lessons().findBy(l -> l.getGroupId() == id).isEmpty()) {
            throw new ValidationException("Нельзя удалить группу, у которой есть занятия");
        }
        db.groups().delete(id);
    }

    // ================================================================== студенты

    public List<Student> getAllStudents() {
        return sortStudents(db.students().findAll());
    }

    public List<Student> getStudentsOfGroup(long groupId) {
        return sortStudents(db.students().findBy(s -> s.getGroupId() == groupId));
    }

    public Student getStudent(long id) {
        return db.students().findById(id)
                .orElseThrow(() -> new ValidationException("Студент не найден (id=" + id + ")"));
    }

    public Student addStudent(String lastName, String firstName, String middleName,
                              long groupId, String recordBook) {
        return saveStudent(new Student(), lastName, firstName, middleName, groupId, recordBook);
    }

    public Student updateStudent(long id, String lastName, String firstName, String middleName,
                                 long groupId, String recordBook) {
        return saveStudent(getStudent(id), lastName, firstName, middleName, groupId, recordBook);
    }

    private Student saveStudent(Student s, String lastName, String firstName, String middleName,
                                long groupId, String recordBook) {
        String ln = requireName(lastName, "Фамилия");
        String fn = requireName(firstName, "Имя");
        String mn = middleName == null ? "" : middleName.trim();
        if (!mn.isEmpty()) requireName(mn, "Отчество");
        String rb = requireText(recordBook, "Номер зачётной книжки");
        getGroup(groupId);

        boolean duplicate = db.students().findAll().stream()
                .anyMatch(o -> o.getId() != s.getId() && o.getRecordBookNumber().equalsIgnoreCase(rb));
        if (duplicate) {
            throw new ValidationException("Студент с зачётной книжкой «" + rb + "» уже есть");
        }
        // Перевод в другую группу запрещён, если у студента есть отметки в старой группе:
        // иначе статистика станет противоречивой.
        if (!s.isNew() && s.getGroupId() != groupId && hasRecords(s.getId())) {
            throw new ValidationException("Нельзя перевести студента в другую группу: "
                    + "по нему уже есть отметки посещаемости");
        }
        s.setLastName(ln);
        s.setFirstName(fn);
        s.setMiddleName(mn);
        s.setGroupId(groupId);
        s.setRecordBookNumber(rb);
        return db.students().save(s);
    }

    /** Удаляет студента вместе со всеми его отметками. */
    public void deleteStudent(long id) {
        getStudent(id);
        db.records().deleteBy(r -> r.getStudentId() == id);
        db.students().delete(id);
    }

    private boolean hasRecords(long studentId) {
        return !db.records().findBy(r -> r.getStudentId() == studentId).isEmpty();
    }

    private static List<Student> sortStudents(List<Student> list) {
        return list.stream()
                .sorted(Comparator.comparing(Student::getFullName, String.CASE_INSENSITIVE_ORDER))
                .collect(Collectors.toList());
    }

    // ================================================================== дисциплины

    public List<Subject> getAllSubjects() {
        return db.subjects().findAll().stream()
                .sorted(Comparator.comparing(Subject::getName, String.CASE_INSENSITIVE_ORDER))
                .collect(Collectors.toList());
    }

    public Subject getSubject(long id) {
        return db.subjects().findById(id)
                .orElseThrow(() -> new ValidationException("Дисциплина не найдена (id=" + id + ")"));
    }

    public Subject addSubject(String name, String teacher) {
        return saveSubject(new Subject(), name, teacher);
    }

    public Subject updateSubject(long id, String name, String teacher) {
        return saveSubject(getSubject(id), name, teacher);
    }

    private Subject saveSubject(Subject subject, String name, String teacher) {
        String n = requireText(name, "Название дисциплины");
        boolean duplicate = db.subjects().findAll().stream()
                .anyMatch(s -> s.getId() != subject.getId() && s.getName().equalsIgnoreCase(n));
        if (duplicate) {
            throw new ValidationException("Дисциплина «" + n + "» уже существует");
        }
        subject.setName(n);
        subject.setTeacher(teacher == null ? "" : teacher.trim());
        return db.subjects().save(subject);
    }

    public void deleteSubject(long id) {
        getSubject(id);
        if (!db.lessons().findBy(l -> l.getSubjectId() == id).isEmpty()) {
            throw new ValidationException("Нельзя удалить дисциплину, по которой есть занятия");
        }
        db.subjects().delete(id);
    }

    // ================================================================== проверки

    static String requireText(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new ValidationException("Поле «" + field + "» не может быть пустым");
        }
        return value.trim();
    }

    /** Имя может содержать только буквы, дефис, пробел и апостроф. */
    static String requireName(String value, String field) {
        String v = requireText(value, field);
        if (!v.matches("[\\p{L}][\\p{L}\\-' ]*")) {
            throw new ValidationException("Поле «" + field + "» может содержать только буквы и дефис");
        }
        return v;
    }
}
