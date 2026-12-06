package ru.attendance;

import ru.attendance.repository.Database;
import ru.attendance.service.AttendanceService;
import ru.attendance.service.ReportService;
import ru.attendance.service.UniversityService;
import ru.attendance.storage.CsvStorage;

import java.io.IOException;
import java.nio.file.Path;

/**
 * Контекст приложения: создаёт и связывает между собой хранилище и сервисы.
 */
public class AppContext {

    private final Database database = new Database();
    private final CsvStorage storage;
    private final UniversityService universityService;
    private final AttendanceService attendanceService;
    private final ReportService reportService;

    public AppContext(Path dataDirectory) {
        this.storage = new CsvStorage(dataDirectory);
        this.universityService = new UniversityService(database);
        this.attendanceService = new AttendanceService(database, universityService);
        this.reportService = new ReportService(universityService, attendanceService);
    }

    public void load() throws IOException {
        storage.load(database);
    }

    public void save() throws IOException {
        storage.save(database);
    }

    public Database getDatabase() {
        return database;
    }

    public CsvStorage getStorage() {
        return storage;
    }

    public UniversityService getUniversityService() {
        return universityService;
    }

    public AttendanceService getAttendanceService() {
        return attendanceService;
    }

    public ReportService getReportService() {
        return reportService;
    }
}
