package ec.edu.espe.electromechanicalmaintenancemanagementsystem.view;

import ec.edu.espe.electromechanicalmaintenancemanagementsystem.controller.AppContext;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.controller.ReportController;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.ReportDocument;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.ReportFilter;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.ReportGenerator;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.ReportType;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JSpinner;
import javax.swing.SpinnerDateModel;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableModel;

/**
 * Reports module (Friday requirement): filters, JTable with sorting, totals, preview,
 * printing and PDF export. The PDF and the printout contain exactly the rows of the table,
 * in the order shown on screen.
 * <p>
 * Screen designed with the NetBeans GUI builder (FrmReports.form). Every button only calls its
 * method; the logic of the module is in the methods of this class and in the controller.
 *
 * @author Nacimba Mateo, Group5, @ESPE
 */
public class FrmReports extends ModuleForm {

    private final ReportController controller;
    private DefaultTableModel model;
    private ReportDocument report;

    public FrmReports(AppContext context) {
        super(context);
        this.controller = new ReportController(context);
        initComponents();
        configureComponents();
        reportTypeChanged();
    }

    /** Style and behaviour that the designer cannot express (hover colours, renderers, date spinners). */
    private void configureComponents() {
        UiKit.styleButton(btnGenerateReport, UiKit.Kind.NEW);
        UiKit.styleButton(btnPreview, UiKit.Kind.PRIMARY);
        UiKit.styleButton(btnPrint, UiKit.Kind.EXPORT);
        UiKit.styleButton(btnExportPdf, UiKit.Kind.SAVE);
        UiKit.styleButton(btnClearFilters, UiKit.Kind.NEUTRAL);
        configureDateSpinner(spnFrom, LocalDate.now().withDayOfMonth(1));
        configureDateSpinner(spnTo, LocalDate.now());
        model = UiKit.prepareTable(tblReport);
        for (ReportType type : controller.getAvailableReports()) {
            cmbReportType.addItem(type);
        }
    }

    private static void configureDateSpinner(JSpinner spinner, LocalDate date) {
        spinner.setModel(new SpinnerDateModel(toDate(date), null, null, java.util.Calendar.DAY_OF_MONTH));
        spinner.setEditor(new JSpinner.DateEditor(spinner, "yyyy-MM-dd"));
    }

    private static Date toDate(LocalDate date) {
        return Date.from(date.atStartOfDay(ZoneId.systemDefault()).toInstant());
    }

    private static LocalDate dateOf(JSpinner spinner) {
        return ((Date) spinner.getValue()).toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
    }

    /** Selects a report from the Reports menu and generates it. */
    public void selectReport(ReportType type) {
        cmbReportType.setSelectedItem(type);
        generateReport();
    }

    /** Status options and date range of the selected report type. */
    private void reportTypeChanged() {
        ReportType type = (ReportType) cmbReportType.getSelectedItem();
        cmbStatus.removeAllItems();
        if (type == null) {
            return;
        }
        for (String option : ReportGenerator.statusOptions(type)) {
            cmbStatus.addItem(option);
        }
        cmbStatus.setEnabled(cmbStatus.getItemCount() > 1);
        chkDates.setEnabled(type.usesDates());
        if (!type.usesDates()) {
            chkDates.setSelected(false);
        }
        updateDateFields();
    }

    private void updateDateFields() {
        spnFrom.setEnabled(chkDates.isSelected());
        spnTo.setEnabled(chkDates.isSelected());
    }

    private void clearFilters() {
        chkDates.setSelected(false);
        spnFrom.setValue(toDate(LocalDate.now().withDayOfMonth(1)));
        spnTo.setValue(new Date());
        if (cmbStatus.getItemCount() > 0) {
            cmbStatus.setSelectedIndex(0);
        }
        txtSearch.setText("");
        updateDateFields();
        generateReport();
    }

