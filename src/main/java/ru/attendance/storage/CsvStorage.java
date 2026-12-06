package ru.attendance.storage;

import ru.attendance.model.AttendanceRecord;
import ru.attendance.model.AttendanceStatus;
import ru.attendance.model.Entity;
import ru.attendance.model.Group;
import ru.attendance.model.Lesson;
import ru.attendance.model.LessonType;
import ru.attendance.model.Student;
import ru.attendance.model.Subject;
import ru.attendance.repository.Database;
import ru.attendance.repository.Repository;
import ru.attendance.util.CsvUtil;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Function;

/**
 * Сохранение и загрузка данных в набор CSV-файлов (по одному файлу на сущность).
 * Первая строка каждого файла — заголовок, далее по одной строке на объект.
 */
public class CsvStorage {

    static final String GROUPS_FILE = "groups.csv";
    static final String STUDENTS_FILE = "students.csv";
    static final String SUBJECTS_FILE = "subjects.csv";
    static final String LESSONS_FILE = "lessons.csv";
    static final String RECORDS_FILE = "attendance.csv";

    private final Path directory;

    public CsvStorage(Path directory) {
        this.directory = directory;
    }

    public Path getDirectory() {
        return directory;
    }

    // ------------------------------------------------------------------ сохранение

    public void save(Database db) throws IOException {
        Files.createDirectories(directory);

        write(GROUPS_FILE, List.of("id", "name", "course"), db.groups(),
                g -> List.of(id(g), g.getName(), String.valueOf(g.getCourse())));

        write(STUDENTS_FILE, List.of("id", "lastName", "firstName", "middleName", "groupId", "recordBook"),
                db.students(),
                s -> List.of(id(s), s.getLastName(), s.getFirstName(), nz(s.getMiddleName()),
                        String.valueOf(s.getGroupId()), s.getRecordBookNumber()));

        write(SUBJECTS_FILE, List.of("id", "name", "teacher"), db.subjects(),
                s -> List.of(id(s), s.getName(), nz(s.getTeacher())));

        write(LESSONS_FILE, List.of("id", "subjectId", "groupId", "date", "pair", "type", "topic"),
                db.lessons(),
                l -> List.of(id(l), String.valueOf(l.getSubjectId()), String.valueOf(l.getGroupId()),
                        l.getDate().toString(), String.valueOf(l.getPairNumber()),
                        l.getType().name(), nz(l.getTopic())));

        write(RECORDS_FILE, List.of("id", "lessonId", "studentId", "status", "comment"),
                db.records(),
                r -> List.of(id(r), String.valueOf(r.getLessonId()), String.valueOf(r.getStudentId()),
                        r.getStatus().name(), nz(r.getComment())));
    }

    private <T extends Entity> void write(String fileName, List<String> header, Repository<T> repo,
                                          Function<T, List<String>> mapper) throws IOException {
        List<String> lines = new ArrayList<>();
        lines.add(CsvUtil.toLine(header));
        repo.findAll().stream()
                .sorted(Comparator.comparingLong(Entity::getId))
                .forEach(e -> lines.add(CsvUtil.toLine(mapper.apply(e))));
        Files.write(directory.resolve(fileName), lines, StandardCharsets.UTF_8);
    }

    // ------------------------------------------------------------------ загрузка

    /**
     * Загружает данные из каталога. Отсутствующие файлы пропускаются.
     * Текущее содержимое базы предварительно очищается.
     */
    public void load(Database db) throws IOException {
        db.clear();

        read(GROUPS_FILE, db.groups(), f -> {
            Group g = new Group(f.get(1), Integer.parseInt(f.get(2)));
            g.setId(Long.parseLong(f.get(0)));
            return g;
        });

        read(STUDENTS_FILE, db.students(), f -> {
            Student s = new Student(f.get(1), f.get(2), f.get(3), Long.parseLong(f.get(4)), f.get(5));
            s.setId(Long.parseLong(f.get(0)));
            return s;
        });

        read(SUBJECTS_FILE, db.subjects(), f -> {
            Subject s = new Subject(f.get(1), f.get(2));
            s.setId(Long.parseLong(f.get(0)));
            return s;
        });

        read(LESSONS_FILE, db.lessons(), f -> {
            Lesson l = new Lesson(Long.parseLong(f.get(1)), Long.parseLong(f.get(2)),
                    LocalDate.parse(f.get(3)), Integer.parseInt(f.get(4)),
                    LessonType.valueOf(f.get(5)), f.get(6));
            l.setId(Long.parseLong(f.get(0)));
            return l;
        });

        read(RECORDS_FILE, db.records(), f -> {
            AttendanceRecord r = new AttendanceRecord(Long.parseLong(f.get(1)), Long.parseLong(f.get(2)),
                    AttendanceStatus.valueOf(f.get(3)), f.get(4));
            r.setId(Long.parseLong(f.get(0)));
            return r;
        });
    }

    private <T extends Entity> void read(String fileName, Repository<T> repo,
                                         Function<List<String>, T> mapper) throws IOException {
        Path file = directory.resolve(fileName);
        if (!Files.exists(file)) return;

        List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);
        for (int i = 1; i < lines.size(); i++) { // строка 0 — заголовок
            String line = lines.get(i);
            if (line.isBlank()) continue;
            try {
                repo.save(mapper.apply(CsvUtil.parseLine(line)));
            } catch (RuntimeException e) {
                throw new IOException("Ошибка в файле " + fileName + ", строка " + (i + 1)
                        + ": " + e.getMessage(), e);
            }
        }
    }

    private static String id(Entity e) {
        return String.valueOf(e.getId());
    }

    private static String nz(String s) {
        return s == null ? "" : s;
    }
}
