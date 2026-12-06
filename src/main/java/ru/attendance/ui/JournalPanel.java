package ru.attendance.ui;

import ru.attendance.AppContext;
import ru.attendance.model.AttendanceStatus;
import ru.attendance.model.Group;
import ru.attendance.model.Lesson;
import ru.attendance.model.LessonType;
import ru.attendance.model.Subject;
import ru.attendance.service.AttendanceService;
import ru.attendance.service.UniversityService;
import ru.attendance.util.DateUtil;

import javax.swing.BorderFactory;
import javax.swing.DefaultCellEditor;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SpinnerNumberModel;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Вкладка «Журнал»: занятия выбранной группы и отметки посещаемости по каждому занятию.
 */
public class JournalPanel extends JPanel implements Refreshable {

    private static final String ALL_SUBJECTS = "Все дисциплины";

    private final UniversityService uni;
    private final AttendanceService att;

    private final JComboBox<Group> groupBox = new JComboBox<>();
    private final JComboBox<Object> subjectBox = new JComboBox<>();

    private final DefaultTableModel lessonsModel =
            UiUtil.readOnlyModel("Дата", "Пара", "Дисциплина", "Вид", "Тема", "Присутствовало");
    private final JTable lessonsTable = UiUtil.createTable(lessonsModel);
    private final List<Lesson> lessonRows = new ArrayList<>();

    private final JournalTableModel journalModel;
    private final JTable journalTable;
    private final JLabel journalTitle = new JLabel("Выберите занятие слева");

    private boolean updating;

