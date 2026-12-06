package ru.attendance.ui;

import ru.attendance.AppContext;

import javax.swing.JFrame;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JTabbedPane;
import javax.swing.KeyStroke;
import javax.swing.WindowConstants;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.IOException;

/**
 * Главное окно приложения.
 */
public class MainFrame extends JFrame {

    private final AppContext ctx;
    private final JTabbedPane tabs = new JTabbedPane();

    public MainFrame(AppContext ctx) {
        super("Система учёта посещаемости");
        this.ctx = ctx;

        tabs.addTab("Журнал", new JournalPanel(ctx));
        tabs.addTab("Студенты", new StudentsPanel(ctx));
        tabs.addTab("Группы", new GroupsPanel(ctx));
        tabs.addTab("Дисциплины", new SubjectsPanel(ctx));
        tabs.addTab("Отчёты", new ReportsPanel(ctx));
        // при переходе на вкладку перечитываем данные — они могли измениться на другой вкладке
        tabs.addChangeListener(e -> {
            Component c = tabs.getSelectedComponent();
            if (c instanceof Refreshable r) r.refresh();
        });

        setJMenuBar(createMenu());
        add(tabs);

        setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                exit();
            }
        });
        setMinimumSize(new Dimension(900, 550));
        setSize(1150, 680);
        setLocationRelativeTo(null);
    }

    private JMenuBar createMenu() {
        JMenuBar bar = new JMenuBar();

        JMenu file = new JMenu("Файл");
        JMenuItem save = new JMenuItem("Сохранить");
        save.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_S, InputEvent.CTRL_DOWN_MASK));
        save.addActionListener(e -> {
            if (save()) UiUtil.showInfo(this, "Данные сохранены в каталог\n"
                    + ctx.getStorage().getDirectory().toAbsolutePath());
        });
        JMenuItem exit = new JMenuItem("Выход");
        exit.addActionListener(e -> exit());
        file.add(save);
        file.addSeparator();
        file.add(exit);

        JMenu help = new JMenu("Справка");
        JMenuItem about = new JMenuItem("О программе");
        about.addActionListener(e -> JOptionPane.showMessageDialog(this,
                "Система учёта посещаемости\nВерсия 1.0\n\n"
                        + "Ведение групп, студентов и дисциплин,\n"
                        + "отметка посещаемости занятий,\n"
                        + "формирование отчётов и экспорт в CSV.",
                "О программе", JOptionPane.INFORMATION_MESSAGE));
        help.add(about);

        bar.add(file);
        bar.add(help);
        return bar;
    }

    private boolean save() {
        try {
            ctx.save();
            return true;
        } catch (IOException e) {
            UiUtil.showError(this, "Не удалось сохранить данные: " + e.getMessage());
            return false;
        }
    }

    private void exit() {
        if (save()) {
            dispose();
            System.exit(0);
        } else if (UiUtil.confirm(this, "Данные не сохранены. Всё равно выйти?")) {
            dispose();
            System.exit(0);
        }
    }
}
