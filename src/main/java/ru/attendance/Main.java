package ru.attendance;

import ru.attendance.ui.MainFrame;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import java.io.IOException;
import java.nio.file.Path;

/**
 * Точка входа в программу.
 *
 * <p>Аргумент командной строки (необязательный) — каталог с данными. По умолчанию {@code ./data}.
 * Если каталог пуст, база заполняется демонстрационными данными.
 */
public class Main {

    public static void main(String[] args) {
        Path dataDir = Path.of(args.length > 0 ? args[0] : "data");
        AppContext ctx = new AppContext(dataDir);

        try {
            ctx.load();
        } catch (IOException e) {
            JOptionPane.showMessageDialog(null, "Не удалось загрузить данные:\n" + e.getMessage(),
                    "Ошибка", JOptionPane.ERROR_MESSAGE);
            return;
        }
        if (ctx.getDatabase().isEmpty()) {
            DemoDataGenerator.fill(ctx);
        }

        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {
                // остаётся стандартное оформление
            }
            new MainFrame(ctx).setVisible(true);
        });
    }
}
