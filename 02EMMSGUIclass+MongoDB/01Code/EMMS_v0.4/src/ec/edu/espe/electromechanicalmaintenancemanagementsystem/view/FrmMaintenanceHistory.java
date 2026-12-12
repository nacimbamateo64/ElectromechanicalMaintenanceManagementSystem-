package ec.edu.espe.electromechanicalmaintenancemanagementsystem.view;

import ec.edu.espe.electromechanicalmaintenancemanagementsystem.controller.*;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.*;
import java.util.List;
import java.util.regex.Pattern;
import javax.swing.RowFilter;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;

/**
 * Read-only maintenance history: every completed order leaves a record here.
 * <p>
 * Screen designed with the NetBeans GUI builder (FrmMaintenanceHistory.form). Every button only calls its
 * method; the logic of the module is in the methods of this class and in the controller.
 *
 * @author Nacimba Mateo, Group5, @ESPE
 */
public class FrmMaintenanceHistory extends ModuleForm {

    private final HistoryController controller;
    private DefaultTableModel model;

    public FrmMaintenanceHistory(AppContext context) {
        super(context);
        this.controller = new HistoryController(context);
        initComponents();
        configureComponents();
    }

    /** Style and behaviour that the designer cannot express (hover colours, renderers, listeners). */
    private void configureComponents() {
        UiKit.styleButton(btnClearFilters, UiKit.Kind.NEUTRAL);
        model = UiKit.prepareTable(tblHistory);
        UiKit.setWidths(tblHistory, 45, 90, 170, 110, 140, 60, 420);
        txtSearch.getDocument().addDocumentListener(SimpleDocumentListener.of(this::applyFilters));
        tblHistory.getSelectionModel().addListSelectionListener(event -> showSelectedDetail());
    }

    @Override
    public void refreshData() {
        model.setRowCount(0);
        for (MaintenanceHistory history : controller.getAll()) {
            model.addRow(new Object[]{history.getHistoryId(), history.getMaintenanceDate(), controller.equipmentNameOf(history),
                history.getMaintenanceType(), controller.technicianNameOf(history),
                history.getWorkOrderId() > 0 ? "#" + history.getWorkOrderId() : "-", history.getDescription()});
        }
        applyFilters();
    }

    /** Text search in every column plus the type filter. */
    private void applyFilters() {
        @SuppressWarnings("unchecked")
        TableRowSorter<DefaultTableModel> sorter = (TableRowSorter<DefaultTableModel>) tblHistory.getRowSorter();
        List<RowFilter<Object, Object>> filters = new java.util.ArrayList<>();
        if (!txtSearch.getText().isBlank()) {
            filters.add(RowFilter.regexFilter("(?i)" + Pattern.quote(txtSearch.getText().trim())));
        }
        if (cmbType.getSelectedIndex() > 0) {
            filters.add(RowFilter.regexFilter("(?i)^" + Pattern.quote(String.valueOf(cmbType.getSelectedItem())) + "$", 3));
        }
        sorter.setRowFilter(filters.isEmpty() ? null : RowFilter.andFilter(filters));
        showRecordCount(lblRecordCount, tblHistory.getRowCount());
    }

    private void clearFilters() {
        txtSearch.setText("");
        cmbType.setSelectedIndex(0);
    }

