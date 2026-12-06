package ru.attendance.ui;

import ru.attendance.service.ValidationException;

import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;
import java.awt.Component;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;

/**
 * Вспомогательные методы для построения интерфейса.
 */
public final class UiUtil {

    private UiUtil() {
    }

    /**
     * Показывает модальную форму с подписями и полями ввода.
     *
     * @return {@code true}, если пользователь нажал «ОК»
     */
    public static boolean showForm(Component parent, String title, String[] labels, JComponent[] fields) {
        JPanel panel = new JPanel(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(4, 4, 4, 4);
        c.anchor = GridBagConstraints.WEST;
        for (int i = 0; i < labels.length; i++) {
            c.gridx = 0;
            c.gridy = i;
            c.fill = GridBagConstraints.NONE;
            c.weightx = 0;
            panel.add(new JLabel(labels[i] + ":"), c);
            c.gridx = 1;
            c.fill = GridBagConstraints.HORIZONTAL;
            c.weightx = 1;
            panel.add(fields[i], c);
        }
        panel.setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6));
        int result = JOptionPane.showConfirmDialog(parent, panel, title,
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        return result == JOptionPane.OK_OPTION;
    }

    public static void showError(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "Ошибка", JOptionPane.ERROR_MESSAGE);
    }

    public static void showInfo(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "Информация", JOptionPane.INFORMATION_MESSAGE);
    }

    public static boolean confirm(Component parent, String message) {
        return JOptionPane.showConfirmDialog(parent, message, "Подтверждение",
                JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE) == JOptionPane.YES_OPTION;
    }

    /**
     * Выполняет действие и показывает сообщение об ошибке, если проверка данных не прошла.
     *
     * @return {@code true}, если действие выполнено успешно
     */
    public static boolean run(Component parent, Runnable action) {
        try {
            action.run();
            return true;
        } catch (ValidationException | IllegalArgumentException e) {
            showError(parent, e.getMessage());
            return false;
        }
    }

    /** Модель таблицы, ячейки которой нельзя редактировать. */
    public static DefaultTableModel readOnlyModel(String... columns) {
        return new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }

    public static JTable createTable(DefaultTableModel model) {
        JTable table = new JTable(model);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setRowHeight(24);
        table.setAutoCreateRowSorter(true);
        table.getTableHeader().setReorderingAllowed(false);
        return table;
    }

    /** Задаёт предпочтительную ширину столбцов (0 — не менять). */
    public static void setColumnWidths(JTable table, int... widths) {
        for (int i = 0; i < widths.length && i < table.getColumnCount(); i++) {
            if (widths[i] > 0) table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }
    }

    /** Индекс выбранной строки в модели (с учётом сортировки) или -1. */
    public static int selectedModelRow(JTable table) {
        int view = table.getSelectedRow();
        return view < 0 ? -1 : table.convertRowIndexToModel(view);
    }
}