    private void generateReport() {
        ReportType type = (ReportType) cmbReportType.getSelectedItem();
        if (type == null) {
            warn("Su rol no tiene reportes habilitados.");
            return;
        }
        ReportFilter filter;
        try {
            filter = new ReportFilter(chkDates.isSelected() ? dateOf(spnFrom) : null, chkDates.isSelected() ? dateOf(spnTo) : null,
                    (String) cmbStatus.getSelectedItem(), txtSearch.getText());
        } catch (IllegalArgumentException exception) {
            BackgroundTask.showError(this, exception);
            return;
        }
        try {
            showReport(controller.generate(type, filter));
        } catch (RuntimeException exception) {
            BackgroundTask.showError(this, exception);
        }
    }

    /** Puts the columns, rows and totals of the report in the table designed in the form. */
    private void showReport(ReportDocument document) {
        report = document;
        model = UiKit.replaceModel(tblReport, document.getColumns());
        for (String[] row : document.getRows()) {
            Object[] values = new Object[row.length];
            for (int i = 0; i < row.length; i++) {
                values[i] = document.isRightAligned(i) && row[i].matches("\\d+") ? Integer.valueOf(row[i]) : row[i];
            }
            model.addRow(values);
        }
        float[] weights = document.getColumnWeights();
        int[] widths = new int[weights.length];
        for (int i = 0; i < weights.length; i++) {
            widths[i] = Math.round(weights[i] * 80);
            if (document.isRightAligned(i)) {
                UiKit.alignRight(tblReport, i);
                UiKit.numericSorting(tblReport, i);
            }
            if (document.getColumns()[i].startsWith("Estado")) {
                UiKit.statusColumn(tblReport, i);
            }
        }
        UiKit.setWidths(tblReport, widths);
        lblReportTitle.setText(document.getTitle() + "   |   " + document.getFilterDescription());
        showTotals(document);
        showRecordCount(lblRecordCount, model.getRowCount());
        boolean hasRows = model.getRowCount() > 0;
        btnPreview.setEnabled(true);
        btnPrint.setEnabled(hasRows);
        btnExportPdf.setEnabled(hasRows);
        revalidate();
        repaint();
    }

    private void showTotals(ReportDocument document) {
        pnlTotals.removeAll();
        for (String[] total : document.getTotals()) {
            JLabel label = new JLabel("<html><span style='color:#606A78'>" + total[0] + ":</span> <b>" + total[1] + "</b></html>");
            label.setFont(Theme.FONT_UI);
            label.setHorizontalAlignment(SwingConstants.RIGHT);
            pnlTotals.add(label);
        }
        pnlTotals.setBorder(BorderFactory.createEmptyBorder(4, 8, 4, 8));
    }

    /** The document with the rows in the same order (and sorting) as the table on screen. */
    private ReportDocument documentAsShown() {
        List<String[]> rows = new ArrayList<>();
        for (int viewRow = 0; viewRow < tblReport.getRowCount(); viewRow++) {
            rows.add(report.getRows().get(tblReport.convertRowIndexToModel(viewRow)));
        }
        return report.withRows(rows);
    }

    private void outputReport(String action) {
        if (report == null) {
            warn("Primero genere el reporte.");
            return;
        }
        ReportDocument document = documentAsShown();
        String fileName = document.getDocumentNumber() + "_" + document.getTitle();
        Runnable register = () -> runTask("Registrando reporte...", () -> {
            controller.registerReport(document, "pdf".equals(action) ? "Exportado a PDF" : "Impreso");
            return null;
        }, ignored -> { });
        switch (action) {
            case "preview":
                DocumentOutput.preview(this, document, fileName, register);
                break;
            case "print":
                DocumentOutput.print(this, document, register);
                break;
            default:
                DocumentOutput.exportPdf(this, document, fileName, register);
                break;
        }
    }

