package ec.edu.espe.electromechanicalmaintenancemanagementsystem.view;

import ec.edu.espe.electromechanicalmaintenancemanagementsystem.controller.AppContext;
import java.util.concurrent.Callable;
import java.util.function.Consumer;
import java.util.regex.Pattern;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JTable;
import javax.swing.RowFilter;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;

/**
 * Base class of every module form shown inside FrmMain (CardLayout). The screens themselves
 * are designed with the NetBeans GUI builder (FrmXxx.form); this class only keeps the session
 * context and the helpers shared by all modules: background tasks, messages and table selection.
 *
 * @author Nacimba Mateo, Group5, @ESPE
 */
public abstract class ModuleForm extends javax.swing.JPanel {
    protected final AppContext context;

    protected ModuleForm(AppContext context) {
        this.context = context;
    }

    /** Re-reads the data of the session (in memory) and repaints the tables. */
    public abstract void refreshData();

    /** Called by FrmMain every time the module becomes visible. */
    public void onShow() {
        refreshData();
    }

    /** Shows "n registros" in the counter of the header. */
    protected void showRecordCount(JLabel lblRecordCount, int count) {
        lblRecordCount.setText(count + (count == 1 ? " registro" : " registros"));
        lblRecordCount.setVisible(true);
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

    /** Value of the first column (the ID) of the selected row, or null when nothing is selected. */
    protected static Object selectedKey(JTable table) {
        int viewRow = table.getSelectedRow();
        return viewRow < 0 ? null : table.getModel().getValueAt(table.convertRowIndexToModel(viewRow), 0);
    }

    /** Selects (and scrolls to) the row whose first column equals the key. */
    protected static void selectRowByKey(JTable table, Object key) {
        if (key == null) {
            return;
        }
        for (int row = 0; row < table.getModel().getRowCount(); row++) {
            if (key.equals(table.getModel().getValueAt(row, 0))) {
                int viewRow = table.convertRowIndexToView(row);
                if (viewRow >= 0) {
                    table.setRowSelectionInterval(viewRow, viewRow);
                    table.scrollRectToVisible(table.getCellRect(viewRow, 0, true));
                }
                return;
            }
        }
    }

    /** Shows only the rows whose column equals the option of the filter combo (first option = all). */
    protected static void applyTableFilter(JTable table, JComboBox<String> cmbFilter, int column) {
        @SuppressWarnings("unchecked")
        TableRowSorter<DefaultTableModel> sorter = (TableRowSorter<DefaultTableModel>) table.getRowSorter();
        if (cmbFilter == null || cmbFilter.getSelectedIndex() <= 0 || column < 0) {
            sorter.setRowFilter(null);
        } else {
            String value = String.valueOf(cmbFilter.getSelectedItem());
            sorter.setRowFilter(RowFilter.regexFilter("^" + Pattern.quote(value) + "$", column));
        }
    }
}
