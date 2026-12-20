package ec.edu.espe.electromechanicalmaintenancemanagementsystem.model;

import java.util.ArrayList;
import java.util.List;

/**
 * Printable document: header data, optional information sections, one table and totals.
 * The same object feeds the JTable of the Reports module, the PDF writer and the printer,
 * so the three always show exactly the same information.
 */
public class ReportDocument {
    private final String title;
    private String documentNumber = "";
    private String generatedDate = "";
    private String generatedBy = "";
    private String filterDescription = "";
    private final List<Section> sections = new ArrayList<>();
    private String[] columns = new String[0];
    private float[] columnWeights = new float[0];
    private boolean[] rightAligned = new boolean[0];
    private final List<String[]> rows = new ArrayList<>();
    private final List<String[]> totals = new ArrayList<>();
    private String signatureLabel = "";
    private String footerNote = "";
    private boolean landscape;

    public ReportDocument(String title) {
        this.title = title;
    }

    public String getTitle() {
        return title;
    }

    public String getDocumentNumber() {
        return documentNumber;
    }

    public void setDocumentNumber(String documentNumber) {
        this.documentNumber = documentNumber;
    }

    public String getGeneratedDate() {
        return generatedDate;
    }

    public void setGeneratedDate(String generatedDate) {
        this.generatedDate = generatedDate;
    }

    public String getGeneratedBy() {
        return generatedBy;
    }

    public void setGeneratedBy(String generatedBy) {
        this.generatedBy = generatedBy;
    }

    public String getFilterDescription() {
        return filterDescription;
    }

    public void setFilterDescription(String filterDescription) {
        this.filterDescription = filterDescription == null ? "" : filterDescription;
    }

    public List<Section> getSections() {
        return sections;
    }

    public void addSection(String heading, String... lines) {
        sections.add(new Section(heading, lines));
    }

    /** Defines the table: column names, relative widths and which columns are numbers (right aligned). */
    public void setColumns(String[] columns, float[] weights, boolean[] rightAligned) {
        if (columns.length != weights.length || columns.length != rightAligned.length) {
            throw new IllegalArgumentException("Columnas, anchos y alineaciones deben tener el mismo tamaño.");
        }
        this.columns = columns.clone();
        this.columnWeights = weights.clone();
        this.rightAligned = rightAligned.clone();
    }

    public String[] getColumns() {
        return columns.clone();
    }

    public float[] getColumnWeights() {
        return columnWeights.clone();
    }

    public boolean isRightAligned(int column) {
        return rightAligned[column];
    }

    public void addRow(Object... values) {
        String[] row = new String[columns.length];
        for (int i = 0; i < row.length; i++) {
            row[i] = i < values.length && values[i] != null ? String.valueOf(values[i]) : "";
        }
        rows.add(row);
    }

    public List<String[]> getRows() {
        return rows;
    }

    /** Copy of this document with other rows (for example the rows in the order shown on screen). */
    public ReportDocument withRows(List<String[]> newRows) {
        ReportDocument copy = new ReportDocument(title);
        copy.documentNumber = documentNumber;
        copy.generatedDate = generatedDate;
        copy.generatedBy = generatedBy;
        copy.filterDescription = filterDescription;
        copy.sections.addAll(sections);
        copy.setColumns(columns, columnWeights, rightAligned);
        copy.rows.addAll(newRows);
        copy.totals.addAll(totals);
        copy.signatureLabel = signatureLabel;
        copy.footerNote = footerNote;
        copy.landscape = landscape;
        return copy;
    }

    public void addTotal(String label, String value) {
        totals.add(new String[]{label, value});
    }

    public List<String[]> getTotals() {
        return totals;
    }

    public String getSignatureLabel() {
        return signatureLabel;
    }

    /** Non-empty label = the PDF reserves a signature line. */
    public void setSignatureLabel(String signatureLabel) {
        this.signatureLabel = signatureLabel == null ? "" : signatureLabel;
    }

    public String getFooterNote() {
        return footerNote;
    }

    public void setFooterNote(String footerNote) {
        this.footerNote = footerNote == null ? "" : footerNote;
    }

    public boolean isLandscape() {
        return landscape;
    }

    public void setLandscape(boolean landscape) {
        this.landscape = landscape;
    }

    /** Block of text lines with a heading (for example "DATOS DEL CLIENTE"). */
    public static final class Section {
        private final String heading;
        private final List<String> lines;

        Section(String heading, String... lines) {
            this.heading = heading;
            this.lines = List.of(lines);
        }

        public String getHeading() {
            return heading;
        }

        public List<String> getLines() {
            return lines;
        }
    }
}
