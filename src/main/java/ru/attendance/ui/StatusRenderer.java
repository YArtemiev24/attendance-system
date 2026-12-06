package ru.attendance.ui;

import ru.attendance.model.AttendanceStatus;

import javax.swing.JTable;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.Color;
import java.awt.Component;

/**
 * Раскрашивает ячейку со статусом посещения.
 */
public class StatusRenderer extends DefaultTableCellRenderer {

    static Color colorOf(AttendanceStatus status) {
        if (status == null) return new Color(0xEEEEEE);
        return switch (status) {
            case PRESENT -> new Color(0xD4EDDA);
            case LATE -> new Color(0xFFF3CD);
            case ABSENT -> new Color(0xF8D7DA);
            case EXCUSED -> new Color(0xD1ECF1);
        };
    }

    @Override
    public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                   boolean hasFocus, int row, int column) {
        AttendanceStatus status = value instanceof AttendanceStatus s ? s : null;
        super.getTableCellRendererComponent(table, status == null ? "— не отмечен —" : status.getTitle(),
                isSelected, hasFocus, row, column);
        if (!isSelected) {
            setBackground(colorOf(status));
            setForeground(Color.BLACK);
        }
        return this;
    }
}
