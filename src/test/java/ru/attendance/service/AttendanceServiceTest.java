package ru.attendance.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ru.attendance.model.AttendanceStatus;
import ru.attendance.model.Group;
import ru.attendance.model.Lesson;
import ru.attendance.model.LessonType;
import ru.attendance.model.Student;
import ru.attendance.model.Subject;
import ru.attendance.repository.Database;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AttendanceServiceTest {

    private static final LocalDate DAY = LocalDate.of(2026, 10, 5);

    private Database db;
    private UniversityService uni;
    private AttendanceService att;
    private Group group;
    private Subject subject;
    private Student ivanov;
    private Student petrova;

    @BeforeEach
    void setUp() {
        db = new Database();
        uni = new UniversityService(db);
        att = new AttendanceService(db, uni);
        group = uni.addGroup("ИВТ-21", 2);
        subject = uni.addSubject("Java", "Григорьев А. В.");
        ivanov = uni.addStudent("Иванов", "Иван", "Иванович", group.getId(), "001");
        petrova = uni.addStudent("Петрова", "Мария", "", group.getId(), "002");
    }

    private Lesson lesson(int pair) {
        return att.createLesson(subject.getId(), group.getId(), DAY, pair, LessonType.LECTURE, "Тема");
    }

    @Test
    void createLessonRejectsBusyPair() {
        lesson(1);
        assertThrows(ValidationException.class, () -> lesson(1));
    }

    @Test
    void createLessonRejectsWrongPairNumber() {
        assertThrows(ValidationException.class, () -> lesson(0));
        assertThrows(ValidationException.class, () -> lesson(9));
    }

    @Test
    void markCreatesAndUpdatesSingleRecord() {
        Lesson l = lesson(1);
        att.mark(l.getId(), ivanov.getId(), AttendanceStatus.ABSENT, "");
        att.mark(l.getId(), ivanov.getId(), AttendanceStatus.LATE, "10 минут");

        assertEquals(1, db.records().count());
        assertEquals(AttendanceStatus.LATE, att.findRecord(l.getId(), ivanov.getId()).get().getStatus());
    }

    @Test
    void markWithNullRemovesRecord() {
        Lesson l = lesson(1);
        att.mark(l.getId(), ivanov.getId(), AttendanceStatus.PRESENT, "");
        att.mark(l.getId(), ivanov.getId(), null, "");
        assertTrue(att.findRecord(l.getId(), ivanov.getId()).isEmpty());
    }

    @Test
    void cannotMarkStudentFromAnotherGroup() {
        Group other = uni.addGroup("ПИ-22", 1);
        Student stranger = uni.addStudent("Сидоров", "Пётр", "", other.getId(), "003");
        Lesson l = lesson(1);
        assertThrows(ValidationException.class,
                () -> att.mark(l.getId(), stranger.getId(), AttendanceStatus.PRESENT, ""));
    }

    @Test
    void markAllPresentKeepsExistingMarks() {
        Lesson l = lesson(1);
        att.mark(l.getId(), ivanov.getId(), AttendanceStatus.ABSENT, "");

        int marked = att.markAllPresent(l.getId());

        assertEquals(1, marked);
        assertEquals(AttendanceStatus.ABSENT, att.findRecord(l.getId(), ivanov.getId()).get().getStatus());
        assertEquals(AttendanceStatus.PRESENT, att.findRecord(l.getId(), petrova.getId()).get().getStatus());
    }

    @Test
    void journalContainsAllStudentsSortedByName() {
        Lesson l = lesson(1);
        att.mark(l.getId(), petrova.getId(), AttendanceStatus.PRESENT, "");

        List<JournalEntry> journal = att.getJournal(l.getId());

        assertEquals(2, journal.size());
        assertEquals("Иванов", journal.get(0).getStudent().getLastName());
        assertNull(journal.get(0).getStatus());
        assertEquals(AttendanceStatus.PRESENT, journal.get(1).getStatus());
    }

    @Test
    void deleteLessonRemovesItsRecords() {
        Lesson l = lesson(1);
        att.markAllPresent(l.getId());
        att.deleteLesson(l.getId());
        assertEquals(0, db.records().count());
        assertEquals(0, db.lessons().count());
    }

    @Test
    void getLessonsFiltersByPeriodAndSortsByDateAndPair() {
        att.createLesson(subject.getId(), group.getId(), DAY.plusDays(1), 1, LessonType.LAB, "");
        lesson(3);
        lesson(2);
        att.createLesson(subject.getId(), group.getId(), DAY.plusDays(10), 1, LessonType.LAB, "");

        List<Lesson> list = att.getLessons(group.getId(), null, DAY, DAY.plusDays(5));

        assertEquals(3, list.size());
        assertEquals(2, list.get(0).getPairNumber());
        assertEquals(3, list.get(1).getPairNumber());
        assertEquals(DAY.plusDays(1), list.get(2).getDate());
    }

    @Test
    void deletingStudentRemovesHisRecords() {
        Lesson l = lesson(1);
        att.markAllPresent(l.getId());
        uni.deleteStudent(ivanov.getId());
        assertEquals(1, db.records().count());
        assertFalse(att.findRecord(l.getId(), ivanov.getId()).isPresent());
    }

    @Test
    void groupWithStudentsCannotBeDeleted() {
        assertThrows(ValidationException.class, () -> uni.deleteGroup(group.getId()));
    }

    @Test
    void duplicateRecordBookIsRejected() {
        assertThrows(ValidationException.class,
                () -> uni.addStudent("Новый", "Студент", "", group.getId(), "001"));
    }

    @Test
    void nameWithDigitsIsRejected() {
        assertThrows(ValidationException.class,
                () -> uni.addStudent("Иванов2", "Иван", "", group.getId(), "010"));
    }
}
