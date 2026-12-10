package ec.edu.espe.electromechanicalmaintenancemanagementsystem.view;

import ec.edu.espe.electromechanicalmaintenancemanagementsystem.controller.*;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.*;
import java.util.Map;
import javax.swing.table.DefaultTableModel;

/**
 * Status of the connection with MongoDB Atlas (no user names or passwords are shown).
 * <p>
 * Screen designed with the NetBeans GUI builder (FrmConnectionStatus.form). Every button only calls its
 * method; the logic of the module is in the methods of this class and in the controller.
 *
 * @author Nacimba Mateo, Group5, @ESPE
 */
public class FrmConnectionStatus extends ModuleForm {

    private final ConnectionController controller;
    private DefaultTableModel model;

    public FrmConnectionStatus(AppContext context) {
        super(context);
        this.controller = new ConnectionController(context);
        initComponents();
        configureComponents();
    }

    /** Style and data that the designer cannot express (hover colours, cluster name). */
    private void configureComponents() {
        UiKit.styleButton(btnTestConnection, UiKit.Kind.SEARCH);
        UiKit.styleButton(btnReloadData, UiKit.Kind.PRIMARY);
        model = UiKit.prepareTable(tblCollections);
        lblClusterValue.setText(controller.clusterHost());
        lblDatabaseValue.setText(controller.databaseName());
        lblConfigurationValue.setText("Variable de entorno " + MongoConnection.ENVIRONMENT_VARIABLE);
    }

    @Override
    public void onShow() {
        testConnection();
    }

    @Override
    public void refreshData() {
        // the information is read on demand with "Probar conexión"
    }

    private void testConnection() {
        lblStatusValue.setText("Verificando...");
        lblStatusValue.setForeground(Theme.TEXT_MUTED);
        BackgroundTask.run(this, "Verificando conexión con MongoDB Atlas...", () -> {
            long latency = controller.ping();
            return new Object[]{latency, controller.countDocuments()};
        }, this::showConnectionResult, () -> {
            lblStatusValue.setText("Sin conexión");
            lblStatusValue.setForeground(Theme.RED);
        });
    }

    private void showConnectionResult(Object[] result) {
        lblStatusValue.setText("Conectado");
        lblStatusValue.setForeground(Theme.GREEN);
        lblLatencyValue.setText(result[0] + " ms");
        lblCheckedValue.setText(java.time.LocalTime.now().withNano(0).toString());
        model.setRowCount(0);
        @SuppressWarnings("unchecked")
        Map<String, Long> counts = (Map<String, Long>) result[1];
        for (Map.Entry<String, Long> entry : counts.entrySet()) {
            model.addRow(new Object[]{entry.getKey(), entry.getValue()});
        }
        showRecordCount(lblRecordCount, model.getRowCount());
    }

    private void reloadData() {
        runTask("Recargando datos desde MongoDB Atlas...", () -> {
            controller.reloadData();
            return null;
        }, ignored -> {
            context.fireDataChanged();
            info("Datos recargados desde MongoDB Atlas.");
        });
    }

    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        java.awt.GridBagConstraints gridBagConstraints;

        pnlHeader = new javax.swing.JPanel();
        pnlTitles = new javax.swing.JPanel();
        lblTitle = new javax.swing.JLabel();
        lblDescription = new javax.swing.JLabel();
        pnlRecordCountHolder = new javax.swing.JPanel();
        lblRecordCount = new javax.swing.JLabel();
        pnlBody = new javax.swing.JPanel();
        pnlConnectionCard = new javax.swing.JPanel();
        lblConnection = new javax.swing.JLabel();
        pnlConnectionInfo = new javax.swing.JPanel();
        lblStatus = new javax.swing.JLabel();
        lblStatusValue = new javax.swing.JLabel();
        lblCluster = new javax.swing.JLabel();
        lblClusterValue = new javax.swing.JLabel();
        lblDatabase = new javax.swing.JLabel();
        lblDatabaseValue = new javax.swing.JLabel();
        lblConfiguration = new javax.swing.JLabel();
        lblConfigurationValue = new javax.swing.JLabel();
        lblLatency = new javax.swing.JLabel();
        lblLatencyValue = new javax.swing.JLabel();
        lblChecked = new javax.swing.JLabel();
        lblCheckedValue = new javax.swing.JLabel();
        pnlConnectionButtons = new javax.swing.JPanel();
        btnTestConnection = new javax.swing.JButton();
        btnReloadData = new javax.swing.JButton();
        lblConnectionInfoFiller = new javax.swing.JLabel();
        pnlCollectionsCard = new javax.swing.JPanel();
        lblCollections = new javax.swing.JLabel();
        scrCollections = new javax.swing.JScrollPane();
        tblCollections = new javax.swing.JTable();

