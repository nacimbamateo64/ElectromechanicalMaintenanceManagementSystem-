package ec.edu.espe.electromechanicalmaintenancemanagementsystem.view;

import ec.edu.espe.electromechanicalmaintenancemanagementsystem.controller.*;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.*;
import javax.swing.table.DefaultTableModel;

/**
 * All maintenance tasks of the visible orders; technicians record here the tasks they complete.
 * <p>
 * Screen designed with the NetBeans GUI builder (FrmMaintenanceTasks.form). Every button only calls its
 * method; the logic of the module is in the methods of this class and in the controller.
 *
 * @author Nacimba Mateo, Group5, @ESPE
 */
public class FrmMaintenanceTasks extends ModuleForm {

    private final WorkOrderController controller;
    private DefaultTableModel model;
    private java.util.function.IntConsumer orderOpener = id -> { };

    public FrmMaintenanceTasks(AppContext context) {
        super(context);
        this.controller = new WorkOrderController(context);
        initComponents();
        configureComponents();
        updateButtons();
    }

    /** Style and behaviour that the designer cannot express (hover colours, renderers, listeners). */
    private void configureComponents() {
        UiKit.styleButton(btnComplete, UiKit.Kind.SAVE);
        UiKit.styleButton(btnPending, UiKit.Kind.UPDATE);
        UiKit.styleButton(btnOpenOrder, UiKit.Kind.PRIMARY);
        model = UiKit.prepareTable(tblTasks);
        UiKit.setWidths(tblTasks, 50, 55, 150, 120, 260, 90, 55, 80, 110, 110);
        UiKit.statusColumn(tblTasks, 7);
        UiKit.statusColumn(tblTasks, 8);
        UiKit.statusColumn(tblTasks, 9);
        txtSearch.getDocument().addDocumentListener(SimpleDocumentListener.of(this::refreshData));
        tblTasks.getSelectionModel().addListSelectionListener(event -> updateButtons());
    }

    /** FrmMain gives the action that opens an order in the Work Orders module. */
    public void setOrderOpener(java.util.function.IntConsumer opener) {
        this.orderOpener = opener;
    }

    @Override
    public void refreshData() {
        model.setRowCount(0);
        String filter = (String) cmbShow.getSelectedItem();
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
        showRecordCount(lblRecordCount, model.getRowCount());
        updateButtons();
    }

    private void updateButtons() {
        boolean selected = tblTasks.getSelectedRow() >= 0;
        boolean can = context.can(Permission.EXECUTE_ORDERS);
        btnComplete.setEnabled(selected && can);
        btnPending.setEnabled(selected && can);
        btnOpenOrder.setEnabled(selected);
    }

    private void openSelectedOrder() {
        int row = tblTasks.getSelectedRow();
        if (row >= 0) {
            orderOpener.accept((Integer) model.getValueAt(tblTasks.convertRowIndexToModel(row), 1));
        }
    }