    private void showSelectedDetail() {
        int row = tblHistory.getSelectedRow();
        txaDetail.setText(row < 0 ? "" : String.valueOf(model.getValueAt(tblHistory.convertRowIndexToModel(row), 6)));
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
        pnlHistoryCard = new javax.swing.JPanel();
        pnlHistoryToolbar = new javax.swing.JPanel();
        lblSearch = new javax.swing.JLabel();
        txtSearch = new javax.swing.JTextField();
        lblType = new javax.swing.JLabel();
        cmbType = new javax.swing.JComboBox<>();
        btnClearFilters = new javax.swing.JButton();
        scrHistory = new javax.swing.JScrollPane();
        tblHistory = new javax.swing.JTable();
        scrDetail = new javax.swing.JScrollPane();
        txaDetail = new javax.swing.JTextArea();

        setBackground(new java.awt.Color(243, 245, 248));
        setBorder(javax.swing.BorderFactory.createEmptyBorder(14, 18, 14, 18));
        setLayout(new java.awt.BorderLayout(0, 12));

        pnlHeader.setOpaque(false);
        pnlHeader.setLayout(new java.awt.BorderLayout());

        pnlTitles.setOpaque(false);
        pnlTitles.setLayout(new javax.swing.BoxLayout(pnlTitles, javax.swing.BoxLayout.Y_AXIS));

        lblTitle.setFont(new java.awt.Font("Segoe UI", 1, 20)); // NOI18N
        lblTitle.setForeground(new java.awt.Color(15, 31, 54));
        lblTitle.setText("Historial de mantenimiento");
        pnlTitles.add(lblTitle);

        lblDescription.setForeground(new java.awt.Color(91, 103, 120));
        lblDescription.setText("Registro histórico de solo lectura. Las órdenes cerradas conservan su historial.");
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

        pnlHistoryCard.setBackground(new java.awt.Color(255, 255, 255));
        pnlHistoryCard.setBorder(javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(220, 226, 234)), javax.swing.BorderFactory.createEmptyBorder(12, 14, 12, 14)));
        pnlHistoryCard.setLayout(new java.awt.BorderLayout(0, 8));

        pnlHistoryToolbar.setOpaque(false);
        pnlHistoryToolbar.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 6, 0));

        lblSearch.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblSearch.setForeground(new java.awt.Color(91, 103, 120));
        lblSearch.setText("Buscar:");
        pnlHistoryToolbar.add(lblSearch);

        txtSearch.setColumns(20);
        txtSearch.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        txtSearch.setForeground(new java.awt.Color(31, 41, 55));
        txtSearch.setBorder(javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(220, 226, 234)), javax.swing.BorderFactory.createEmptyBorder(5, 8, 5, 8)));
        txtSearch.addActionListener(this::txtSearchActionPerformed);
        pnlHistoryToolbar.add(txtSearch);

        lblType.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblType.setForeground(new java.awt.Color(91, 103, 120));
        lblType.setText("  Tipo:");
        pnlHistoryToolbar.add(lblType);

        cmbType.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Todos", "Preventivo", "Correctivo", "Diagnóstico", "Emergencia", "Preventive", "Corrective" }));
        cmbType.addActionListener(this::cmbTypeActionPerformed);
        pnlHistoryToolbar.add(cmbType);

        btnClearFilters.setBackground(new java.awt.Color(102, 112, 133));
        btnClearFilters.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        btnClearFilters.setForeground(new java.awt.Color(255, 255, 255));
        btnClearFilters.setText("Limpiar filtros");
        btnClearFilters.setBorder(javax.swing.BorderFactory.createEmptyBorder(7, 14, 7, 14));
        btnClearFilters.setBorderPainted(false);
        btnClearFilters.setContentAreaFilled(false);
        btnClearFilters.setFocusPainted(false);
        btnClearFilters.setOpaque(true);
        btnClearFilters.addActionListener(this::btnClearFiltersActionPerformed);
        pnlHistoryToolbar.add(btnClearFilters);

        pnlHistoryCard.add(pnlHistoryToolbar, java.awt.BorderLayout.PAGE_START);

        scrHistory.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(220, 226, 234)));

        tblHistory.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "ID", "Fecha", "Equipo", "Tipo", "Técnico", "Orden", "Detalle"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false, false, false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        scrHistory.setViewportView(tblHistory);

        pnlHistoryCard.add(scrHistory, java.awt.BorderLayout.CENTER);

        scrDetail.setBorder(javax.swing.BorderFactory.createTitledBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(220, 226, 234)), "Detalle del registro"));

        txaDetail.setColumns(40);
        txaDetail.setEditable(false);
        txaDetail.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        txaDetail.setLineWrap(true);
        txaDetail.setRows(4);
        txaDetail.setWrapStyleWord(true);
        scrDetail.setViewportView(txaDetail);

        pnlHistoryCard.add(scrDetail, java.awt.BorderLayout.PAGE_END);

        add(pnlHistoryCard, java.awt.BorderLayout.CENTER);
    }// </editor-fold>//GEN-END:initComponents

    private void txtSearchActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_txtSearchActionPerformed
        applyFilters();
    }//GEN-LAST:event_txtSearchActionPerformed

    private void cmbTypeActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_cmbTypeActionPerformed
        applyFilters();
    }//GEN-LAST:event_cmbTypeActionPerformed

    private void btnClearFiltersActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnClearFiltersActionPerformed
        clearFilters();
    }//GEN-LAST:event_btnClearFiltersActionPerformed

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnClearFilters;
    private javax.swing.JComboBox<String> cmbType;
    private javax.swing.JLabel lblDescription;
    private javax.swing.JLabel lblRecordCount;
    private javax.swing.JLabel lblSearch;
    private javax.swing.JLabel lblTitle;
    private javax.swing.JLabel lblType;
    private javax.swing.JPanel pnlHeader;
    private javax.swing.JPanel pnlHistoryCard;
    private javax.swing.JPanel pnlHistoryToolbar;
    private javax.swing.JPanel pnlRecordCountHolder;
    private javax.swing.JPanel pnlTitles;
    private javax.swing.JScrollPane scrDetail;
    private javax.swing.JScrollPane scrHistory;
    private javax.swing.JTable tblHistory;
    private javax.swing.JTextArea txaDetail;
    private javax.swing.JTextField txtSearch;
    // End of variables declaration//GEN-END:variables
}
