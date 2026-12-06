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

class ReportServiceTest {

    private static final LocalDate START = LocalDate.of(2026, 9, 1);
    private static final double EPS = 1e-9;

    private UniversityService uni;
    private AttendanceService att;
    private ReportService reports;
    private Group group;
    private Subject java;
    private Subject math;
    private Student good;
    private Student bad;

    @BeforeEach
    void setUp() {
        Database db = new Database();
        uni = new UniversityService(db);
        att = new AttendanceService(db, uni);
        reports = new ReportService(uni, att);
        group = uni.addGroup("ИВТ-21", 2);
        java = uni.addSubject("Java", "");
        math = uni.addSubject("Математика", "");
        good = uni.addStudent("Аксёнов", "Антон", "", group.getId(), "1");
        bad = uni.addStudent("Бобров", "Борис", "", group.getId(), "2");

        // 4 занятия по Java: Аксёнов был везде, Бобров: был, опоздал, отсутствовал, уважительная
        AttendanceStatus[] badStatuses = {AttendanceStatus.PRESENT, AttendanceStatus.LATE,
                AttendanceStatus.ABSENT, AttendanceStatus.EXCUSED};
        for (int i = 0; i < 4; i++) {
            Lesson l = att.createLesson(java.getId(), group.getId(), START.plusDays(i), 1, LessonType.LECTURE, "");
            att.mark(l.getId(), good.getId(), AttendanceStatus.PRESENT, "");
            att.mark(l.getId(), bad.getId(), badStatuses[i], "");
        }
        // 1 занятие по математике без отметок
        att.createLesson(math.getId(), group.getId(), START.plusDays(10), 1, LessonType.PRACTICE, "");
    }

    @Test
    void studentStatsCountsEachStatus() {
        StudentStats s = reports.getStudentStats(bad.getId(), java.getId(), null, null);
        assertEquals(4, s.getTotalLessons());
        assertEquals(1, s.getPresent());
        assertEquals(1, s.getLate());
        assertEquals(1, s.getAbsent());
        assertEquals(1, s.getExcused());
        assertEquals(0, s.getNotMarked());
        assertEquals(2, s.getMissedHours());
    }

    @Test
    void excusedAbsenceDoesNotLowerPercent() {
        // (1 + 1) / (4 - 1) = 66.67 %
        StudentStats s = reports.getStudentStats(bad.getId(), java.getId(), null, null);
        assertEquals(200.0 / 3, s.getAttendancePercent(), EPS);
    }

    @Test
    void unmarkedLessonsAreNotCountedInPercent() {
        StudentStats s = reports.getStudentStats(good.getId(), null, null, null);
        assertEquals(5, s.getTotalLessons());
        assertEquals(1, s.getNotMarked());
        assertEquals(100.0, s.getAttendancePercent(), EPS);
    }

    @Test
    void periodFilterIsApplied() {
        StudentStats s = reports.getStudentStats(bad.getId(), null, START, START.plusDays(1));
        assertEquals(2, s.getTotalLessons());
        assertEquals(100.0, s.getAttendancePercent(), EPS);
    }

    @Test
    void lowAttendanceReturnsOnlyStudentsBelowThreshold() {
        List<StudentStats> low = reports.getLowAttendance(group.getId(), java.getId(), null, null, 75);
        assertEquals(1, low.size());
        assertEquals(bad.getId(), low.get(0).getStudent().getId());
    }

    @Test
    void groupAverageIsMeanOfStudentPercents() {
        List<StudentStats> report = reports.getGroupReport(group.getId(), java.getId(), null, null);
        assertEquals((100.0 + 200.0 / 3) / 2, reports.getAveragePercent(report), EPS);
    }

    @Test
    void subjectSummaryContainsOnlySubjectsWithLessons() {
        List<SubjectStats> summary = reports.getSubjectSummary(group.getId(), null, null);
        assertEquals(2, summary.size());
        SubjectStats javaStats = summary.stream()
                .filter(s -> s.getSubject().getId() == java.getId()).findFirst().orElseThrow();
        assertEquals(4, javaStats.getLessons());
        assertEquals(6, javaStats.getAttended());
        assertEquals(1, javaStats.getAbsent());
    }
}
