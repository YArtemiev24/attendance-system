package ru.attendance.ui;

import ru.attendance.model.AttendanceStatus;
import ru.attendance.service.AttendanceService;
import ru.attendance.service.JournalEntry;

import javax.swing.table.AbstractTableModel;
import java.util.ArrayList;
import java.util.List;

/**
 * Модель таблицы отметок для выбранного занятия.
 * Изменение ячеек «Статус» и «Комментарий» сразу записывается через {@link AttendanceService}.
 */
public class JournalTableModel extends AbstractTableModel {

    static final int COL_NUM = 0;
    static final int COL_NAME = 1;
    static final int COL_STATUS = 2;
    static final int COL_COMMENT = 3;

    private static final String[] COLUMNS = {"№", "Студент", "Статус", "Комментарий"};

    private final AttendanceService attendance;
    private List<JournalEntry> entries = new ArrayList<>();
    private Long lessonId;
    private Runnable onChange = () -> { };

    public JournalTableModel(AttendanceService attendance) {
        this.attendance = attendance;
    }

    public void setOnChange(Runnable onChange) {
        this.onChange = onChange;
    }

    /** Загружает журнал занятия; {@code null} — очистить таблицу. */
    public void load(Long lessonId) {
        this.lessonId = lessonId;
        entries = lessonId == null ? new ArrayList<>() : attendance.getJournal(lessonId);
        fireTableDataChanged();
    }

    public void reload() {
        load(lessonId);
    }

    public Long getLessonId() {
        return lessonId;
    }

    public JournalEntry getEntry(int row) {
        return entries.get(row);
    }

    @Override
    public int getRowCount() {
        return entries.size();
    }

    @Override
    public int getColumnCount() {
        return COLUMNS.length;
    }

    @Override
    public String getColumnName(int column) {
        return COLUMNS[column];
    }

    @Override
    public Class<?> getColumnClass(int column) {
        return switch (column) {
            case COL_NUM -> Integer.class;
            case COL_STATUS -> AttendanceStatus.class;
            default -> String.class;
        };
    }

    @Override
    public boolean isCellEditable(int row, int column) {
        return column == COL_STATUS || (column == COL_COMMENT && entries.get(row).isMarked());
    }

    @Override
    public Object getValueAt(int row, int column) {
        JournalEntry e = entries.get(row);
        return switch (column) {
            case COL_NUM -> row + 1;
            case COL_NAME -> e.getStudent().getFullName();
            case COL_STATUS -> e.getStatus();
            case COL_COMMENT -> e.getComment();
            default -> null;
        };
    }

    @Override
    public void setValueAt(Object value, int row, int column) {
        JournalEntry e = entries.get(row);
        long studentId = e.getStudent().getId();
        if (column == COL_STATUS) {
            attendance.mark(lessonId, studentId, (AttendanceStatus) value, e.getComment());
        } else if (column == COL_COMMENT) {
            attendance.mark(lessonId, studentId, e.getStatus(), (String) value);
        }
        entries = attendance.getJournal(lessonId);
        fireTableRowsUpdated(row, row);
        onChange.run();
    }
}
