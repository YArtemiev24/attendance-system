package ru.attendance.ui;

import ru.attendance.AppContext;
import ru.attendance.model.Group;
import ru.attendance.service.UniversityService;

import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.ArrayList;
import java.util.List;

/**
 * Вкладка «Группы»: список групп, добавление, изменение, удаление.
 */
public class GroupsPanel extends JPanel implements Refreshable {

    private final UniversityService uni;
    private final DefaultTableModel model = UiUtil.readOnlyModel("Группа", "Курс", "Студентов");
    private final JTable table = UiUtil.createTable(model);
    private final List<Group> rows = new ArrayList<>();

    public GroupsPanel(AppContext ctx) {
        super(new BorderLayout(5, 5));
        this.uni = ctx.getUniversityService();

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton add = new JButton("Добавить");
        JButton edit = new JButton("Изменить");
        JButton delete = new JButton("Удалить");
        buttons.add(add);
        buttons.add(edit);
        buttons.add(delete);

        add.addActionListener(e -> edit(null));
        edit.addActionListener(e -> selected().ifPresent(this::edit));
        delete.addActionListener(e -> selected().ifPresent(this::delete));

        add(buttons, BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);
        refresh();
    }

    @Override
    public void refresh() {
        model.setRowCount(0);
        rows.clear();
        for (Group g : uni.getAllGroups()) {
            rows.add(g);
            model.addRow(new Object[]{g.getName(), g.getCourse(), uni.getStudentsOfGroup(g.getId()).size()});
        }
    }

    private java.util.Optional<Group> selected() {
        int row = UiUtil.selectedModelRow(table);
        if (row < 0) {
            UiUtil.showInfo(this, "Выберите группу в таблице");
            return java.util.Optional.empty();
        }
        return java.util.Optional.of(rows.get(row));
    }

    private void edit(Group group) {
        JTextField name = new JTextField(group == null ? "" : group.getName(), 15);
        JSpinner course = new JSpinner(new SpinnerNumberModel(group == null ? 1 : group.getCourse(),
                UniversityService.MIN_COURSE, UniversityService.MAX_COURSE, 1));
        String title = group == null ? "Новая группа" : "Изменение группы";
        while (UiUtil.showForm(this, title, new String[]{"Название", "Курс"},
                new javax.swing.JComponent[]{name, course})) {
            boolean ok = UiUtil.run(this, () -> {
                if (group == null) uni.addGroup(name.getText(), (Integer) course.getValue());
                else uni.updateGroup(group.getId(), name.getText(), (Integer) course.getValue());
            });
            if (ok) {
                refresh();
                return;
            }
        }
    }

    private void delete(Group group) {
        if (UiUtil.confirm(this, "Удалить группу «" + group.getName() + "»?")) {
            UiUtil.run(this, () -> uni.deleteGroup(group.getId()));
            refresh();
        }
    }
}
