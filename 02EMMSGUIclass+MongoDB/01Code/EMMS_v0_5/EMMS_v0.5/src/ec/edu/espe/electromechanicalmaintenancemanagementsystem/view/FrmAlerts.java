package ec.edu.espe.electromechanicalmaintenancemanagementsystem.view;

import ec.edu.espe.electromechanicalmaintenancemanagementsystem.controller.*;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.*;
import javax.swing.table.DefaultTableModel;

/**
 * Alerts of the system: emergencies, low stock and manual notices. They can be marked as attended.
 * <p>
 * Screen designed with the NetBeans GUI builder (FrmAlerts.form). Every button only calls its
 * method; the logic of the module is in the methods of this class and in the controller.
 *
 * @author Nacimba Mateo, Group5, @ESPE
 */
public class FrmAlerts extends ModuleForm {

    private final AlertController controller;
    private DefaultTableModel model;

    public FrmAlerts(AppContext context) {
        super(context);
        this.controller = new AlertController(context);
        initComponents();
        configureComponents();
        updateButtons();
    }

    /** Style and behaviour that the designer cannot express (hover colours, renderers, listeners). */
    private void configureComponents() {
        UiKit.styleButton(btnResolve, UiKit.Kind.SAVE);
        UiKit.styleButton(btnCreateAlert, UiKit.Kind.NEW);
        cmbSeverity.addItem(new ComboItem(0, "Low", "Baja"));
        cmbSeverity.addItem(new ComboItem(0, "Medium", "Media"));
        cmbSeverity.addItem(new ComboItem(0, "High", "Alta"));
        cmbSeverity.setSelectedIndex(1);
        model = UiKit.prepareTable(tblAlerts);
        UiKit.setWidths(tblAlerts, 45, 90, 80, 420, 140, 90, 140);
        UiKit.statusColumn(tblAlerts, 2);
        UiKit.statusColumn(tblAlerts, 5);
        tblAlerts.getSelectionModel().addListSelectionListener(event -> updateButtons());
        btnCreateAlert.setEnabled(context.can(Permission.MANAGE_ALERTS));
        txtMessage.setEnabled(context.can(Permission.MANAGE_ALERTS));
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
        showRecordCount(lblRecordCount, model.getRowCount());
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
        int row = tblAlerts.getSelectedRow();
        boolean pending = row >= 0 && "Pendiente".equals(model.getValueAt(tblAlerts.convertRowIndexToModel(row), 5));
        btnResolve.setEnabled(pending && context.can(Permission.MANAGE_ALERTS));
    }

    private void resolveAlert() {
        int row = tblAlerts.getSelectedRow();
        if (row < 0) {
            warn("Seleccione una alerta.");
            return;
        }
        int alertId = (Integer) model.getValueAt(tblAlerts.convertRowIndexToModel(row), 0);
        runTask("Actualizando alerta...", () -> {
            controller.resolve(alertId);
            return null;
        }, ignored -> {
            context.fireDataChanged();
            refreshData();
            info("La alerta #" + alertId + " fue marcada como atendida.");
        });
    }

