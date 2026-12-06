package ru.attendance.storage;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import ru.attendance.model.AttendanceRecord;
import ru.attendance.model.AttendanceStatus;
import ru.attendance.model.Group;
import ru.attendance.model.Lesson;
import ru.attendance.model.LessonType;
import ru.attendance.model.Student;
import ru.attendance.model.Subject;
import ru.attendance.repository.Database;
import ru.attendance.service.AttendanceService;
import ru.attendance.service.UniversityService;

import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CsvStorageTest {

    @TempDir
    Path tempDir;

    @Test
    void saveAndLoadRestoresAllData() throws IOException {
        Database db = new Database();
        UniversityService uni = new UniversityService(db);
        AttendanceService att = new AttendanceService(db, uni);
        Group g = uni.addGroup("ИВТ-21", 2);
        Student s = uni.addStudent("О'Нил", "Анна-Мария", "", g.getId(), "77");
        Subject subj = uni.addSubject("Базы данных; SQL", "Орлова Н. П.");
        Lesson l = att.createLesson(subj.getId(), g.getId(), LocalDate.of(2026, 11, 2), 3,
                LessonType.LAB, "Тема с \"кавычками\"");
        att.mark(l.getId(), s.getId(), AttendanceStatus.EXCUSED, "Справка №5");

        CsvStorage storage = new CsvStorage(tempDir);
        storage.save(db);

        Database loaded = new Database();
        storage.load(loaded);

        assertEquals(1, loaded.groups().count());
        assertEquals("О'Нил", loaded.students().findById(s.getId()).orElseThrow().getLastName());
        assertEquals("Базы данных; SQL", loaded.subjects().findById(subj.getId()).orElseThrow().getName());
        Lesson ll = loaded.lessons().findById(l.getId()).orElseThrow();
        assertEquals(LocalDate.of(2026, 11, 2), ll.getDate());
        assertEquals(LessonType.LAB, ll.getType());
        assertEquals("Тема с \"кавычками\"", ll.getTopic());
        AttendanceRecord r = loaded.records().findAll().get(0);
        assertEquals(AttendanceStatus.EXCUSED, r.getStatus());
        assertEquals("Справка №5", r.getComment());
    }

    @Test
    void newIdsContinueAfterLoadedOnes() throws IOException {
        Database db = new Database();
        UniversityService uni = new UniversityService(db);
        uni.addGroup("A", 1);
        uni.addGroup("B", 1);
        new CsvStorage(tempDir).save(db);

        Database loaded = new Database();
        new CsvStorage(tempDir).load(loaded);
        Group c = new UniversityService(loaded).addGroup("C", 1);

        assertEquals(3, c.getId());
    }
}
