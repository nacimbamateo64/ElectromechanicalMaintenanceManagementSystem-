package ec.edu.espe.electromechanicalmaintenancemanagementsystem.view;

import ec.edu.espe.electromechanicalmaintenancemanagementsystem.controller.*;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.*;
import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.util.List;
import java.util.regex.Pattern;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;

/** Alerts of the system: emergencies, low stock and manual notices. They can be marked as attended. */
public class PnlAlerts extends ModulePanel {
    private final AlertController controller;
    private final DefaultTableModel model = UiKit.readOnlyModel("ID", "Fecha", "Severidad", "Mensaje", "Origen", "Estado", "Atendida por");
    private final JTable table = UiKit.table(model);
    private final JComboBox<String> cmbState = new JComboBox<>(new String[]{"Pendientes", "Atendidas", "Todas"});
    private final JComboBox<String> cmbSource = new JComboBox<>(new String[]{"Todos los orígenes", "Inventario", "Órdenes", "Manual"});
    private final JTextField txtMessage = UiKit.textField(30);
    private final JComboBox<ComboItem> cmbSeverity = new JComboBox<>();
    private final JButton btnResolve = UiKit.button("Marcar como atendida", UiKit.Kind.SAVE);
    private final JButton btnCreate = UiKit.button("Registrar alerta", UiKit.Kind.NEW);

    public PnlAlerts(AppContext context) {
        super(context, "Alertas del sistema", "Avisos de emergencias, inventario bajo y novedades registradas por el personal.");
        this.controller = new AlertController(context);
        cmbSeverity.addItem(new ComboItem(0, "Low", "Baja"));
        cmbSeverity.addItem(new ComboItem(0, "Medium", "Media"));
        cmbSeverity.addItem(new ComboItem(0, "High", "Alta"));
        cmbSeverity.setSelectedIndex(1);
        UiKit.setWidths(table, 45, 90, 80, 420, 140, 90, 140);
        UiKit.statusColumn(table, 2);
        UiKit.statusColumn(table, 5);

        JPanel toolbar = UiKit.buttonRow(UiKit.label("Estado:"), cmbState, UiKit.label("  Origen:"), cmbSource, btnResolve);
        JPanel card = UiKit.card();
        card.add(toolbar, BorderLayout.NORTH);
        card.add(UiKit.scroll(table), BorderLayout.CENTER);
        JPanel creator = UiKit.buttonRow(UiKit.label("Nueva alerta:"), txtMessage, UiKit.label("Severidad:"), cmbSeverity, btnCreate);
        card.add(creator, BorderLayout.SOUTH);
        setContent(card);

        cmbState.addActionListener(event -> refreshData());
        cmbSource.addActionListener(event -> refreshData());
        table.getSelectionModel().addListSelectionListener(event -> updateButtons());
        btnResolve.addActionListener(event -> resolve());
        btnCreate.addActionListener(event -> create());
        btnCreate.setEnabled(context.can(Permission.MANAGE_ALERTS));
        txtMessage.setEnabled(context.can(Permission.MANAGE_ALERTS));
        updateButtons();
    }

    /** Used by the menu "Alertas de stock". */
    public void showInventoryAlerts() {
        cmbState.setSelectedItem("Pendientes");
        cmbSource.setSelectedItem("Inventario");
    }

    public void showAllAlerts() {
        cmbSource.setSelectedIndex(0);
    }

    @Override
    public void refreshData() {
        model.setRowCount(0);
        String state = (String) cmbState.getSelectedItem();
        String source = (String) cmbSource.getSelectedItem();
        for (Alert alert : controller.getAll()) {
            if ("Pendientes".equals(state) && !alert.isPending() || "Atendidas".equals(state) && alert.isPending()) {
                continue;
            }
            if (!acceptsSource(alert, source)) {
                continue;
            }
            model.addRow(new Object[]{alert.getAlertId(), alert.getCreatedDate().isEmpty() ? "-" : alert.getCreatedDate(),
                alert.describeSeverity(), alert.getMessage(), alert.getSource().isEmpty() ? "-" : alert.getSource(),
                alert.isPending() ? "Pendiente" : "Atendida", alert.getResolvedBy().isEmpty() ? "-" : alert.getResolvedBy()});
        }
        setRecordCount(model.getRowCount());
        updateButtons();
    }

    private static boolean acceptsSource(Alert alert, String source) {
        switch (source) {
            case "Inventario":
                return "Inventario".equals(alert.getSource());
            case "Órdenes":
                return alert.getSource().startsWith("Orden");
            case "Manual":
                return alert.getSource().startsWith("Manual");
            default:
                return true;
        }
    }

    private void updateButtons() {
        int row = table.getSelectedRow();
        boolean pending = row >= 0 && "Pendiente".equals(model.getValueAt(table.convertRowIndexToModel(row), 5));
        btnResolve.setEnabled(pending && context.can(Permission.MANAGE_ALERTS));
    }

    private void resolve() {
        int row = table.getSelectedRow();
        if (row < 0) {
            warn("Seleccione una alerta.");
            return;
        }
        int alertId = (Integer) model.getValueAt(table.convertRowIndexToModel(row), 0);
        runTask("Actualizando alerta...", () -> {
            controller.resolve(alertId);
            return null;
        }, ignored -> {
            context.fireDataChanged();
            refreshData();
            info("La alerta #" + alertId + " fue marcada como atendida.");
        });
    }

    private void create() {
        String message = txtMessage.getText();
        String severity = ComboItem.selectedCode(cmbSeverity);
        runTask("Registrando alerta...", () -> controller.create(message, severity), alert -> {
            txtMessage.setText("");
            context.fireDataChanged();
            refreshData();
            info("Alerta #" + alert.getAlertId() + " registrada.");
        });
    }
}
