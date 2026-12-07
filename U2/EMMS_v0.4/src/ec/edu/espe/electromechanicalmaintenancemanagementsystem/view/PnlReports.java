package ec.edu.espe.electromechanicalmaintenancemanagementsystem.view;

import ec.edu.espe.electromechanicalmaintenancemanagementsystem.controller.AppContext;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.controller.ReportController;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.ReportDocument;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.ReportFilter;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.ReportGenerator;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.ReportType;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SpinnerDateModel;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableModel;

/**
 * Reports module (Friday requirement): filters, JTable with sorting, totals, preview,
 * printing and PDF export. The PDF and the printout contain exactly the rows of the table,
 * in the order shown on screen.
 */
public class PnlReports extends ModulePanel {
    private final ReportController controller;
    private final JComboBox<ReportType> cmbType = new JComboBox<>();
    private final JCheckBox chkDates = new JCheckBox("Rango de fechas:");
    private final JSpinner spnFrom = dateSpinner(LocalDate.now().withDayOfMonth(1));
    private final JSpinner spnTo = dateSpinner(LocalDate.now());
    private final JComboBox<String> cmbStatus = new JComboBox<>();
    private final JTextField txtSearch = UiKit.textField(14);
    private final JButton btnGenerate = UiKit.button("Generar reporte", UiKit.Kind.NEW);
    private final JButton btnPreview = UiKit.button("Vista previa", UiKit.Kind.PRIMARY);
    private final JButton btnPrint = UiKit.button("Imprimir", UiKit.Kind.EXPORT);
    private final JButton btnPdf = UiKit.button("Exportar PDF", UiKit.Kind.SAVE);
    private final JButton btnClear = UiKit.button("Limpiar filtros", UiKit.Kind.NEUTRAL);
    private final JLabel lblReportTitle = new JLabel(" ");
    private final JPanel totalsPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 18, 4));
    private final JPanel tableHolder = new JPanel(new BorderLayout());
    private DefaultTableModel model;
    private JTable table;
    private ReportDocument report;

    public PnlReports(AppContext context) {
        super(context, "Reportes", "Información real de MongoDB Atlas con filtros, totales, impresión y exportación a PDF.");
        this.controller = new ReportController(context);
        for (ReportType type : controller.getAvailableReports()) {
            cmbType.addItem(type);
        }
        chkDates.setOpaque(false);
        chkDates.setFont(Theme.FONT_UI);
        lblReportTitle.setFont(Theme.FONT_SECTION);
        lblReportTitle.setForeground(Theme.NAVY);
        totalsPanel.setOpaque(true);
        totalsPanel.setBackground(Theme.TABLE_HEADER);
        tableHolder.setOpaque(false);

        JPanel filters = new JPanel(new GridLayout(2, 1, 0, 6));
        filters.setOpaque(false);
        filters.add(UiKit.buttonRow(UiKit.label("Tipo de reporte:"), cmbType, chkDates, UiKit.label("desde"), spnFrom,
                UiKit.label("hasta"), spnTo, UiKit.label("  Estado:"), cmbStatus));
        filters.add(UiKit.buttonRow(UiKit.label("Buscar:"), txtSearch, btnGenerate, btnPreview, btnPrint, btnPdf, btnClear));
        JPanel card = UiKit.card();
        card.add(filters, BorderLayout.NORTH);
        JPanel center = new JPanel(new BorderLayout(0, 6));
        center.setOpaque(false);
        center.add(lblReportTitle, BorderLayout.NORTH);
        center.add(tableHolder, BorderLayout.CENTER);
        center.add(totalsPanel, BorderLayout.SOUTH);
        card.add(center, BorderLayout.CENTER);
        setContent(card);

        cmbType.addActionListener(event -> typeChanged());
        chkDates.addActionListener(event -> updateDateFields());
        txtSearch.addActionListener(event -> generate());
        btnGenerate.addActionListener(event -> generate());
        btnClear.addActionListener(event -> clearFilters());
        btnPreview.addActionListener(event -> output("preview"));
        btnPrint.addActionListener(event -> output("print"));
        btnPdf.addActionListener(event -> output("pdf"));
        typeChanged();
    }

    private static JSpinner dateSpinner(LocalDate date) {
        JSpinner spinner = new JSpinner(new SpinnerDateModel(Date.from(date.atStartOfDay(ZoneId.systemDefault()).toInstant()),
                null, null, java.util.Calendar.DAY_OF_MONTH));
        spinner.setEditor(new JSpinner.DateEditor(spinner, "yyyy-MM-dd"));
        return spinner;
    }

    private static LocalDate dateOf(JSpinner spinner) {
        return ((Date) spinner.getValue()).toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
    }

    /** Selects a report from the Reports menu and generates it. */
    public void selectReport(ReportType type) {
        cmbType.setSelectedItem(type);
        generate();
    }

    private void typeChanged() {
        ReportType type = (ReportType) cmbType.getSelectedItem();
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
        spnFrom.setValue(Date.from(LocalDate.now().withDayOfMonth(1).atStartOfDay(ZoneId.systemDefault()).toInstant()));
        spnTo.setValue(new Date());
        if (cmbStatus.getItemCount() > 0) {
            cmbStatus.setSelectedIndex(0);
        }
        txtSearch.setText("");
        updateDateFields();
        generate();
    }

    private void generate() {
        ReportType type = (ReportType) cmbType.getSelectedItem();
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
            show(controller.generate(type, filter));
        } catch (RuntimeException exception) {
            BackgroundTask.showError(this, exception);
        }
    }

    private void show(ReportDocument document) {
        report = document;
        model = UiKit.readOnlyModel(document.getColumns());
        for (String[] row : document.getRows()) {
            Object[] values = new Object[row.length];
            for (int i = 0; i < row.length; i++) {
                values[i] = document.isRightAligned(i) && row[i].matches("\\d+") ? Integer.valueOf(row[i]) : row[i];
            }
            model.addRow(values);
        }
        table = UiKit.table(model);
        float[] weights = document.getColumnWeights();
        int[] widths = new int[weights.length];
        for (int i = 0; i < weights.length; i++) {
            widths[i] = Math.round(weights[i] * 80);
            if (document.isRightAligned(i)) {
                UiKit.alignRight(table, i);
                UiKit.numericSorting(table, i);
            }
            String name = document.getColumns()[i];
            if (name.startsWith("Estado")) {
                UiKit.statusColumn(table, i);
            }
        }
        UiKit.setWidths(table, widths);
        tableHolder.removeAll();
        tableHolder.add(UiKit.scroll(table), BorderLayout.CENTER);
        lblReportTitle.setText(document.getTitle() + "   |   " + document.getFilterDescription());
        totalsPanel.removeAll();
        for (String[] total : document.getTotals()) {
            JLabel label = new JLabel("<html><span style='color:#5B6778'>" + total[0] + ":</span> <b>" + total[1] + "</b></html>");
            label.setFont(Theme.FONT_UI);
            label.setHorizontalAlignment(SwingConstants.RIGHT);
            totalsPanel.add(label);
        }
        totalsPanel.setBorder(BorderFactory.createEmptyBorder(4, 8, 4, 8));
        setRecordCount(model.getRowCount());
        boolean hasRows = model.getRowCount() > 0;
        btnPreview.setEnabled(true);
        btnPrint.setEnabled(hasRows);
        btnPdf.setEnabled(hasRows);
        revalidate();
        repaint();
    }

    /** The document with the rows in the same order (and sorting) as the table on screen. */
    private ReportDocument documentAsShown() {
        List<String[]> rows = new ArrayList<>();
        for (int viewRow = 0; viewRow < table.getRowCount(); viewRow++) {
            rows.add(report.getRows().get(table.convertRowIndexToModel(viewRow)));
        }
        return report.withRows(rows);
    }

    private void output(String action) {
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
        if (report != null) {
            generate();
        } else if (cmbType.getItemCount() > 0) {
            generate();
        }
    }
}
