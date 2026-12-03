/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/GUIForms/JPanel.java to edit this template
 */
package ec.edu.espe.electromechanicalmaintenancemanagementsystem.view;

import ec.edu.espe.electromechanicalmaintenancemanagementsystem.controller.ReportController;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.PersistenceStore;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.Report;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.SystemState;
import java.io.File;
import java.io.IOException;
import java.util.List;
import javax.swing.JFileChooser;
import javax.swing.JOptionPane;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;
/**
 *
 * @author Nacimba Mateo, Group5, @ESPE
 */
public class PnlReports extends javax.swing.JPanel {

    private SystemState state;
    private PersistenceStore dataStore;
    private ReportController controller;
    private DefaultTableModel tableModel;
    private List<Report> shown = new java.util.ArrayList<>();

    public PnlReports(SystemState state, PersistenceStore dataStore) {
        initComponents();
        controller = new ReportController(state, dataStore);
        setupTable();
        applyTheme();
        cmbType.setSelectedIndex(-1);
        loadTable(controller.getAllReports());
    }

private void applyTheme() {
        setBackground(Theme.NAVY);
        for (java.awt.Component c : getComponents()) {
            if (c instanceof javax.swing.JLabel) {
                c.setForeground(Theme.WHITE);
            }
        }

        styleCombo(cmbType);
        styleCombo(cmbFormat);
        styleField(txtFrom);
        styleField(txtTo);
        styleField(txtSearch);

        stylePrimaryButton(btnCreate);
        stylePrimaryButton(btnSearch);
        styleSecondaryButton(btnUpdate);
        styleSecondaryButton(btnClear);
        styleSecondaryButton(btnShowAll);
        styleDangerButton(btnDelete);

        styleTable();
    }

    private void styleCombo(javax.swing.JComboBox<?> combo) {
        combo.setBackground(Theme.NAVY_LIGHT);
        combo.setForeground(Theme.WHITE);
    }

    private void styleField(javax.swing.JTextField field) {
        field.setBackground(Theme.NAVY_LIGHT);
        field.setForeground(Theme.WHITE);
        field.setCaretColor(Theme.ORANGE);
        field.setBorder(javax.swing.BorderFactory.createCompoundBorder(
                javax.swing.BorderFactory.createLineBorder(Theme.MUTED, 1),
                javax.swing.BorderFactory.createEmptyBorder(4, 8, 4, 8)));
    }

    private void stylePrimaryButton(javax.swing.JButton button) {
        button.setBackground(Theme.ORANGE);
        button.setForeground(Theme.NAVY);
        styleButtonBase(button);
    }

    private void styleSecondaryButton(javax.swing.JButton button) {
        button.setBackground(Theme.NAVY_LIGHT);
        button.setForeground(Theme.WHITE);
        styleButtonBase(button);
    }

    private void styleDangerButton(javax.swing.JButton button) {
        button.setBackground(new java.awt.Color(0xC0392B));
        button.setForeground(Theme.WHITE);
        styleButtonBase(button);
    }

    private void styleButtonBase(javax.swing.JButton button) {
        button.setFocusPainted(false);
        button.setBorderPainted(false);
        button.setContentAreaFilled(false);
        button.setOpaque(true);
        button.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
    }

    private void styleTable() {
        tblReports.setBackground(Theme.NAVY);
        tblReports.setForeground(Theme.WHITE);
        tblReports.setGridColor(Theme.NAVY_LIGHT);
        tblReports.setRowHeight(28);
        tblReports.setShowVerticalLines(false);
        tblReports.setFillsViewportHeight(true);
        tblReports.setSelectionBackground(Theme.ORANGE);
        tblReports.setSelectionForeground(Theme.NAVY);

        jScrollPane2.getViewport().setBackground(Theme.NAVY);
        jScrollPane2.setBorder(javax.swing.BorderFactory.createLineBorder(Theme.NAVY_LIGHT));

        javax.swing.table.DefaultTableCellRenderer headerRenderer = new javax.swing.table.DefaultTableCellRenderer();
        headerRenderer.setBackground(Theme.NAVY_LIGHT);
        headerRenderer.setForeground(Theme.ORANGE);
        headerRenderer.setFont(headerRenderer.getFont().deriveFont(java.awt.Font.BOLD));
        headerRenderer.setBorder(javax.swing.BorderFactory.createEmptyBorder(6, 8, 6, 8));
        javax.swing.table.JTableHeader header = tblReports.getTableHeader();
        header.setDefaultRenderer(headerRenderer);
        header.setReorderingAllowed(false);

        tblReports.setDefaultRenderer(Object.class, new javax.swing.table.DefaultTableCellRenderer() {
            @Override
            public java.awt.Component getTableCellRendererComponent(JTable table, Object value,
                    boolean isSelected, boolean hasFocus, int row, int column) {
                super.getTableCellRendererComponent(table, value, isSelected, false, row, column);
                if (!isSelected) {
                    setBackground(row % 2 == 0 ? Theme.NAVY : Theme.NAVY_LIGHT);
                    setForeground(Theme.WHITE);
                }
                setBorder(javax.swing.BorderFactory.createEmptyBorder(0, 8, 0, 8));
                return this;
            }
        });
    }

