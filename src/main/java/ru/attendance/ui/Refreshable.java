package ru.attendance.ui;

/**
 * Панель, умеющая перечитать данные из сервисов (вызывается при переключении вкладок).
 */
public interface Refreshable {
    void refresh();
}
