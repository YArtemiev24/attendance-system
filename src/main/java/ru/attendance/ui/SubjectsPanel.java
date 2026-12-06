package ru.attendance.ui;

import ru.attendance.AppContext;
import ru.attendance.model.Subject;
import ru.attendance.repository.Database;
import ru.attendance.service.UniversityService;

import javax.swing.JButton;
import javax.swing.JComponent;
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
 * Вкладка «Дисциплины».
 */
public class SubjectsPanel extends JPanel implements Refreshable {

    private final UniversityService uni;
    private final Database db;
    private final DefaultTableModel model = UiUtil.readOnlyModel("Дисциплина", "Преподаватель", "Проведено занятий");
    private final JTable table = UiUtil.createTable(model);
    private final List<Subject> rows = new ArrayList<>();

    public SubjectsPanel(AppContext ctx) {
        super(new BorderLayout(5, 5));
        this.uni = ctx.getUniversityService();
        this.db = ctx.getDatabase();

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
        for (Subject s : uni.getAllSubjects()) {
            rows.add(s);
            int lessons = db.lessons().findBy(l -> l.getSubjectId() == s.getId()).size();
            model.addRow(new Object[]{s.getName(), s.getTeacher(), lessons});
        }
    }

    private Optional<Subject> selected() {
        int row = UiUtil.selectedModelRow(table);
        if (row < 0) {
            UiUtil.showInfo(this, "Выберите дисциплину в таблице");
            return Optional.empty();
        }
        return Optional.of(rows.get(row));
    }

    private void edit(Subject subject) {
        JTextField name = new JTextField(subject == null ? "" : subject.getName(), 22);
        JTextField teacher = new JTextField(subject == null ? "" : subject.getTeacher(), 22);
        String title = subject == null ? "Новая дисциплина" : "Изменение дисциплины";
        while (UiUtil.showForm(this, title, new String[]{"Название", "Преподаватель"},
                new JComponent[]{name, teacher})) {
            boolean ok = UiUtil.run(this, () -> {
                if (subject == null) uni.addSubject(name.getText(), teacher.getText());
                else uni.updateSubject(subject.getId(), name.getText(), teacher.getText());
            });
            if (ok) {
                refresh();
                return;
            }
        }
    }

    private void delete(Subject subject) {
        if (UiUtil.confirm(this, "Удалить дисциплину «" + subject.getName() + "»?")) {
            UiUtil.run(this, () -> uni.deleteSubject(subject.getId()));
            refresh();
        }
    }
}