        setBackground(new java.awt.Color(243, 245, 248));
        setBorder(javax.swing.BorderFactory.createEmptyBorder(14, 18, 14, 18));
        setLayout(new java.awt.BorderLayout(0, 12));
        pnlHeader.setOpaque(false);
        pnlHeader.setLayout(new java.awt.BorderLayout());
        pnlTitles.setOpaque(false);
        pnlTitles.setLayout(new javax.swing.BoxLayout(pnlTitles, javax.swing.BoxLayout.Y_AXIS));
        lblTitle.setFont(new java.awt.Font("Segoe UI", 1, 20));
        lblTitle.setForeground(new java.awt.Color(15, 31, 54));
        lblTitle.setText("Estado de conexión a MongoDB Atlas");
        pnlTitles.add(lblTitle);
        lblDescription.setFont(new java.awt.Font("Segoe UI", 0, 12));
        lblDescription.setForeground(new java.awt.Color(91, 103, 120));
        lblDescription.setText("Verificación de la conexión compartida y del contenido de las colecciones.");
        pnlTitles.add(lblDescription);
        pnlHeader.add(pnlTitles, java.awt.BorderLayout.LINE_START);

        pnlRecordCountHolder.setOpaque(false);
        pnlRecordCountHolder.setLayout(new java.awt.BorderLayout());
        lblRecordCount.setBackground(new java.awt.Color(232, 237, 244));
        lblRecordCount.setFont(new java.awt.Font("Segoe UI", 1, 13));
        lblRecordCount.setForeground(new java.awt.Color(15, 31, 54));
        lblRecordCount.setText("0 registros");
        lblRecordCount.setBorder(javax.swing.BorderFactory.createEmptyBorder(4, 10, 4, 10));
        lblRecordCount.setOpaque(true);
        lblRecordCount.setVisible(false);
        pnlRecordCountHolder.add(lblRecordCount, java.awt.BorderLayout.PAGE_END);
        pnlHeader.add(pnlRecordCountHolder, java.awt.BorderLayout.LINE_END);

        add(pnlHeader, java.awt.BorderLayout.PAGE_START);

