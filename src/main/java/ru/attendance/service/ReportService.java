package ru.attendance.service;

import ru.attendance.model.AttendanceRecord;
import ru.attendance.model.Group;
import ru.attendance.model.Lesson;
import ru.attendance.model.Student;
import ru.attendance.model.Subject;
import ru.attendance.util.CsvUtil;
import ru.attendance.util.DateUtil;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Формирование отчётов и статистики по посещаемости.
 */
public class ReportService {

    private final UniversityService university;
    private final AttendanceService attendance;

    public ReportService(UniversityService university, AttendanceService attendance) {
        this.university = university;
        this.attendance = attendance;
    }

    /**
     * Статистика одного студента.
     *
     * @param subjectId дисциплина или {@code null} — по всем дисциплинам
     */
    public StudentStats getStudentStats(long studentId, Long subjectId, LocalDate from, LocalDate to) {
        Student student = university.getStudent(studentId);
        List<Lesson> lessons = attendance.getLessons(student.getGroupId(), subjectId, from, to);
        return calculate(student, lessons);
    }

    private StudentStats calculate(Student student, List<Lesson> lessons) {
        StudentStats stats = new StudentStats(student);
        for (Lesson lesson : lessons) {
            stats.addLesson();
            Optional<AttendanceRecord> r = attendance.findRecord(lesson.getId(), student.getId());
            if (r.isEmpty()) continue;
            switch (r.get().getStatus()) {
                case PRESENT -> stats.addPresent();
                case LATE -> stats.addLate();
                case ABSENT -> stats.addAbsent();
                case EXCUSED -> stats.addExcused();
            }
        }
        return stats;
    }

    /** Ведомость посещаемости группы: статистика каждого студента. */
    public List<StudentStats> getGroupReport(long groupId, Long subjectId, LocalDate from, LocalDate to) {
        List<Lesson> lessons = attendance.getLessons(groupId, subjectId, from, to);
        List<StudentStats> result = new ArrayList<>();
        for (Student s : university.getStudentsOfGroup(groupId)) {
            result.add(calculate(s, lessons));
        }
        return result;
    }

    /** Средний процент посещаемости по списку студентов. */
    public double getAveragePercent(List<StudentStats> stats) {
        return stats.stream().mapToDouble(StudentStats::getAttendancePercent).average().orElse(0);
    }

    /** Студенты, у которых посещаемость ниже порога (в процентах), по возрастанию процента. */
    public List<StudentStats> getLowAttendance(long groupId, Long subjectId, LocalDate from, LocalDate to,
                                               double thresholdPercent) {
        return getGroupReport(groupId, subjectId, from, to).stream()
                .filter(s -> s.getAttendancePercent() < thresholdPercent)
                .sorted(Comparator.comparingDouble(StudentStats::getAttendancePercent))
                .collect(Collectors.toList());
    }

    /** Сводка по всем дисциплинам, которые были у группы за период. */
    public List<SubjectStats> getSubjectSummary(long groupId, LocalDate from, LocalDate to) {
        List<SubjectStats> result = new ArrayList<>();
        for (Subject subject : university.getAllSubjects()) {
            List<StudentStats> report = getGroupReport(groupId, subject.getId(), from, to);
            int lessons = attendance.getLessons(groupId, subject.getId(), from, to).size();
            if (lessons == 0) continue;
            int attended = report.stream().mapToInt(StudentStats::getAttended).sum();
            int absent = report.stream().mapToInt(StudentStats::getAbsent).sum();
            result.add(new SubjectStats(subject, lessons, attended, absent, getAveragePercent(report)));
        }
        return result;
    }

    /** Сохраняет ведомость группы в CSV-файл (открывается в Excel). */
    public void exportGroupReport(long groupId, Long subjectId, LocalDate from, LocalDate to, Path file)
            throws IOException {
        Group group = university.getGroup(groupId);
        String subjectName = subjectId == null ? "все дисциплины" : university.getSubject(subjectId).getName();
        List<StudentStats> report = getGroupReport(groupId, subjectId, from, to);

        List<String> lines = new ArrayList<>();
        lines.add(CsvUtil.toLine("Ведомость посещаемости"));
        lines.add(CsvUtil.toLine("Группа", group.getName()));
        lines.add(CsvUtil.toLine("Дисциплина", subjectName));
        lines.add(CsvUtil.toLine("Период", (from == null ? "…" : DateUtil.format(from))
                + " — " + (to == null ? "…" : DateUtil.format(to))));
        lines.add("");
        lines.add(CsvUtil.toLine("№", "ФИО", "Зачётная книжка", "Занятий", "Присутствовал", "Опоздал",
                "Отсутствовал", "Уваж. причина", "Не отмечено", "Пропущено часов", "Посещаемость, %"));
        int n = 1;
        for (StudentStats s : report) {
            lines.add(CsvUtil.toLine(String.valueOf(n++), s.getStudent().getFullName(),
                    s.getStudent().getRecordBookNumber(), String.valueOf(s.getTotalLessons()),
                    String.valueOf(s.getPresent()), String.valueOf(s.getLate()),
                    String.valueOf(s.getAbsent()), String.valueOf(s.getExcused()),
                    String.valueOf(s.getNotMarked()), String.valueOf(s.getMissedHours()),
                    formatPercent(s.getAttendancePercent())));
        }
        lines.add("");
        lines.add(CsvUtil.toLine("Средняя посещаемость группы, %", formatPercent(getAveragePercent(report))));

        // BOM нужен, чтобы Excel правильно определил кодировку UTF-8
        Files.writeString(file, "﻿" + String.join(System.lineSeparator(), lines), StandardCharsets.UTF_8);
    }

    public static String formatPercent(double value) {
        return String.format(Locale.forLanguageTag("ru"), "%.1f", value);
    }
}
