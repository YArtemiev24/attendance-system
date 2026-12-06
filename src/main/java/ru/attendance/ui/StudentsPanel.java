package ru.attendance.ui;

import ru.attendance.AppContext;
import ru.attendance.model.Group;
import ru.attendance.model.Student;
import ru.attendance.service.ReportService;
import ru.attendance.service.StudentStats;
import ru.attendance.service.UniversityService;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Вкладка «Студенты»: список студентов с фильтром по группе и общей посещаемостью.
 */
public class StudentsPanel extends JPanel implements Refreshable {

    private static final String ALL_GROUPS = "Все группы";

    private final UniversityService uni;
    private final ReportService reports;
    private final JComboBox<Object> groupFilter = new JComboBox<>();
    private final DefaultTableModel model =
            UiUtil.readOnlyModel("ФИО", "Группа", "Зачётная книжка", "Посещаемость, %");
    private final JTable table = UiUtil.createTable(model);
    private final List<Student> rows = new ArrayList<>();
    private boolean updatingFilter;

    public StudentsPanel(AppContext ctx) {
        super(new BorderLayout(5, 5));
        this.uni = ctx.getUniversityService();
        this.reports = ctx.getReportService();

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));
        top.add(new JLabel("Группа:"));
        top.add(groupFilter);
        JButton add = new JButton("Добавить");
        JButton edit = new JButton("Изменить");
        JButton delete = new JButton("Удалить");
        top.add(add);
        top.add(edit);
        top.add(delete);

        groupFilter.addActionListener(e -> {
            if (!updatingFilter) fillTable();
        });
        add.addActionListener(e -> edit(null));
        edit.addActionListener(e -> selected().ifPresent(this::edit));
        delete.addActionListener(e -> selected().ifPresent(this::delete));

        add(top, BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);
        refresh();
    }

    @Override
    public void refresh() {
        Object current = groupFilter.getSelectedItem();
        updatingFilter = true;
        groupFilter.removeAllItems();
        groupFilter.addItem(ALL_GROUPS);
        for (Group g : uni.getAllGroups()) {
            groupFilter.addItem(g);
            if (current instanceof Group cg && cg.getId() == g.getId()) current = g;
        }
        groupFilter.setSelectedItem(current == null ? ALL_GROUPS : current);
        updatingFilter = false;
        fillTable();
    }

    private void fillTable() {
        model.setRowCount(0);
        rows.clear();
        Object filter = groupFilter.getSelectedItem();
        List<Student> students = filter instanceof Group g
                ? uni.getStudentsOfGroup(g.getId())
                : uni.getAllStudents();
        for (Student s : students) {
            rows.add(s);
            StudentStats stats = reports.getStudentStats(s.getId(), null, null, null);
            model.addRow(new Object[]{s.getFullName(), uni.getGroup(s.getGroupId()).getName(),
                    s.getRecordBookNumber(), ReportService.formatPercent(stats.getAttendancePercent())});
        }
    }

    private Optional<Student> selected() {
        int row = UiUtil.selectedModelRow(table);
        if (row < 0) {
            UiUtil.showInfo(this, "Выберите студента в таблице");
            return Optional.empty();
        }
        return Optional.of(rows.get(row));
    }

    private void edit(Student s) {
        List<Group> groups = uni.getAllGroups();
        if (groups.isEmpty()) {
            UiUtil.showInfo(this, "Сначала создайте хотя бы одну группу");
            return;
        }
        JTextField last = new JTextField(s == null ? "" : s.getLastName(), 18);
        JTextField first = new JTextField(s == null ? "" : s.getFirstName(), 18);
        JTextField middle = new JTextField(s == null ? "" : s.getMiddleName(), 18);
        JTextField book = new JTextField(s == null ? "" : s.getRecordBookNumber(), 18);
        JComboBox<Group> group = new JComboBox<>(groups.toArray(new Group[0]));
        if (s != null) {
            groups.stream().filter(g -> g.getId() == s.getGroupId()).findFirst().ifPresent(group::setSelectedItem);
        } else if (groupFilter.getSelectedItem() instanceof Group g) {
            group.setSelectedItem(g);
        }

        String title = s == null ? "Новый студент" : "Изменение данных студента";
        while (UiUtil.showForm(this, title,
                new String[]{"Фамилия", "Имя", "Отчество", "Группа", "Зачётная книжка"},
                new JComponent[]{last, first, middle, group, book})) {
            long groupId = ((Group) group.getSelectedItem()).getId();
            boolean ok = UiUtil.run(this, () -> {
                if (s == null) {
                    uni.addStudent(last.getText(), first.getText(), middle.getText(), groupId, book.getText());
                } else {
                    uni.updateStudent(s.getId(), last.getText(), first.getText(), middle.getText(),
                            groupId, book.getText());
                }
            });
            if (ok) {
                fillTable();
                return;
            }
        }
    }

    private void delete(Student s) {
        if (UiUtil.confirm(this, "Удалить студента " + s.getFullName()
                + "?\nВсе его отметки посещаемости также будут удалены.")) {
            UiUtil.run(this, () -> uni.deleteStudent(s.getId()));
            fillTable();
        }
    }
}