    private void createAlert() {
        String message = txtMessage.getText();
        String severity = ComboItem.selectedCode(cmbSeverity);
        runTask("Registrando alerta...", () -> controller.create(message, severity), alert -> {
            txtMessage.setText("");
            context.fireDataChanged();
            refreshData();
            info("Alerta #" + alert.getAlertId() + " registrada.");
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
        pnlAlertsCard = new javax.swing.JPanel();
        pnlAlertsToolbar = new javax.swing.JPanel();
        lblState = new javax.swing.JLabel();
        cmbState = new javax.swing.JComboBox<>();
        lblSource = new javax.swing.JLabel();
        cmbSource = new javax.swing.JComboBox<>();
        btnResolve = new javax.swing.JButton();
        scrAlerts = new javax.swing.JScrollPane();
        tblAlerts = new javax.swing.JTable();
        pnlNewAlert = new javax.swing.JPanel();
        lblNewAlert = new javax.swing.JLabel();
        txtMessage = new javax.swing.JTextField();
        lblSeverity = new javax.swing.JLabel();
        cmbSeverity = new javax.swing.JComboBox<>();
        btnCreateAlert = new javax.swing.JButton();

        setBackground(new java.awt.Color(244, 245, 247));
        setBorder(javax.swing.BorderFactory.createEmptyBorder(14, 18, 14, 18));
        setLayout(new java.awt.BorderLayout(0, 12));

        pnlHeader.setOpaque(false);
        pnlHeader.setLayout(new java.awt.BorderLayout());

        pnlTitles.setOpaque(false);
        pnlTitles.setLayout(new javax.swing.BoxLayout(pnlTitles, javax.swing.BoxLayout.Y_AXIS));

        lblTitle.setFont(new java.awt.Font("Segoe UI", 1, 20)); // NOI18N
        lblTitle.setForeground(new java.awt.Color(30, 43, 60));
        lblTitle.setText("Alertas del sistema");
        pnlTitles.add(lblTitle);

        lblDescription.setForeground(new java.awt.Color(96, 106, 120));
        lblDescription.setText("Avisos de emergencias, inventario bajo y novedades registradas por el personal.");
        pnlTitles.add(lblDescription);

        pnlHeader.add(pnlTitles, java.awt.BorderLayout.LINE_START);

        pnlRecordCountHolder.setOpaque(false);
        pnlRecordCountHolder.setLayout(new java.awt.BorderLayout());

        lblRecordCount.setBackground(new java.awt.Color(236, 239, 243));
        lblRecordCount.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        lblRecordCount.setForeground(new java.awt.Color(30, 43, 60));
        lblRecordCount.setText("0 registros");
        lblRecordCount.setBorder(javax.swing.BorderFactory.createEmptyBorder(4, 10, 4, 10));
        lblRecordCount.setOpaque(true);
        lblRecordCount.setVisible(false);
        pnlRecordCountHolder.add(lblRecordCount, java.awt.BorderLayout.PAGE_END);

        pnlHeader.add(pnlRecordCountHolder, java.awt.BorderLayout.LINE_END);

        add(pnlHeader, java.awt.BorderLayout.PAGE_START);

        pnlAlertsCard.setBackground(new java.awt.Color(255, 255, 255));
        pnlAlertsCard.setBorder(javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(221, 225, 230)), javax.swing.BorderFactory.createEmptyBorder(12, 14, 12, 14)));
        pnlAlertsCard.setLayout(new java.awt.BorderLayout(0, 8));

        pnlAlertsToolbar.setOpaque(false);
        pnlAlertsToolbar.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 6, 0));

        lblState.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblState.setForeground(new java.awt.Color(96, 106, 120));
        lblState.setText("Estado:");
        pnlAlertsToolbar.add(lblState);

        cmbState.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Pendientes", "Atendidas", "Todas" }));
        cmbState.addActionListener(this::cmbStateActionPerformed);
        pnlAlertsToolbar.add(cmbState);

        lblSource.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblSource.setForeground(new java.awt.Color(96, 106, 120));
        lblSource.setText("  Origen:");
        pnlAlertsToolbar.add(lblSource);

        cmbSource.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Todos los orígenes", "Inventario", "Órdenes", "Manual" }));
        cmbSource.addActionListener(this::cmbSourceActionPerformed);
        pnlAlertsToolbar.add(cmbSource);

        btnResolve.setBackground(new java.awt.Color(78, 122, 98));
        btnResolve.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        btnResolve.setForeground(new java.awt.Color(255, 255, 255));
        btnResolve.setText("Marcar como atendida");
        btnResolve.setBorder(javax.swing.BorderFactory.createEmptyBorder(7, 14, 7, 14));
        btnResolve.setBorderPainted(false);
        btnResolve.setContentAreaFilled(false);
        btnResolve.setFocusPainted(false);
        btnResolve.setOpaque(true);
        btnResolve.addActionListener(this::btnResolveActionPerformed);
        pnlAlertsToolbar.add(btnResolve);

        pnlAlertsCard.add(pnlAlertsToolbar, java.awt.BorderLayout.PAGE_START);

        scrAlerts.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(221, 225, 230)));

        tblAlerts.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "ID", "Fecha", "Severidad", "Mensaje", "Origen", "Estado", "Atendida por"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false, false, false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        scrAlerts.setViewportView(tblAlerts);

        pnlAlertsCard.add(scrAlerts, java.awt.BorderLayout.CENTER);

        pnlNewAlert.setOpaque(false);
        pnlNewAlert.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 6, 0));

        lblNewAlert.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblNewAlert.setForeground(new java.awt.Color(96, 106, 120));
        lblNewAlert.setText("Nueva alerta:");
        pnlNewAlert.add(lblNewAlert);

        txtMessage.setColumns(30);
        txtMessage.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        txtMessage.setForeground(new java.awt.Color(43, 47, 54));
        txtMessage.setBorder(javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(221, 225, 230)), javax.swing.BorderFactory.createEmptyBorder(5, 8, 5, 8)));
        pnlNewAlert.add(txtMessage);

        lblSeverity.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblSeverity.setForeground(new java.awt.Color(96, 106, 120));
        lblSeverity.setText("Severidad:");
        pnlNewAlert.add(lblSeverity);
        pnlNewAlert.add(cmbSeverity);

        btnCreateAlert.setBackground(new java.awt.Color(74, 103, 133));
        btnCreateAlert.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        btnCreateAlert.setForeground(new java.awt.Color(255, 255, 255));
        btnCreateAlert.setText("Registrar alerta");
        btnCreateAlert.setBorder(javax.swing.BorderFactory.createEmptyBorder(7, 14, 7, 14));
        btnCreateAlert.setBorderPainted(false);
        btnCreateAlert.setContentAreaFilled(false);
        btnCreateAlert.setFocusPainted(false);
        btnCreateAlert.setOpaque(true);
        btnCreateAlert.addActionListener(this::btnCreateAlertActionPerformed);
        pnlNewAlert.add(btnCreateAlert);

        pnlAlertsCard.add(pnlNewAlert, java.awt.BorderLayout.PAGE_END);

        add(pnlAlertsCard, java.awt.BorderLayout.CENTER);
    }// </editor-fold>//GEN-END:initComponents

    private void cmbStateActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_cmbStateActionPerformed
        refreshData();
    }//GEN-LAST:event_cmbStateActionPerformed

    private void cmbSourceActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_cmbSourceActionPerformed
        refreshData();
    }//GEN-LAST:event_cmbSourceActionPerformed

    private void btnResolveActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnResolveActionPerformed
        resolveAlert();
    }//GEN-LAST:event_btnResolveActionPerformed

    private void btnCreateAlertActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnCreateAlertActionPerformed
        createAlert();
    }//GEN-LAST:event_btnCreateAlertActionPerformed

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnCreateAlert;
    private javax.swing.JButton btnResolve;
    private javax.swing.JComboBox<ComboItem> cmbSeverity;
    private javax.swing.JComboBox<String> cmbSource;
    private javax.swing.JComboBox<String> cmbState;
    private javax.swing.JLabel lblDescription;
    private javax.swing.JLabel lblNewAlert;
    private javax.swing.JLabel lblRecordCount;
    private javax.swing.JLabel lblSeverity;
    private javax.swing.JLabel lblSource;
    private javax.swing.JLabel lblState;
    private javax.swing.JLabel lblTitle;
    private javax.swing.JPanel pnlAlertsCard;
    private javax.swing.JPanel pnlAlertsToolbar;
    private javax.swing.JPanel pnlHeader;
    private javax.swing.JPanel pnlNewAlert;
    private javax.swing.JPanel pnlRecordCountHolder;
    private javax.swing.JPanel pnlTitles;
    private javax.swing.JScrollPane scrAlerts;
    private javax.swing.JTable tblAlerts;
    private javax.swing.JTextField txtMessage;
    // End of variables declaration//GEN-END:variables
}