    private void setupTable() {
        tableModel = new DefaultTableModel(new Object[]{"Reporte", "Periodo", "Registros", "Acción"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        tblReports.setModel(tableModel);
        tblReports.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tblReports.getSelectionModel().addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting()) {
                fillFormFromSelection();
            }
        });
    }

    private void loadTable(List<Report> reports) {
        shown = new java.util.ArrayList<>(reports);
        tableModel.setRowCount(0);
        for (Report report : shown) {
            tableModel.addRow(new Object[]{
                report.getReportType(),
                controller.periodOf(report),
                controller.isGenerated(report) ? (Object) controller.recordsOf(report) : "—",
                "Ver / Exportar"});
        }
    }

    private Report selectedReport() {
        int row = tblReports.getSelectedRow();
        return (row < 0 || row >= shown.size()) ? null : shown.get(row);
    }

   private void fillFormFromSelection() {
        Report report = selectedReport();
        if (report == null) {
            return;
        }
        cmbType.setSelectedItem(report.getReportType());
        txtFrom.setText(controller.fromOf(report));
        txtTo.setText(controller.toOf(report));
    }

    private void clearForm() {
        cmbType.setSelectedIndex(-1);
        txtFrom.setText("");
        txtTo.setText("");
        tblReports.clearSelection();
    }
    

    private void viewSelected() {
        Report report = selectedReport();
        if (report == null) {
            return;
        }
        ReportController.ReportData data = controller.dataFor(report);
        DefaultTableModel model = new DefaultTableModel(data.getHeader(), 0);
        for (String[] row : data.getRows()) {
            model.addRow(row);
        }
        JScrollPane sp = new JScrollPane(new JTable(model));
        sp.setPreferredSize(new java.awt.Dimension(700, 300));
        JOptionPane.showMessageDialog(this, sp, report.getReportType() + " — " + controller.periodOf(report),
                JOptionPane.PLAIN_MESSAGE);
    }

    private void exportSelected() {
        Report report = selectedReport();
        if (report == null) {
            return;
        }
        String format = String.valueOf(cmbFormat.getSelectedItem());
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new File("reporte_" + report.getReportId() + "." + format.toLowerCase()));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        try {
            controller.export(report, chooser.getSelectedFile().toPath(), format);
            JOptionPane.showMessageDialog(this, "Reporte exportado en:\n" + chooser.getSelectedFile().getAbsolutePath(),
                    "Exportación lista", JOptionPane.INFORMATION_MESSAGE);
        } catch (IOException exception) {
            JOptionPane.showMessageDialog(this, "No se pudo guardar el archivo: " + exception.getMessage(),
                    "Error al exportar", JOptionPane.ERROR_MESSAGE);
        }
    }
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        btnDelete = new javax.swing.JButton();
        btnClear = new javax.swing.JButton();
        jLabel4 = new javax.swing.JLabel();
        lblReporte = new javax.swing.JLabel();
        txtSearch = new javax.swing.JTextField();
        lblFrom = new javax.swing.JLabel();
        btnSearch = new javax.swing.JButton();
        lblTo = new javax.swing.JLabel();
        btnShowAll = new javax.swing.JButton();
        jScrollPane2 = new javax.swing.JScrollPane();
        tblReports = new javax.swing.JTable();
        btnCreate = new javax.swing.JButton();
        btnUpdate = new javax.swing.JButton();
        cmbType = new javax.swing.JComboBox<>();
        jLabel1 = new javax.swing.JLabel();
        cmbFormat = new javax.swing.JComboBox<>();
        txtFrom = new javax.swing.JTextField();
        txtTo = new javax.swing.JTextField();

        btnDelete.setText("Eliminar");
        btnDelete.addActionListener(this::btnDeleteActionPerformed);

        btnClear.setText("Limpiar");
        btnClear.addActionListener(this::btnClearActionPerformed);

        jLabel4.setText("Buscar:");

        lblReporte.setText("Tipo de reporte:");

        txtSearch.addActionListener(this::txtSearchActionPerformed);

        lblFrom.setText("Fceha incial:");

        btnSearch.setText("Buscar");
        btnSearch.addActionListener(this::btnSearchActionPerformed);

        lblTo.setText("Fecha final:");

        btnShowAll.setText("Mostrar todos");
        btnShowAll.addActionListener(this::btnShowAllActionPerformed);

        tblReports.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {
                {null, null, null, null, null},
                {null, null, null, null, null},
                {null, null, null, null, null},
                {null, null, null, null, null}
            },
            new String [] {
                "ID", "Nombre", "Contacto", "Dirección", "Equipos"
            }
        ));
        tblReports.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                tblReportsMouseClicked(evt);
            }
        });
        jScrollPane2.setViewportView(tblReports);

        btnCreate.setText("Crear");
        btnCreate.addActionListener(this::btnCreateActionPerformed);

        btnUpdate.setText("Actualizar");
        btnUpdate.addActionListener(this::btnUpdateActionPerformed);

        cmbType.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Órdenes de trabajo", "Mantenimiento", "Clientes" }));

        jLabel1.setText("Formato de exportación:");

        cmbFormat.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "CSV", "TXT" }));

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(this);
        this.setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addGap(100, 100, 100)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(jScrollPane2, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addContainerGap(145, Short.MAX_VALUE))
                    .addGroup(layout.createSequentialGroup()
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addGroup(layout.createSequentialGroup()
                                .addComponent(jLabel1)
                                .addGap(31, 31, 31)
                                .addComponent(cmbFormat, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                            .addGroup(layout.createSequentialGroup()
                                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                    .addComponent(lblFrom)
                                    .addComponent(lblTo, javax.swing.GroupLayout.PREFERRED_SIZE, 76, javax.swing.GroupLayout.PREFERRED_SIZE)
                                    .addComponent(lblReporte, javax.swing.GroupLayout.PREFERRED_SIZE, 130, javax.swing.GroupLayout.PREFERRED_SIZE))
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                                    .addComponent(cmbType, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                                    .addComponent(txtFrom)
                                    .addComponent(txtTo, javax.swing.GroupLayout.DEFAULT_SIZE, 257, Short.MAX_VALUE)))
                            .addGroup(layout.createSequentialGroup()
                                .addComponent(btnCreate)
                                .addGap(43, 43, 43)
                                .addComponent(btnUpdate)
                                .addGap(18, 18, 18)
                                .addComponent(btnDelete)
                                .addGap(18, 18, 18)
                                .addComponent(btnClear))
                            .addGroup(layout.createSequentialGroup()
                                .addComponent(jLabel4, javax.swing.GroupLayout.PREFERRED_SIZE, 49, javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addComponent(txtSearch, javax.swing.GroupLayout.PREFERRED_SIZE, 163, javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addComponent(btnSearch)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addComponent(btnShowAll)))
                        .addGap(0, 0, Short.MAX_VALUE))))
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addGap(65, 65, 65)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(lblReporte, javax.swing.GroupLayout.PREFERRED_SIZE, 28, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(cmbType, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(33, 33, 33)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(lblFrom, javax.swing.GroupLayout.PREFERRED_SIZE, 28, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(txtFrom, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(29, 29, 29)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(lblTo, javax.swing.GroupLayout.PREFERRED_SIZE, 35, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(txtTo, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel1)
                    .addComponent(cmbFormat, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, 53, Short.MAX_VALUE)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(btnCreate)
                    .addComponent(btnUpdate)
                    .addComponent(btnDelete)
                    .addComponent(btnClear))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel4, javax.swing.GroupLayout.PREFERRED_SIZE, 32, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(txtSearch, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnSearch)
                    .addComponent(btnShowAll))
                .addGap(36, 36, 36)
                .addComponent(jScrollPane2, javax.swing.GroupLayout.PREFERRED_SIZE, 235, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(25, 25, 25))
        );
    }// </editor-fold>//GEN-END:initComponents

    private void btnDeleteActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnDeleteActionPerformed
        // btnDeleteActionPerformed
Report report = selectedReport();
        if (report == null) {
            JOptionPane.showMessageDialog(this, "Seleccione un reporte de la tabla.",
                    "Aviso", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        int answer = JOptionPane.showConfirmDialog(this,
                "¿Eliminar el reporte seleccionado? Esta acción no se puede deshacer.",
                "Confirmar eliminación", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (answer != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            controller.deleteReport(report.getReportId());
            loadTable(controller.getAllReports());
            clearForm();
            JOptionPane.showMessageDialog(this, "Reporte eliminado.",
                    "Éxito", JOptionPane.INFORMATION_MESSAGE);
        } catch (IllegalArgumentException exception) {
            JOptionPane.showMessageDialog(this, exception.getMessage(),
                    "No se pudo eliminar", JOptionPane.WARNING_MESSAGE);
        }
    
    }//GEN-LAST:event_btnDeleteActionPerformed

    private void btnClearActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnClearActionPerformed
        clearForm();
    }//GEN-LAST:event_btnClearActionPerformed

    private void txtSearchActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_txtSearchActionPerformed
        btnSearch.doClick();
    }//GEN-LAST:event_txtSearchActionPerformed

    private void btnSearchActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnSearchActionPerformed
     List<Report> results = controller.findReports(txtSearch.getText());
        loadTable(results);
        if (results.isEmpty()) {
            JOptionPane.showMessageDialog(this, "No se encontraron reportes con ese texto.",
                    "Sin resultados", JOptionPane.INFORMATION_MESSAGE);
        }
    
    }//GEN-LAST:event_btnSearchActionPerformed

    private void btnShowAllActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnShowAllActionPerformed
        txtSearch.setText("");
        loadTable(controller.getAllReports());
    
    }//GEN-LAST:event_btnShowAllActionPerformed

    private void btnCreateActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnCreateActionPerformed
     String type = cmbType.getSelectedItem() == null ? "" : cmbType.getSelectedItem().toString();
        try {
            Report report = controller.createReport(type, txtFrom.getText(), txtTo.getText());
            loadTable(controller.getAllReports());
            clearForm();
            JOptionPane.showMessageDialog(this, "Reporte generado con ID " + report.getReportId() + ".",
                    "Éxito", JOptionPane.INFORMATION_MESSAGE);
        } catch (IllegalArgumentException exception) {
            JOptionPane.showMessageDialog(this, exception.getMessage(),
                    "Datos inválidos", JOptionPane.WARNING_MESSAGE);
        }
    
    }//GEN-LAST:event_btnCreateActionPerformed

    private void btnUpdateActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnUpdateActionPerformed
       Report report = selectedReport();
        if (report == null) {
            JOptionPane.showMessageDialog(this, "Seleccione un reporte de la tabla.",
                    "Aviso", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        String type = cmbType.getSelectedItem() == null ? "" : cmbType.getSelectedItem().toString();
        try {
            controller.updateReport(report.getReportId(), type, txtFrom.getText(), txtTo.getText());
            loadTable(controller.getAllReports());
            clearForm();
            JOptionPane.showMessageDialog(this, "Reporte actualizado.",
                    "Éxito", JOptionPane.INFORMATION_MESSAGE);
        } catch (IllegalArgumentException exception) {
            JOptionPane.showMessageDialog(this, exception.getMessage(),
                    "No se pudo actualizar", JOptionPane.WARNING_MESSAGE);
        }
    }//GEN-LAST:event_btnUpdateActionPerformed

    private void tblReportsMouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_tblReportsMouseClicked
       if (evt.getClickCount() == 2 && tblReports.getSelectedRow() >= 0) {
            int col = tblReports.columnAtPoint(evt.getPoint());
            if (col == 3) {
                Object[] options = {"Ver datos", "Exportar archivo", "Cancelar"};
                int choice = JOptionPane.showOptionDialog(this,
                        "¿Qué desea hacer con este reporte?",
                        "Acción de reporte",
                        JOptionPane.YES_NO_CANCEL_OPTION,
                        JOptionPane.QUESTION_MESSAGE,
                        null,
                        options,
                        options[0]);
                if (choice == 0) {
                    viewSelected();
                } else if (choice == 1) {
                    exportSelected();
                }
            } else {
                viewSelected();
            }
        }
    }//GEN-LAST:event_tblReportsMouseClicked


    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnClear;
    private javax.swing.JButton btnCreate;
    private javax.swing.JButton btnDelete;
    private javax.swing.JButton btnSearch;
    private javax.swing.JButton btnShowAll;
    private javax.swing.JButton btnUpdate;
    private javax.swing.JComboBox<String> cmbFormat;
    private javax.swing.JComboBox<String> cmbType;
    private javax.swing.JLabel jLabel1;
    private javax.swing.JLabel jLabel4;
    private javax.swing.JScrollPane jScrollPane2;
    private javax.swing.JLabel lblFrom;
    private javax.swing.JLabel lblReporte;
    private javax.swing.JLabel lblTo;
    private javax.swing.JTable tblReports;
    private javax.swing.JTextField txtFrom;
    private javax.swing.JTextField txtSearch;
    private javax.swing.JTextField txtTo;
    // End of variables declaration//GEN-END:variables
}
