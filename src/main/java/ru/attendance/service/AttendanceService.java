package ru.attendance.service;

import ru.attendance.model.AttendanceRecord;
import ru.attendance.model.AttendanceStatus;
import ru.attendance.model.Lesson;
import ru.attendance.model.LessonType;
import ru.attendance.model.Student;
import ru.attendance.repository.Database;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Работа с занятиями и отметками посещаемости.
 */
public class AttendanceService {

    public static final int MIN_PAIR = 1;
    public static final int MAX_PAIR = 8;

    private final Database db;
    private final UniversityService university;

    public AttendanceService(Database db, UniversityService university) {
        this.db = db;
        this.university = university;
    }

    // ================================================================== занятия

    public Lesson getLesson(long id) {
        return db.lessons().findById(id)
                .orElseThrow(() -> new ValidationException("Занятие не найдено (id=" + id + ")"));
    }

    public Lesson createLesson(long subjectId, long groupId, LocalDate date, int pairNumber,
                               LessonType type, String topic) {
        return saveLesson(new Lesson(), subjectId, groupId, date, pairNumber, type, topic);
    }

    /** Изменение занятия. Группу занятия менять нельзя — отметки привязаны к её студентам. */
    public Lesson updateLesson(long id, long subjectId, LocalDate date, int pairNumber,
                               LessonType type, String topic) {
        Lesson lesson = getLesson(id);
        return saveLesson(lesson, subjectId, lesson.getGroupId(), date, pairNumber, type, topic);
    }

    private Lesson saveLesson(Lesson lesson, long subjectId, long groupId, LocalDate date,
                              int pairNumber, LessonType type, String topic) {
        university.getSubject(subjectId);
        university.getGroup(groupId);
        if (date == null) throw new ValidationException("Не указана дата занятия");
        if (type == null) throw new ValidationException("Не указан вид занятия");
        if (pairNumber < MIN_PAIR || pairNumber > MAX_PAIR) {
            throw new ValidationException("Номер пары должен быть от " + MIN_PAIR + " до " + MAX_PAIR);
        }
        boolean busy = db.lessons().findAll().stream().anyMatch(l ->
                l.getId() != lesson.getId() && l.getGroupId() == groupId
                        && l.getDate().equals(date) && l.getPairNumber() == pairNumber);
        if (busy) {
            throw new ValidationException("У группы уже есть занятие " + date + " на " + pairNumber + "-й паре");
        }
        lesson.setSubjectId(subjectId);
        lesson.setGroupId(groupId);
        lesson.setDate(date);
        lesson.setPairNumber(pairNumber);
        lesson.setType(type);
        lesson.setTopic(topic == null ? "" : topic.trim());
        return db.lessons().save(lesson);
    }

    /** Удаляет занятие вместе со всеми отметками по нему. */
    public void deleteLesson(long id) {
        getLesson(id);
        db.records().deleteBy(r -> r.getLessonId() == id);
        db.lessons().delete(id);
    }

    /**
     * Список занятий группы с фильтрами.
     *
     * @param subjectId дисциплина или {@code null} — все дисциплины
     * @param from      начало периода включительно или {@code null}
     * @param to        конец периода включительно или {@code null}
     */
    public List<Lesson> getLessons(long groupId, Long subjectId, LocalDate from, LocalDate to) {
        return db.lessons().findBy(l -> l.getGroupId() == groupId
                        && (subjectId == null || l.getSubjectId() == subjectId)
                        && (from == null || !l.getDate().isBefore(from))
                        && (to == null || !l.getDate().isAfter(to)))
                .stream()
                .sorted(Comparator.comparing(Lesson::getDate).thenComparingInt(Lesson::getPairNumber))
                .collect(Collectors.toList());
    }

    // ================================================================== отметки

    public Optional<AttendanceRecord> findRecord(long lessonId, long studentId) {
        return db.records().findBy(r -> r.getLessonId() == lessonId && r.getStudentId() == studentId)
                .stream().findFirst();
    }

    /**
     * Ставит или изменяет отметку студента на занятии.
     * Если {@code status == null}, отметка удаляется.
     */
    public void mark(long lessonId, long studentId, AttendanceStatus status, String comment) {
        Lesson lesson = getLesson(lessonId);
        Student student = university.getStudent(studentId);
        if (student.getGroupId() != lesson.getGroupId()) {
            throw new ValidationException("Студент " + student.getShortName()
                    + " не состоит в группе, у которой проходит занятие");
        }
        Optional<AttendanceRecord> existing = findRecord(lessonId, studentId);
        if (status == null) {
            existing.ifPresent(r -> db.records().delete(r.getId()));
            return;
        }
        AttendanceRecord record = existing.orElseGet(() -> new AttendanceRecord(lessonId, studentId, null, ""));
        record.setStatus(status);
        record.setComment(comment == null ? "" : comment.trim());
        db.records().save(record);
    }

    /** Отмечает присутствующими всех студентов группы, у которых ещё нет отметки. */
    public int markAllPresent(long lessonId) {
        Lesson lesson = getLesson(lessonId);
        int count = 0;
        for (Student s : university.getStudentsOfGroup(lesson.getGroupId())) {
            if (findRecord(lessonId, s.getId()).isEmpty()) {
                mark(lessonId, s.getId(), AttendanceStatus.PRESENT, "");
                count++;
            }
        }
        return count;
    }

    /** Журнал занятия: все студенты группы с их отметками. */
    public List<JournalEntry> getJournal(long lessonId) {
        Lesson lesson = getLesson(lessonId);
        List<JournalEntry> result = new ArrayList<>();
        for (Student s : university.getStudentsOfGroup(lesson.getGroupId())) {
            Optional<AttendanceRecord> r = findRecord(lessonId, s.getId());
            result.add(new JournalEntry(s,
                    r.map(AttendanceRecord::getStatus).orElse(null),
                    r.map(AttendanceRecord::getComment).orElse("")));
        }
        return result;
    }

    /** Сколько студентов группы отмечено как присутствовавшие на занятии. */
    public int countAttended(long lessonId) {
        return db.records().findBy(r -> r.getLessonId() == lessonId && r.getStatus().isAttended())
                .size();
    }
}
