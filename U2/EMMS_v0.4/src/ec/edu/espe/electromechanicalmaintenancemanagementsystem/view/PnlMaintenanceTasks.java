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

/** All maintenance tasks of the visible orders; technicians record here the tasks they complete. */
public class PnlMaintenanceTasks extends ModulePanel {
    private final WorkOrderController controller;
    private final DefaultTableModel model = UiKit.readOnlyModel("Tarea", "Orden", "Equipo", "Técnico", "Descripción",
            "Tipo", "Horas", "Obligatoria", "Estado de la tarea", "Estado de la orden");
    private final JTable table = UiKit.table(model);
    private final JComboBox<String> cmbFilter = new JComboBox<>(new String[]{"Pendientes", "Completadas", "Todas"});
    private final JTextField txtSearch = UiKit.textField(16);
    private final JButton btnComplete = UiKit.button("Marcar completada", UiKit.Kind.SAVE);
    private final JButton btnPending = UiKit.button("Marcar pendiente", UiKit.Kind.UPDATE);
    private final JButton btnOpenOrder = UiKit.button("Ver orden", UiKit.Kind.PRIMARY);
    private java.util.function.IntConsumer orderOpener = id -> { };

    public PnlMaintenanceTasks(AppContext context) {
        super(context, "Tareas de mantenimiento", "Registro de las tareas realizadas en cada orden de trabajo.");
        this.controller = new WorkOrderController(context);
        UiKit.setWidths(table, 50, 55, 150, 120, 260, 90, 55, 80, 110, 110);
        UiKit.statusColumn(table, 7);
        UiKit.statusColumn(table, 8);
        UiKit.statusColumn(table, 9);
        JPanel card = UiKit.card();
        card.add(UiKit.buttonRow(UiKit.label("Mostrar:"), cmbFilter, UiKit.label("  Buscar:"), txtSearch,
                btnComplete, btnPending, btnOpenOrder), BorderLayout.NORTH);
        card.add(UiKit.scroll(table), BorderLayout.CENTER);
        setContent(card);
        cmbFilter.addActionListener(event -> refreshData());
        txtSearch.getDocument().addDocumentListener(SimpleDocumentListener.of(this::refreshData));
        table.getSelectionModel().addListSelectionListener(event -> updateButtons());
        btnComplete.addActionListener(event -> mark(true));
        btnPending.addActionListener(event -> mark(false));
        btnOpenOrder.addActionListener(event -> {
            int row = table.getSelectedRow();
            if (row >= 0) {
                orderOpener.accept((Integer) model.getValueAt(table.convertRowIndexToModel(row), 1));
            }
        });
        updateButtons();
    }

    public void setOrderOpener(java.util.function.IntConsumer opener) {
        this.orderOpener = opener;
    }

    @Override
    public void refreshData() {
        model.setRowCount(0);
        String filter = (String) cmbFilter.getSelectedItem();
        String term = txtSearch.getText().trim();
        for (WorkOrder order : controller.getVisibleOrders()) {
            for (MaintenanceTask task : order.getTasks()) {
                if ("Pendientes".equals(filter) && task.getIsCompleted() || "Completadas".equals(filter) && !task.getIsCompleted()) {
                    continue;
                }
                String equipment = controller.equipmentName(order.getEquipmentId());
                String technician = order.getTechnician() == null ? "Sin asignar" : order.getTechnician().getName();
                if (!term.isEmpty() && !(Searchable.containsIgnoreCase(task.getTaskDescription(), term)
                        || Searchable.containsIgnoreCase(equipment, term) || String.valueOf(order.getWorkOrderId()).equals(term))) {
                    continue;
                }
                model.addRow(new Object[]{task.getTaskId(), order.getWorkOrderId(), equipment, technician,
                    task.getTaskDescription(), task.getTaskType(), task.getEstimatedDuration(),
                    task.isMandatory() ? "Sí" : "No", task.getIsCompleted() ? "Completada" : "Pendiente",
                    order.getStatusType().getLabel()});
            }
        }
        setRecordCount(model.getRowCount());
        updateButtons();
    }

    private void updateButtons() {
        int row = table.getSelectedRow();
        boolean selected = row >= 0;
        boolean can = context.can(Permission.EXECUTE_ORDERS);
        btnComplete.setEnabled(selected && can);
        btnPending.setEnabled(selected && can);
        btnOpenOrder.setEnabled(selected);
    }

    private void mark(boolean completed) {
        int row = table.getSelectedRow();
        if (row < 0) {
            warn("Seleccione una tarea.");
            return;
        }
        int modelRow = table.convertRowIndexToModel(row);
        int taskId = (Integer) model.getValueAt(modelRow, 0);
        int orderId = (Integer) model.getValueAt(modelRow, 1);
        runTask("Registrando tarea...", () -> {
            controller.setTaskCompleted(orderId, taskId, completed);
            return null;
        }, ignored -> {
            context.fireDataChanged();
            refreshData();
            info("Tarea #" + taskId + (completed ? " registrada como completada." : " marcada como pendiente."));
        });
    }
}
