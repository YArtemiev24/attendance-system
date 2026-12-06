package ru.attendance.ui;

import ru.attendance.AppContext;
import ru.attendance.model.Group;
import ru.attendance.model.Subject;
import ru.attendance.service.ReportService;
import ru.attendance.service.StudentStats;
import ru.attendance.service.SubjectStats;
import ru.attendance.service.UniversityService;
import ru.attendance.util.DateUtil;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.io.File;
import java.io.IOException;
import java.time.LocalDate;
import java.util.List;

/**
 * Вкладка «Отчёты»: ведомость группы, сводка по дисциплинам, список студентов с низкой посещаемостью.
 */
public class ReportsPanel extends JPanel implements Refreshable {

    private static final String ALL_SUBJECTS = "Все дисциплины";

    private final UniversityService uni;
    private final ReportService reports;

    private final JComboBox<Group> groupBox = new JComboBox<>();
    private final JComboBox<Object> subjectBox = new JComboBox<>();
    private final JTextField fromField = new JTextField(9);
    private final JTextField toField = new JTextField(9);
    private final JSpinner threshold = new JSpinner(new SpinnerNumberModel(75, 0, 100, 5));

    private final DefaultTableModel model = UiUtil.readOnlyModel();
    private final JTable table = UiUtil.createTable(model);
    private final JLabel summary = new JLabel(" ");