    @Override
    public void refreshData() {
        if (report != null || cmbReportType.getItemCount() > 0) {
            generateReport();
        }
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
        pnlReportCard = new javax.swing.JPanel();
        pnlFilters = new javax.swing.JPanel();
        pnlFilterRow = new javax.swing.JPanel();
        lblReportType = new javax.swing.JLabel();
        cmbReportType = new javax.swing.JComboBox<>();
        chkDates = new javax.swing.JCheckBox();
        lblFrom = new javax.swing.JLabel();
        spnFrom = new javax.swing.JSpinner();
        lblTo = new javax.swing.JLabel();
        spnTo = new javax.swing.JSpinner();
        lblStatus = new javax.swing.JLabel();
        cmbStatus = new javax.swing.JComboBox<>();
        pnlActionRow = new javax.swing.JPanel();
        lblSearch = new javax.swing.JLabel();
        txtSearch = new javax.swing.JTextField();
        btnGenerateReport = new javax.swing.JButton();
        btnPreview = new javax.swing.JButton();
        btnPrint = new javax.swing.JButton();
        btnExportPdf = new javax.swing.JButton();
        btnClearFilters = new javax.swing.JButton();
        pnlReportCenter = new javax.swing.JPanel();
        lblReportTitle = new javax.swing.JLabel();
        pnlTableHolder = new javax.swing.JPanel();
        scrReport = new javax.swing.JScrollPane();
        tblReport = new javax.swing.JTable();
        pnlTotals = new javax.swing.JPanel();

        setBackground(new java.awt.Color(244, 245, 247));
        setBorder(javax.swing.BorderFactory.createEmptyBorder(14, 18, 14, 18));
        setLayout(new java.awt.BorderLayout(0, 12));

        pnlHeader.setOpaque(false);
        pnlHeader.setLayout(new java.awt.BorderLayout());

        pnlTitles.setOpaque(false);
        pnlTitles.setLayout(new javax.swing.BoxLayout(pnlTitles, javax.swing.BoxLayout.Y_AXIS));

        lblTitle.setFont(new java.awt.Font("Segoe UI", 1, 20)); // NOI18N
        lblTitle.setForeground(new java.awt.Color(30, 43, 60));
        lblTitle.setText("Reportes");
        pnlTitles.add(lblTitle);

        lblDescription.setForeground(new java.awt.Color(96, 106, 120));
        lblDescription.setText("Información real de MongoDB Atlas con filtros, totales, impresión y exportación a PDF.");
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

        pnlReportCard.setBackground(new java.awt.Color(255, 255, 255));
        pnlReportCard.setBorder(javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(221, 225, 230)), javax.swing.BorderFactory.createEmptyBorder(12, 14, 12, 14)));
        pnlReportCard.setLayout(new java.awt.BorderLayout(0, 8));

        pnlFilters.setOpaque(false);
        pnlFilters.setLayout(new java.awt.GridLayout(2, 1, 0, 6));

        pnlFilterRow.setOpaque(false);
        pnlFilterRow.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 6, 0));

        lblReportType.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblReportType.setForeground(new java.awt.Color(96, 106, 120));
        lblReportType.setText("Tipo de reporte:");
        pnlFilterRow.add(lblReportType);

        cmbReportType.addActionListener(this::cmbReportTypeActionPerformed);
        pnlFilterRow.add(cmbReportType);

        chkDates.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        chkDates.setText("Rango de fechas:");
        chkDates.addActionListener(this::chkDatesActionPerformed);
        pnlFilterRow.add(chkDates);

        lblFrom.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblFrom.setForeground(new java.awt.Color(96, 106, 120));
        lblFrom.setText("desde");
        pnlFilterRow.add(lblFrom);
        pnlFilterRow.add(spnFrom);

        lblTo.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblTo.setForeground(new java.awt.Color(96, 106, 120));
        lblTo.setText("hasta");
        pnlFilterRow.add(lblTo);
        pnlFilterRow.add(spnTo);

        lblStatus.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblStatus.setForeground(new java.awt.Color(96, 106, 120));
        lblStatus.setText("  Estado:");
        pnlFilterRow.add(lblStatus);
        pnlFilterRow.add(cmbStatus);

        pnlFilters.add(pnlFilterRow);

        pnlActionRow.setOpaque(false);
        pnlActionRow.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 6, 0));

        lblSearch.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblSearch.setForeground(new java.awt.Color(96, 106, 120));
        lblSearch.setText("Buscar:");
        pnlActionRow.add(lblSearch);

        txtSearch.setColumns(14);
        txtSearch.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        txtSearch.setForeground(new java.awt.Color(43, 47, 54));
        txtSearch.setBorder(javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(221, 225, 230)), javax.swing.BorderFactory.createEmptyBorder(5, 8, 5, 8)));
        txtSearch.addActionListener(this::txtSearchActionPerformed);
        pnlActionRow.add(txtSearch);

        btnGenerateReport.setBackground(new java.awt.Color(74, 103, 133));
        btnGenerateReport.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        btnGenerateReport.setForeground(new java.awt.Color(255, 255, 255));
        btnGenerateReport.setText("Generar reporte");
        btnGenerateReport.setBorder(javax.swing.BorderFactory.createEmptyBorder(7, 14, 7, 14));
        btnGenerateReport.setBorderPainted(false);
        btnGenerateReport.setContentAreaFilled(false);
        btnGenerateReport.setFocusPainted(false);
        btnGenerateReport.setOpaque(true);
        btnGenerateReport.addActionListener(this::btnGenerateReportActionPerformed);
        pnlActionRow.add(btnGenerateReport);

        btnPreview.setBackground(new java.awt.Color(43, 58, 78));
        btnPreview.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        btnPreview.setForeground(new java.awt.Color(255, 255, 255));
        btnPreview.setText("Vista previa");
        btnPreview.setBorder(javax.swing.BorderFactory.createEmptyBorder(7, 14, 7, 14));
        btnPreview.setBorderPainted(false);
        btnPreview.setContentAreaFilled(false);
        btnPreview.setFocusPainted(false);
        btnPreview.setOpaque(true);
        btnPreview.addActionListener(this::btnPreviewActionPerformed);
        pnlActionRow.add(btnPreview);

        btnPrint.setBackground(new java.awt.Color(30, 43, 60));
        btnPrint.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        btnPrint.setForeground(new java.awt.Color(255, 255, 255));
        btnPrint.setText("Imprimir");
        btnPrint.setBorder(javax.swing.BorderFactory.createEmptyBorder(7, 14, 7, 14));
        btnPrint.setBorderPainted(false);
        btnPrint.setContentAreaFilled(false);
        btnPrint.setFocusPainted(false);
        btnPrint.setOpaque(true);
        btnPrint.addActionListener(this::btnPrintActionPerformed);
        pnlActionRow.add(btnPrint);

        btnExportPdf.setBackground(new java.awt.Color(78, 122, 98));
        btnExportPdf.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        btnExportPdf.setForeground(new java.awt.Color(255, 255, 255));
        btnExportPdf.setText("Exportar PDF");
        btnExportPdf.setBorder(javax.swing.BorderFactory.createEmptyBorder(7, 14, 7, 14));
        btnExportPdf.setBorderPainted(false);
        btnExportPdf.setContentAreaFilled(false);
        btnExportPdf.setFocusPainted(false);
        btnExportPdf.setOpaque(true);
        btnExportPdf.addActionListener(this::btnExportPdfActionPerformed);
        pnlActionRow.add(btnExportPdf);

        btnClearFilters.setBackground(new java.awt.Color(115, 123, 135));
        btnClearFilters.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        btnClearFilters.setForeground(new java.awt.Color(255, 255, 255));
        btnClearFilters.setText("Limpiar filtros");
        btnClearFilters.setBorder(javax.swing.BorderFactory.createEmptyBorder(7, 14, 7, 14));
        btnClearFilters.setBorderPainted(false);
        btnClearFilters.setContentAreaFilled(false);
        btnClearFilters.setFocusPainted(false);
        btnClearFilters.setOpaque(true);
        btnClearFilters.addActionListener(this::btnClearFiltersActionPerformed);
        pnlActionRow.add(btnClearFilters);

        pnlFilters.add(pnlActionRow);

        pnlReportCard.add(pnlFilters, java.awt.BorderLayout.PAGE_START);

        pnlReportCenter.setOpaque(false);
        pnlReportCenter.setLayout(new java.awt.BorderLayout(0, 6));

        lblReportTitle.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        lblReportTitle.setForeground(new java.awt.Color(30, 43, 60));
        lblReportTitle.setText(" ");
        pnlReportCenter.add(lblReportTitle, java.awt.BorderLayout.PAGE_START);

        pnlTableHolder.setOpaque(false);
        pnlTableHolder.setLayout(new java.awt.BorderLayout());

        scrReport.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(221, 225, 230)));

        tblReport.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Reporte"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        scrReport.setViewportView(tblReport);

        pnlTableHolder.add(scrReport, java.awt.BorderLayout.CENTER);

        pnlReportCenter.add(pnlTableHolder, java.awt.BorderLayout.CENTER);

        pnlTotals.setBackground(new java.awt.Color(236, 239, 243));
        pnlTotals.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.RIGHT, 18, 4));
        pnlReportCenter.add(pnlTotals, java.awt.BorderLayout.PAGE_END);

        pnlReportCard.add(pnlReportCenter, java.awt.BorderLayout.CENTER);

        add(pnlReportCard, java.awt.BorderLayout.CENTER);
    }// </editor-fold>//GEN-END:initComponents

    private void cmbReportTypeActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_cmbReportTypeActionPerformed
        reportTypeChanged();
    }//GEN-LAST:event_cmbReportTypeActionPerformed

    private void chkDatesActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_chkDatesActionPerformed
        updateDateFields();
    }//GEN-LAST:event_chkDatesActionPerformed

    private void txtSearchActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_txtSearchActionPerformed
        generateReport();
    }//GEN-LAST:event_txtSearchActionPerformed

    private void btnGenerateReportActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnGenerateReportActionPerformed
        generateReport();
    }//GEN-LAST:event_btnGenerateReportActionPerformed

    private void btnPreviewActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnPreviewActionPerformed
        outputReport("preview");
    }//GEN-LAST:event_btnPreviewActionPerformed

    private void btnPrintActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnPrintActionPerformed
        outputReport("print");
    }//GEN-LAST:event_btnPrintActionPerformed

    private void btnExportPdfActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnExportPdfActionPerformed
        outputReport("pdf");
    }//GEN-LAST:event_btnExportPdfActionPerformed

    private void btnClearFiltersActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnClearFiltersActionPerformed
        clearFilters();
    }//GEN-LAST:event_btnClearFiltersActionPerformed

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnClearFilters;
    private javax.swing.JButton btnExportPdf;
    private javax.swing.JButton btnGenerateReport;
    private javax.swing.JButton btnPreview;
    private javax.swing.JButton btnPrint;
    private javax.swing.JCheckBox chkDates;
    private javax.swing.JComboBox<ReportType> cmbReportType;
    private javax.swing.JComboBox<String> cmbStatus;
    private javax.swing.JLabel lblDescription;
    private javax.swing.JLabel lblFrom;
    private javax.swing.JLabel lblRecordCount;
    private javax.swing.JLabel lblReportTitle;
    private javax.swing.JLabel lblReportType;
    private javax.swing.JLabel lblSearch;
    private javax.swing.JLabel lblStatus;
    private javax.swing.JLabel lblTitle;
    private javax.swing.JLabel lblTo;
    private javax.swing.JPanel pnlActionRow;
    private javax.swing.JPanel pnlFilterRow;
    private javax.swing.JPanel pnlFilters;
    private javax.swing.JPanel pnlHeader;
    private javax.swing.JPanel pnlRecordCountHolder;
    private javax.swing.JPanel pnlReportCard;
    private javax.swing.JPanel pnlReportCenter;
    private javax.swing.JPanel pnlTableHolder;
    private javax.swing.JPanel pnlTitles;
    private javax.swing.JPanel pnlTotals;
    private javax.swing.JScrollPane scrReport;
    private javax.swing.JSpinner spnFrom;
    private javax.swing.JSpinner spnTo;
    private javax.swing.JTable tblReport;
    private javax.swing.JTextField txtSearch;
    // End of variables declaration//GEN-END:variables
}
