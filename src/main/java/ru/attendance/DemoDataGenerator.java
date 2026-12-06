package ru.attendance;

import ru.attendance.model.AttendanceStatus;
import ru.attendance.model.Group;
import ru.attendance.model.Lesson;
import ru.attendance.model.LessonType;
import ru.attendance.model.Student;
import ru.attendance.model.Subject;
import ru.attendance.service.AttendanceService;
import ru.attendance.service.UniversityService;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.List;
import java.util.Random;

/**
 * Заполняет пустую базу демонстрационными данными, чтобы сразу показать работу программы.
 */
public final class DemoDataGenerator {

    private DemoDataGenerator() {
    }

    public static void fill(AppContext ctx) {
        UniversityService uni = ctx.getUniversityService();
        AttendanceService att = ctx.getAttendanceService();
        Random random = new Random(42); // фиксированное зерно — одинаковые данные при каждом запуске

        Group g1 = uni.addGroup("ИВТ-21", 2);
        Group g2 = uni.addGroup("ПИ-22", 1);

        String[][] students1 = {
                {"Иванов", "Алексей", "Сергеевич"}, {"Петрова", "Мария", "Андреевна"},
                {"Сидоров", "Дмитрий", "Олегович"}, {"Кузнецова", "Анна", "Игоревна"},
                {"Смирнов", "Егор", "Павлович"}, {"Волкова", "Елена", "Дмитриевна"},
                {"Фёдоров", "Никита", "Александрович"}, {"Морозова", "Ольга", "Викторовна"}
        };
        String[][] students2 = {
                {"Попов", "Артём", "Николаевич"}, {"Лебедева", "Дарья", "Сергеевна"},
                {"Козлов", "Максим", "Юрьевич"}, {"Новикова", "Полина", "Алексеевна"},
                {"Соколов", "Илья", "Романович"}, {"Павлова", "Ксения", "Евгеньевна"}
        };
        int book = 210001;
        for (String[] s : students1) uni.addStudent(s[0], s[1], s[2], g1.getId(), String.valueOf(book++));
        book = 220001;
        for (String[] s : students2) uni.addStudent(s[0], s[1], s[2], g2.getId(), String.valueOf(book++));

        Subject prog = uni.addSubject("Программирование на Java", "Григорьев А. В.");
        Subject db = uni.addSubject("Базы данных", "Орлова Н. П.");
        Subject math = uni.addSubject("Высшая математика", "Белов С. М.");

        // Расписание: пн — Java (лекция + лаба), ср — БД, пт — математика
        LocalDate today = LocalDate.now();
        LocalDate start = today.minusWeeks(6).with(DayOfWeek.MONDAY);
        for (LocalDate d = start; d.isBefore(today); d = d.plusDays(1)) {
            switch (d.getDayOfWeek()) {
                case MONDAY -> {
                    lesson(att, random, prog, g1, d, 1, LessonType.LECTURE, "Лекция по Java");
                    lesson(att, random, prog, g1, d, 2, LessonType.LAB, "Лабораторная работа");
                    lesson(att, random, math, g2, d, 2, LessonType.LECTURE, "Пределы и производные");
                }
                case WEDNESDAY -> {
                    lesson(att, random, db, g1, d, 3, LessonType.LECTURE, "Реляционная модель");
                    lesson(att, random, prog, g2, d, 1, LessonType.PRACTICE, "Основы ООП");
                }
                case FRIDAY -> {
                    lesson(att, random, math, g1, d, 1, LessonType.PRACTICE, "Решение задач");
                    lesson(att, random, db, g2, d, 2, LessonType.LAB, "SQL-запросы");
                }
                default -> {
                }
            }
        }
    }

    private static void lesson(AttendanceService att, Random random, Subject subject, Group group,
                               LocalDate date, int pair, LessonType type, String topic) {
        Lesson lesson = att.createLesson(subject.getId(), group.getId(), date, pair, type, topic);
        List<Student> students = att.getJournal(lesson.getId()).stream().map(e -> e.getStudent()).toList();
        for (int i = 0; i < students.size(); i++) {
            // У каждого студента своя «дисциплинированность», чтобы статистика различалась
            double skipChance = 0.04 + (i % 4) * 0.06;
            if (i == 2) skipChance = 0.45; // «прогульщик» — попадёт в отчёт «Ниже порога»
            double r = random.nextDouble();
            AttendanceStatus status;
            String comment = "";
            if (r < skipChance) {
                status = AttendanceStatus.ABSENT;
            } else if (r < skipChance + 0.04) {
                status = AttendanceStatus.EXCUSED;
                comment = "Справка";
            } else if (r < skipChance + 0.10) {
                status = AttendanceStatus.LATE;
            } else {
                status = AttendanceStatus.PRESENT;
            }
            att.mark(lesson.getId(), students.get(i).getId(), status, comment);
        }
    }
}