    public ReportsPanel(AppContext ctx) {
        super(new BorderLayout(5, 5));
        this.uni = ctx.getUniversityService();
        this.reports = ctx.getReportService();

        LocalDate today = LocalDate.now();
        fromField.setText(DateUtil.format(today.minusMonths(3)));
        toField.setText(DateUtil.format(today));

        JPanel filters = new JPanel(new FlowLayout(FlowLayout.LEFT));
        filters.add(new JLabel("Группа:"));
        filters.add(groupBox);
        filters.add(new JLabel("Дисциплина:"));
        filters.add(subjectBox);
        filters.add(new JLabel("с"));
        filters.add(fromField);
        filters.add(new JLabel("по"));
        filters.add(toField);
        filters.add(new JLabel("Порог, %:"));
        filters.add(threshold);

        JButton groupReport = new JButton("Ведомость группы");
        JButton subjectReport = new JButton("Сводка по дисциплинам");
        JButton lowReport = new JButton("Ниже порога");
        JButton export = new JButton("Экспорт ведомости в CSV…");
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT));
        actions.add(groupReport);
        actions.add(subjectReport);
        actions.add(lowReport);
        actions.add(export);

        groupReport.addActionListener(e -> showGroupReport(false));
        lowReport.addActionListener(e -> showGroupReport(true));
        subjectReport.addActionListener(e -> showSubjectReport());
        export.addActionListener(e -> exportCsv());

        JPanel top = new JPanel(new GridLayout(2, 1));
        top.add(filters);
        top.add(actions);

        table.setDefaultRenderer(Object.class, new PercentHighlighter());
        summary.setBorder(BorderFactory.createEmptyBorder(4, 6, 4, 6));

        add(top, BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);
        add(summary, BorderLayout.SOUTH);
        refresh();
    }

    @Override
    public void refresh() {
        Object prevGroup = groupBox.getSelectedItem();
        Object prevSubject = subjectBox.getSelectedItem();
        groupBox.removeAllItems();
        for (Group g : uni.getAllGroups()) {
            groupBox.addItem(g);
            if (prevGroup instanceof Group pg && pg.getId() == g.getId()) groupBox.setSelectedItem(g);
        }
        subjectBox.removeAllItems();
        subjectBox.addItem(ALL_SUBJECTS);
        for (Subject s : uni.getAllSubjects()) {
            subjectBox.addItem(s);
            if (prevSubject instanceof Subject ps && ps.getId() == s.getId()) subjectBox.setSelectedItem(s);
        }
    }

    private Long subjectId() {
        return subjectBox.getSelectedItem() instanceof Subject s ? s.getId() : null;
    }

    private Group requireGroup() {
        Group g = (Group) groupBox.getSelectedItem();
        if (g == null) throw new IllegalArgumentException("Выберите группу");
        return g;
    }

    private void showGroupReport(boolean onlyLow) {
        UiUtil.run(this, () -> {
            Group g = requireGroup();
            LocalDate from = DateUtil.parse(fromField.getText());
            LocalDate to = DateUtil.parse(toField.getText());
            double limit = ((Integer) threshold.getValue()).doubleValue();
            List<StudentStats> stats = onlyLow
                    ? reports.getLowAttendance(g.getId(), subjectId(), from, to, limit)
                    : reports.getGroupReport(g.getId(), subjectId(), from, to);

            model.setColumnIdentifiers(new Object[]{"№", "Студент", "Занятий", "Присутствовал", "Опоздал",
                    "Отсутствовал", "Уваж. причина", "Не отмечено", "Пропущено часов", "Посещаемость, %"});
            UiUtil.setColumnWidths(table, 35, 260, 70, 100, 70, 100, 100, 90, 110, 110);
            model.setRowCount(0);
            int n = 1;
            for (StudentStats s : stats) {
                model.addRow(new Object[]{n++, s.getStudent().getFullName(), s.getTotalLessons(),
                        s.getPresent(), s.getLate(), s.getAbsent(), s.getExcused(), s.getNotMarked(),
                        s.getMissedHours(), ReportService.formatPercent(s.getAttendancePercent())});
            }
            if (onlyLow) {
                summary.setText(stats.isEmpty()
                        ? "Студентов с посещаемостью ниже " + (int) limit + "% нет"
                        : "Студентов с посещаемостью ниже " + (int) limit + "%: " + stats.size());
            } else {
                summary.setText("Группа " + g.getName() + " — средняя посещаемость: "
                        + ReportService.formatPercent(reports.getAveragePercent(stats)) + "%");
            }
        });
    }

    private void showSubjectReport() {
        UiUtil.run(this, () -> {
            Group g = requireGroup();
            LocalDate from = DateUtil.parse(fromField.getText());
            LocalDate to = DateUtil.parse(toField.getText());
            List<SubjectStats> stats = reports.getSubjectSummary(g.getId(), from, to);

            model.setColumnIdentifiers(new Object[]{"Дисциплина", "Преподаватель", "Занятий",
                    "Посещений", "Пропусков", "Посещаемость, %"});
            UiUtil.setColumnWidths(table, 260, 200, 80, 90, 90, 110);
            model.setRowCount(0);
            for (SubjectStats s : stats) {
                model.addRow(new Object[]{s.getSubject().getName(), s.getSubject().getTeacher(),
                        s.getLessons(), s.getAttended(), s.getAbsent(),
                        ReportService.formatPercent(s.getAveragePercent())});
            }
            summary.setText("Сводка по дисциплинам для группы " + g.getName());
        });
    }

    private void exportCsv() {
        Group g = (Group) groupBox.getSelectedItem();
        if (g == null) {
            UiUtil.showInfo(this, "Выберите группу");
            return;
        }
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new File("Ведомость_" + g.getName() + ".csv"));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        UiUtil.run(this, () -> {
            try {
                reports.exportGroupReport(g.getId(), subjectId(), DateUtil.parse(fromField.getText()),
                        DateUtil.parse(toField.getText()), chooser.getSelectedFile().toPath());
                UiUtil.showInfo(this, "Ведомость сохранена:\n" + chooser.getSelectedFile());
            } catch (IOException ex) {
                UiUtil.showError(this, "Не удалось сохранить файл: " + ex.getMessage());
            }
        });
    }

    /** Подсвечивает красным строки, где посещаемость ниже порога. */
    private class PercentHighlighter extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable t, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            super.getTableCellRendererComponent(t, value, isSelected, hasFocus, row, column);
            if (isSelected) return this;
            setBackground(Color.WHITE);
            int last = t.getColumnCount() - 1;
            if (t.getColumnName(last).startsWith("Посещаемость")) {
                Object p = t.getValueAt(row, last);
                try {
                    double percent = Double.parseDouble(String.valueOf(p).replace(',', '.'));
                    if (percent < (Integer) threshold.getValue()) setBackground(new Color(0xF8D7DA));
                } catch (NumberFormatException ignored) {
                    // не число — оставляем белый фон
                }
            }
            return this;
        }
    }
}