    private void markTask(boolean completed) {
        int row = tblTasks.getSelectedRow();
        if (row < 0) {
            warn("Seleccione una tarea.");
            return;
        }
        int modelRow = tblTasks.convertRowIndexToModel(row);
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

    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        pnlHeader = new javax.swing.JPanel();
        pnlTitles = new javax.swing.JPanel();
        lblTitle = new javax.swing.JLabel();
        lblDescription = new javax.swing.JLabel();
        pnlRecordCountHolder = new javax.swing.JPanel();
        lblRecordCount = new javax.swing.JLabel();
        pnlTasksCard = new javax.swing.JPanel();
        pnlTasksToolbar = new javax.swing.JPanel();
        lblShow = new javax.swing.JLabel();
        cmbShow = new javax.swing.JComboBox<>();
        lblSearch = new javax.swing.JLabel();
        txtSearch = new javax.swing.JTextField();
        btnComplete = new javax.swing.JButton();
        btnPending = new javax.swing.JButton();
        btnOpenOrder = new javax.swing.JButton();
        scrTasks = new javax.swing.JScrollPane();
        tblTasks = new javax.swing.JTable();

        setBackground(new java.awt.Color(243, 245, 248));
        setBorder(javax.swing.BorderFactory.createEmptyBorder(14, 18, 14, 18));
        setLayout(new java.awt.BorderLayout(0, 12));

        pnlHeader.setOpaque(false);
        pnlHeader.setLayout(new java.awt.BorderLayout());

        pnlTitles.setOpaque(false);
        pnlTitles.setLayout(new javax.swing.BoxLayout(pnlTitles, javax.swing.BoxLayout.Y_AXIS));

        lblTitle.setFont(new java.awt.Font("Segoe UI", 1, 20)); // NOI18N
        lblTitle.setForeground(new java.awt.Color(15, 31, 54));
        lblTitle.setText("Tareas de mantenimiento");
        pnlTitles.add(lblTitle);

        lblDescription.setForeground(new java.awt.Color(91, 103, 120));
        lblDescription.setText("Registro de las tareas realizadas en cada orden de trabajo.");
        pnlTitles.add(lblDescription);

        pnlHeader.add(pnlTitles, java.awt.BorderLayout.LINE_START);

        pnlRecordCountHolder.setOpaque(false);
        pnlRecordCountHolder.setLayout(new java.awt.BorderLayout());

        lblRecordCount.setBackground(new java.awt.Color(232, 237, 244));
        lblRecordCount.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        lblRecordCount.setForeground(new java.awt.Color(15, 31, 54));
        lblRecordCount.setText("0 registros");
        lblRecordCount.setBorder(javax.swing.BorderFactory.createEmptyBorder(4, 10, 4, 10));
        lblRecordCount.setOpaque(true);
        lblRecordCount.setVisible(false);
        pnlRecordCountHolder.add(lblRecordCount, java.awt.BorderLayout.PAGE_END);

        pnlHeader.add(pnlRecordCountHolder, java.awt.BorderLayout.LINE_END);

        add(pnlHeader, java.awt.BorderLayout.PAGE_START);

        pnlTasksCard.setBackground(new java.awt.Color(255, 255, 255));
        pnlTasksCard.setBorder(javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(220, 226, 234)), javax.swing.BorderFactory.createEmptyBorder(12, 14, 12, 14)));
        pnlTasksCard.setLayout(new java.awt.BorderLayout(0, 8));

        pnlTasksToolbar.setOpaque(false);
        pnlTasksToolbar.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 6, 0));

        lblShow.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblShow.setForeground(new java.awt.Color(91, 103, 120));
        lblShow.setText("Mostrar:");
        pnlTasksToolbar.add(lblShow);

        cmbShow.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Pendientes", "Completadas", "Todas" }));
        cmbShow.addActionListener(this::cmbShowActionPerformed);
        pnlTasksToolbar.add(cmbShow);

        lblSearch.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblSearch.setForeground(new java.awt.Color(91, 103, 120));
        lblSearch.setText("  Buscar:");
        pnlTasksToolbar.add(lblSearch);

        txtSearch.setColumns(16);
        txtSearch.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        txtSearch.setForeground(new java.awt.Color(31, 41, 55));
        txtSearch.setBorder(javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(220, 226, 234)), javax.swing.BorderFactory.createEmptyBorder(5, 8, 5, 8)));
        pnlTasksToolbar.add(txtSearch);

        btnComplete.setBackground(new java.awt.Color(30, 122, 70));
        btnComplete.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        btnComplete.setForeground(new java.awt.Color(255, 255, 255));
        btnComplete.setText("Marcar completada");
        btnComplete.setBorder(javax.swing.BorderFactory.createEmptyBorder(7, 14, 7, 14));
        btnComplete.setBorderPainted(false);
        btnComplete.setContentAreaFilled(false);
        btnComplete.setFocusPainted(false);
        btnComplete.setOpaque(true);
        btnComplete.addActionListener(this::btnCompleteActionPerformed);
        pnlTasksToolbar.add(btnComplete);

        btnPending.setBackground(new java.awt.Color(199, 120, 10));
        btnPending.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        btnPending.setForeground(new java.awt.Color(255, 255, 255));
        btnPending.setText("Marcar pendiente");
        btnPending.setBorder(javax.swing.BorderFactory.createEmptyBorder(7, 14, 7, 14));
        btnPending.setBorderPainted(false);
        btnPending.setContentAreaFilled(false);
        btnPending.setFocusPainted(false);
        btnPending.setOpaque(true);
        btnPending.addActionListener(this::btnPendingActionPerformed);
        pnlTasksToolbar.add(btnPending);

        btnOpenOrder.setBackground(new java.awt.Color(27, 47, 77));
        btnOpenOrder.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        btnOpenOrder.setForeground(new java.awt.Color(255, 255, 255));
        btnOpenOrder.setText("Ver orden");
        btnOpenOrder.setBorder(javax.swing.BorderFactory.createEmptyBorder(7, 14, 7, 14));
        btnOpenOrder.setBorderPainted(false);
        btnOpenOrder.setContentAreaFilled(false);
        btnOpenOrder.setFocusPainted(false);
        btnOpenOrder.setOpaque(true);
        btnOpenOrder.addActionListener(this::btnOpenOrderActionPerformed);
        pnlTasksToolbar.add(btnOpenOrder);

        pnlTasksCard.add(pnlTasksToolbar, java.awt.BorderLayout.PAGE_START);

        scrTasks.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(220, 226, 234)));

        tblTasks.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Tarea", "Orden", "Equipo", "Técnico", "Descripción", "Tipo", "Horas", "Obligatoria", "Estado de la tarea", "Estado de la orden"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false, false, false, false, false, false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        scrTasks.setViewportView(tblTasks);

        pnlTasksCard.add(scrTasks, java.awt.BorderLayout.CENTER);

        add(pnlTasksCard, java.awt.BorderLayout.CENTER);
    }// </editor-fold>//GEN-END:initComponents

    private void cmbShowActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_cmbShowActionPerformed
        refreshData();
    }//GEN-LAST:event_cmbShowActionPerformed

    private void btnCompleteActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnCompleteActionPerformed
        markTask(true);
    }//GEN-LAST:event_btnCompleteActionPerformed

    private void btnPendingActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnPendingActionPerformed
        markTask(false);
    }//GEN-LAST:event_btnPendingActionPerformed

    private void btnOpenOrderActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnOpenOrderActionPerformed
        openSelectedOrder();
    }//GEN-LAST:event_btnOpenOrderActionPerformed

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnComplete;
    private javax.swing.JButton btnOpenOrder;
    private javax.swing.JButton btnPending;
    private javax.swing.JComboBox<String> cmbShow;
    private javax.swing.JLabel lblDescription;
    private javax.swing.JLabel lblRecordCount;
    private javax.swing.JLabel lblSearch;
    private javax.swing.JLabel lblShow;
    private javax.swing.JLabel lblTitle;
    private javax.swing.JPanel pnlHeader;
    private javax.swing.JPanel pnlRecordCountHolder;
    private javax.swing.JPanel pnlTasksCard;
    private javax.swing.JPanel pnlTasksToolbar;
    private javax.swing.JPanel pnlTitles;
    private javax.swing.JScrollPane scrTasks;
    private javax.swing.JTable tblTasks;
    private javax.swing.JTextField txtSearch;
    // End of variables declaration//GEN-END:variables
}