    public JournalPanel(AppContext ctx) {
        super(new BorderLayout(5, 5));
        this.uni = ctx.getUniversityService();
        this.att = ctx.getAttendanceService();

        // ---------- панель фильтров и действий с занятиями
        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));
        top.add(new JLabel("Группа:"));
        top.add(groupBox);
        top.add(new JLabel("Дисциплина:"));
        top.add(subjectBox);
        JButton addLesson = new JButton("Новое занятие");
        JButton editLesson = new JButton("Изменить");
        JButton deleteLesson = new JButton("Удалить");
        top.add(addLesson);
        top.add(editLesson);
        top.add(deleteLesson);

        groupBox.addActionListener(e -> {
            if (!updating) fillLessons();
        });
        subjectBox.addActionListener(e -> {
            if (!updating) fillLessons();
        });
        addLesson.addActionListener(e -> editLesson(null));
        editLesson.addActionListener(e -> selectedLesson().ifPresent(this::editLesson));
        deleteLesson.addActionListener(e -> selectedLesson().ifPresent(this::deleteLesson));

        UiUtil.setColumnWidths(lessonsTable, 80, 40, 170, 120, 150, 100);
        lessonsTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) showJournal();
        });

        // ---------- таблица отметок
        journalModel = new JournalTableModel(att);
        journalModel.setOnChange(this::updateAttendanceCell);
        journalTable = new JTable(journalModel);
        journalTable.setRowHeight(24);
        journalTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        journalTable.getTableHeader().setReorderingAllowed(false);
        UiUtil.setColumnWidths(journalTable, 30, 230, 150, 150);
        journalTable.setDefaultRenderer(AttendanceStatus.class, new StatusRenderer());
        JComboBox<AttendanceStatus> statusEditor = new JComboBox<>(AttendanceStatus.values());
        journalTable.setDefaultEditor(AttendanceStatus.class, new DefaultCellEditor(statusEditor));

        JButton allPresent = new JButton("Отметить всех присутствующими");
        JButton clearMark = new JButton("Снять отметку");
        allPresent.addActionListener(e -> markAllPresent());
        clearMark.addActionListener(e -> clearMark());

        JPanel journalButtons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        journalButtons.add(allPresent);
        journalButtons.add(clearMark);

        JPanel right = new JPanel(new BorderLayout(5, 5));
        journalTitle.setBorder(BorderFactory.createEmptyBorder(4, 4, 4, 4));
        right.add(journalTitle, BorderLayout.NORTH);
        right.add(new JScrollPane(journalTable), BorderLayout.CENTER);
        right.add(journalButtons, BorderLayout.SOUTH);

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT,
                new JScrollPane(lessonsTable), right);
        split.setResizeWeight(0.55);

        add(top, BorderLayout.NORTH);
        add(split, BorderLayout.CENTER);
        add(new JLabel("  Статус меняется двойным щелчком по ячейке «Статус». "
                + "Изменения сохраняются автоматически при выходе (или Файл → Сохранить)."), BorderLayout.SOUTH);
        refresh();
    }

    // ================================================================== загрузка данных

    @Override
    public void refresh() {
        updating = true;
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
        updating = false;
        fillLessons();
    }

    private Long selectedSubjectId() {
        return subjectBox.getSelectedItem() instanceof Subject s ? s.getId() : null;
    }

    private void fillLessons() {
        Long keepId = journalModel.getLessonId();
        lessonsModel.setRowCount(0);
        lessonRows.clear();
        Group group = (Group) groupBox.getSelectedItem();
        if (group != null) {
            int groupSize = uni.getStudentsOfGroup(group.getId()).size();
            for (Lesson l : att.getLessons(group.getId(), selectedSubjectId(), null, null)) {
                lessonRows.add(l);
                lessonsModel.addRow(new Object[]{
                        DateUtil.format(l.getDate()), l.getPairNumber(),
                        uni.getSubject(l.getSubjectId()).getName(), l.getType().getTitle(),
                        l.getTopic(), att.countAttended(l.getId()) + " из " + groupSize});
            }
        }
        // восстанавливаем выделение, если занятие осталось в списке
        for (int i = 0; i < lessonRows.size(); i++) {
            if (keepId != null && lessonRows.get(i).getId() == keepId) {
                int view = lessonsTable.convertRowIndexToView(i);
                lessonsTable.setRowSelectionInterval(view, view);
                journalModel.reload();
                return;
            }
        }
        showJournal();
    }

    private void showJournal() {
        int row = UiUtil.selectedModelRow(lessonsTable);
        if (row < 0) {
            journalModel.load(null);
            journalTitle.setText("Выберите занятие слева");
            return;
        }
        Lesson l = lessonRows.get(row);
        journalModel.load(l.getId());
        journalTitle.setText("<html><b>" + uni.getSubject(l.getSubjectId()).getName() + "</b> — "
                + DateUtil.format(l.getDate()) + ", " + l.getPairNumber() + "-я пара ("
                + l.getType().getTitle().toLowerCase() + ")</html>");
    }

    /** Обновляет столбец «Присутствовало» для текущего занятия после изменения отметки. */
    private void updateAttendanceCell() {
        int row = UiUtil.selectedModelRow(lessonsTable);
        if (row < 0) return;
        Lesson l = lessonRows.get(row);
        int groupSize = uni.getStudentsOfGroup(l.getGroupId()).size();
        lessonsModel.setValueAt(att.countAttended(l.getId()) + " из " + groupSize, row, 5);
    }

    // ================================================================== действия

    private Optional<Lesson> selectedLesson() {
        int row = UiUtil.selectedModelRow(lessonsTable);
        if (row < 0) {
            UiUtil.showInfo(this, "Выберите занятие в таблице");
            return Optional.empty();
        }
        return Optional.of(lessonRows.get(row));
    }

    private void editLesson(Lesson lesson) {
        Group group = (Group) groupBox.getSelectedItem();
        List<Subject> subjects = uni.getAllSubjects();
        if (group == null || subjects.isEmpty()) {
            UiUtil.showInfo(this, "Сначала создайте группу и дисциплину");
            return;
        }
        JComboBox<Subject> subject = new JComboBox<>(subjects.toArray(new Subject[0]));
        long preselect = lesson != null ? lesson.getSubjectId()
                : (selectedSubjectId() != null ? selectedSubjectId() : -1);
        subjects.stream().filter(s -> s.getId() == preselect).findFirst().ifPresent(subject::setSelectedItem);

        JTextField date = new JTextField(DateUtil.format(lesson == null ? LocalDate.now() : lesson.getDate()), 10);
        JSpinner pair = new JSpinner(new SpinnerNumberModel(lesson == null ? 1 : lesson.getPairNumber(),
                AttendanceService.MIN_PAIR, AttendanceService.MAX_PAIR, 1));
        JComboBox<LessonType> type = new JComboBox<>(LessonType.values());
        if (lesson != null) type.setSelectedItem(lesson.getType());
        JTextField topic = new JTextField(lesson == null ? "" : lesson.getTopic(), 22);

        String title = (lesson == null ? "Новое занятие" : "Изменение занятия") + " — группа " + group.getName();
        while (UiUtil.showForm(this, title,
                new String[]{"Дисциплина", "Дата (дд.мм.гггг)", "Номер пары", "Вид занятия", "Тема"},
                new JComponent[]{subject, date, pair, type, topic})) {
            boolean ok = UiUtil.run(this, () -> {
                LocalDate d = DateUtil.parse(date.getText());
                long subjectId = ((Subject) subject.getSelectedItem()).getId();
                if (lesson == null) {
                    Lesson created = att.createLesson(subjectId, group.getId(), d, (Integer) pair.getValue(),
                            (LessonType) type.getSelectedItem(), topic.getText());
                    journalModel.load(created.getId()); // чтобы новое занятие оказалось выделенным
                } else {
                    att.updateLesson(lesson.getId(), subjectId, d, (Integer) pair.getValue(),
                            (LessonType) type.getSelectedItem(), topic.getText());
                }
            });
            if (ok) {
                fillLessons();
                return;
            }
        }
    }

    private void deleteLesson(Lesson lesson) {
        if (UiUtil.confirm(this, "Удалить занятие " + DateUtil.format(lesson.getDate()) + ", "
                + lesson.getPairNumber() + "-я пара?\nВсе отметки по нему будут удалены.")) {
            UiUtil.run(this, () -> att.deleteLesson(lesson.getId()));
            journalModel.load(null);
            fillLessons();
        }
    }

    private void markAllPresent() {
        Long lessonId = journalModel.getLessonId();
        if (lessonId == null) {
            UiUtil.showInfo(this, "Выберите занятие");
            return;
        }
        int n = att.markAllPresent(lessonId);
        journalModel.reload();
        updateAttendanceCell();
        UiUtil.showInfo(this, n == 0 ? "Все студенты уже отмечены" : "Отмечено студентов: " + n);
    }

    private void clearMark() {
        int row = journalTable.getSelectedRow();
        if (row < 0 || journalModel.getLessonId() == null) {
            UiUtil.showInfo(this, "Выберите студента в журнале");
            return;
        }
        journalModel.setValueAt(null, row, JournalTableModel.COL_STATUS);
    }
}