        pnlBody.setOpaque(false);
        pnlBody.setLayout(new java.awt.GridLayout(1, 2, 12, 0));
        pnlConnectionCard.setBackground(new java.awt.Color(255, 255, 255));
        pnlConnectionCard.setBorder(javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(220, 226, 234)), javax.swing.BorderFactory.createEmptyBorder(12, 14, 12, 14)));
        pnlConnectionCard.setLayout(new java.awt.BorderLayout(0, 8));
        lblConnection.setFont(new java.awt.Font("Segoe UI", 1, 14));
        lblConnection.setForeground(new java.awt.Color(15, 31, 54));
        lblConnection.setText("Conexión");
        lblConnection.setBorder(javax.swing.BorderFactory.createEmptyBorder(0, 0, 6, 0));
        pnlConnectionCard.add(lblConnection, java.awt.BorderLayout.PAGE_START);
        pnlConnectionInfo.setOpaque(false);
        pnlConnectionInfo.setLayout(new java.awt.GridBagLayout());
        lblStatus.setFont(new java.awt.Font("Segoe UI", 0, 13));
        lblStatus.setForeground(new java.awt.Color(91, 103, 120));
        lblStatus.setText("Estado:");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 4, 10);
        pnlConnectionInfo.add(lblStatus, gridBagConstraints);
        lblStatusValue.setFont(new java.awt.Font("Segoe UI", 1, 14));
        lblStatusValue.setText("Sin verificar");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 4, 0);
        pnlConnectionInfo.add(lblStatusValue, gridBagConstraints);
        lblCluster.setFont(new java.awt.Font("Segoe UI", 0, 13));
        lblCluster.setForeground(new java.awt.Color(91, 103, 120));
        lblCluster.setText("Clúster:");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 4, 10);
        pnlConnectionInfo.add(lblCluster, gridBagConstraints);
        lblClusterValue.setFont(new java.awt.Font("Segoe UI", 0, 13));
        lblClusterValue.setForeground(new java.awt.Color(91, 103, 120));
        lblClusterValue.setText("-");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 4, 0);
        pnlConnectionInfo.add(lblClusterValue, gridBagConstraints);
        lblDatabase.setFont(new java.awt.Font("Segoe UI", 0, 13));
        lblDatabase.setForeground(new java.awt.Color(91, 103, 120));
        lblDatabase.setText("Base de datos:");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 2;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 4, 10);
        pnlConnectionInfo.add(lblDatabase, gridBagConstraints);
        lblDatabaseValue.setFont(new java.awt.Font("Segoe UI", 0, 13));
        lblDatabaseValue.setForeground(new java.awt.Color(91, 103, 120));
        lblDatabaseValue.setText("maintenance_db");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 2;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 4, 0);
        pnlConnectionInfo.add(lblDatabaseValue, gridBagConstraints);
        lblConfiguration.setFont(new java.awt.Font("Segoe UI", 0, 13));
        lblConfiguration.setForeground(new java.awt.Color(91, 103, 120));
        lblConfiguration.setText("Configuración:");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 3;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 4, 10);
        pnlConnectionInfo.add(lblConfiguration, gridBagConstraints);
        lblConfigurationValue.setFont(new java.awt.Font("Segoe UI", 0, 13));
        lblConfigurationValue.setForeground(new java.awt.Color(91, 103, 120));
        lblConfigurationValue.setText("Variable de entorno MONGODB_URI");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 3;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 4, 0);
        pnlConnectionInfo.add(lblConfigurationValue, gridBagConstraints);
        lblLatency.setFont(new java.awt.Font("Segoe UI", 0, 13));
        lblLatency.setForeground(new java.awt.Color(91, 103, 120));
        lblLatency.setText("Tiempo de respuesta:");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 4;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 4, 10);
        pnlConnectionInfo.add(lblLatency, gridBagConstraints);
        lblLatencyValue.setFont(new java.awt.Font("Segoe UI", 0, 13));
        lblLatencyValue.setForeground(new java.awt.Color(91, 103, 120));
        lblLatencyValue.setText("-");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 4;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 4, 0);
        pnlConnectionInfo.add(lblLatencyValue, gridBagConstraints);
        lblChecked.setFont(new java.awt.Font("Segoe UI", 0, 13));
        lblChecked.setForeground(new java.awt.Color(91, 103, 120));
        lblChecked.setText("Última verificación:");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 5;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 4, 10);
        pnlConnectionInfo.add(lblChecked, gridBagConstraints);
        lblCheckedValue.setFont(new java.awt.Font("Segoe UI", 0, 13));
        lblCheckedValue.setForeground(new java.awt.Color(91, 103, 120));
        lblCheckedValue.setText("-");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 5;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 4, 0);
        pnlConnectionInfo.add(lblCheckedValue, gridBagConstraints);
        pnlConnectionButtons.setOpaque(false);
        pnlConnectionButtons.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 6, 0));
        btnTestConnection.setBackground(new java.awt.Color(31, 95, 174));
        btnTestConnection.setFont(new java.awt.Font("Segoe UI", 1, 13));
        btnTestConnection.setForeground(new java.awt.Color(255, 255, 255));
        btnTestConnection.setText("Probar conexión");
        btnTestConnection.setBorder(javax.swing.BorderFactory.createEmptyBorder(7, 14, 7, 14));
        btnTestConnection.setBorderPainted(false);
        btnTestConnection.setContentAreaFilled(false);
        btnTestConnection.setFocusPainted(false);
        btnTestConnection.setOpaque(true);
        btnTestConnection.addActionListener(this::btnTestConnectionActionPerformed);
        pnlConnectionButtons.add(btnTestConnection);
        btnReloadData.setBackground(new java.awt.Color(27, 47, 77));
        btnReloadData.setFont(new java.awt.Font("Segoe UI", 1, 13));
        btnReloadData.setForeground(new java.awt.Color(255, 255, 255));
        btnReloadData.setText("Recargar datos desde Atlas");
        btnReloadData.setBorder(javax.swing.BorderFactory.createEmptyBorder(7, 14, 7, 14));
        btnReloadData.setBorderPainted(false);
        btnReloadData.setContentAreaFilled(false);
        btnReloadData.setFocusPainted(false);
        btnReloadData.setOpaque(true);
        btnReloadData.addActionListener(this::btnReloadDataActionPerformed);
        pnlConnectionButtons.add(btnReloadData);
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 6;
        gridBagConstraints.gridwidth = 2;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(6, 0, 4, 0);
        pnlConnectionInfo.add(pnlConnectionButtons, gridBagConstraints);

        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 7;
        gridBagConstraints.weighty = 1.0;
        pnlConnectionInfo.add(lblConnectionInfoFiller, gridBagConstraints);
        pnlConnectionCard.add(pnlConnectionInfo, java.awt.BorderLayout.CENTER);

        pnlBody.add(pnlConnectionCard);

        pnlCollectionsCard.setBackground(new java.awt.Color(255, 255, 255));
        pnlCollectionsCard.setBorder(javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(220, 226, 234)), javax.swing.BorderFactory.createEmptyBorder(12, 14, 12, 14)));
        pnlCollectionsCard.setLayout(new java.awt.BorderLayout(0, 8));
        lblCollections.setFont(new java.awt.Font("Segoe UI", 1, 14));
        lblCollections.setForeground(new java.awt.Color(15, 31, 54));
        lblCollections.setText("Colecciones de maintenance_db");
        lblCollections.setBorder(javax.swing.BorderFactory.createEmptyBorder(0, 0, 6, 0));
        pnlCollectionsCard.add(lblCollections, java.awt.BorderLayout.PAGE_START);
        scrCollections.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(220, 226, 234)));
        tblCollections.setModel(new javax.swing.table.DefaultTableModel(
                    new Object [][] {
                
                    },
                    new String [] {
                        "Colección", "Documentos"
                    }
                ) {
                    boolean[] canEdit = new boolean [] {
                        false, false
                    };
                
                    public boolean isCellEditable(int rowIndex, int columnIndex) {
                        return canEdit [columnIndex];
                    }
                });
        scrCollections.setViewportView(tblCollections);
        pnlCollectionsCard.add(scrCollections, java.awt.BorderLayout.CENTER);

        pnlBody.add(pnlCollectionsCard);

        add(pnlBody, java.awt.BorderLayout.CENTER);
    }// </editor-fold>//GEN-END:initComponents

    private void btnTestConnectionActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnTestConnectionActionPerformed
        testConnection();
    }//GEN-LAST:event_btnTestConnectionActionPerformed

    private void btnReloadDataActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnReloadDataActionPerformed
        reloadData();
    }//GEN-LAST:event_btnReloadDataActionPerformed

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnReloadData;
    private javax.swing.JButton btnTestConnection;
    private javax.swing.JLabel lblChecked;
    private javax.swing.JLabel lblCheckedValue;
    private javax.swing.JLabel lblCluster;
    private javax.swing.JLabel lblClusterValue;
    private javax.swing.JLabel lblCollections;
    private javax.swing.JLabel lblConfiguration;
    private javax.swing.JLabel lblConfigurationValue;
    private javax.swing.JLabel lblConnection;
    private javax.swing.JLabel lblConnectionInfoFiller;
    private javax.swing.JLabel lblDatabase;
    private javax.swing.JLabel lblDatabaseValue;
    private javax.swing.JLabel lblDescription;
    private javax.swing.JLabel lblLatency;
    private javax.swing.JLabel lblLatencyValue;
    private javax.swing.JLabel lblRecordCount;
    private javax.swing.JLabel lblStatus;
    private javax.swing.JLabel lblStatusValue;
    private javax.swing.JLabel lblTitle;
    private javax.swing.JPanel pnlBody;
    private javax.swing.JPanel pnlCollectionsCard;
    private javax.swing.JPanel pnlConnectionButtons;
    private javax.swing.JPanel pnlConnectionCard;
    private javax.swing.JPanel pnlConnectionInfo;
    private javax.swing.JPanel pnlHeader;
    private javax.swing.JPanel pnlRecordCountHolder;
    private javax.swing.JPanel pnlTitles;
    private javax.swing.JScrollPane scrCollections;
    private javax.swing.JTable tblCollections;
    // End of variables declaration//GEN-END:variables
}
