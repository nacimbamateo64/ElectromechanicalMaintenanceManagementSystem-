package ec.edu.espe.electromechanicalmaintenancemanagementsystem.view;

import ec.edu.espe.electromechanicalmaintenancemanagementsystem.controller.AppContext;
import java.awt.BorderLayout;
import java.awt.Component;
import java.util.concurrent.Callable;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;

/**
 * Base class of every module shown inside FrmMain (CardLayout): title, short description,
 * record counter and helpers to run operations in the background and show messages.
 */
public abstract class ModulePanel extends JPanel {
    protected final AppContext context;
    private final JLabel lblCount = new JLabel();

    protected ModulePanel(AppContext context, String title, String description) {
        super(new BorderLayout(0, 12));
        this.context = context;
        setBackground(Theme.BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(14, 18, 14, 18));

        JPanel titles = new JPanel();
        titles.setOpaque(false);
        titles.setLayout(new BoxLayout(titles, BoxLayout.Y_AXIS));
        JLabel lblTitle = new JLabel(title);
        lblTitle.setFont(Theme.FONT_MODULE_TITLE);
        lblTitle.setForeground(Theme.NAVY);
        titles.add(lblTitle);
        if (description != null && !description.isEmpty()) {
            JLabel lblDescription = new JLabel(description);
            lblDescription.setFont(Theme.FONT_SMALL);
            lblDescription.setForeground(Theme.TEXT_MUTED);
            titles.add(lblDescription);
        }
        lblCount.setFont(Theme.FONT_UI_BOLD);
        lblCount.setForeground(Theme.NAVY);
        lblCount.setOpaque(true);
        lblCount.setBackground(Theme.TABLE_HEADER);
        lblCount.setBorder(BorderFactory.createEmptyBorder(4, 10, 4, 10));
        lblCount.setVisible(false);

        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.add(titles, BorderLayout.WEST);
        JPanel countHolder = new JPanel(new BorderLayout());
        countHolder.setOpaque(false);
        countHolder.add(lblCount, BorderLayout.SOUTH);
        header.add(countHolder, BorderLayout.EAST);
        add(header, BorderLayout.NORTH);
    }

    protected void setContent(Component content) {
        add(content, BorderLayout.CENTER);
    }

    protected void setRecordCount(int count) {
        lblCount.setText(count + (count == 1 ? " registro" : " registros"));
        lblCount.setVisible(true);
    }

    /** Re-reads the data of the session (in memory) and repaints the tables. */
    public abstract void refreshData();

    /** Called by FrmMain every time the module becomes visible. */
    public void onShow() {
        refreshData();
    }

    protected <T> void runTask(String busyMessage, Callable<T> work, Consumer<T> onSuccess) {
        BackgroundTask.run(this, busyMessage, work, onSuccess);
    }

    protected void info(String message) {
        JOptionPane.showMessageDialog(this, message, "Operación exitosa", JOptionPane.INFORMATION_MESSAGE);
    }

    protected void warn(String message) {
        JOptionPane.showMessageDialog(this, message, "Aviso", JOptionPane.WARNING_MESSAGE);
    }

    protected boolean confirm(String message, String title) {
        return JOptionPane.showConfirmDialog(this, message, title, JOptionPane.YES_NO_OPTION,
                JOptionPane.QUESTION_MESSAGE) == JOptionPane.YES_OPTION;
    }

    /** Validates a whole number typed by the user. */
    protected static int parseInt(String text, String field) {
        try {
            return Integer.parseInt(text.trim());
        } catch (NumberFormatException | NullPointerException exception) {
            throw new IllegalArgumentException(field + " debe ser un número entero.");
        }
    }
}
