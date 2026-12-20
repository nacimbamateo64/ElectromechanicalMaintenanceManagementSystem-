package ec.edu.espe.electromechanicalmaintenancemanagementsystem.model;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;
import javax.imageio.ImageIO;
import org.apache.pdfbox.exceptions.COSVisitorException;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.edit.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDFont;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.graphics.xobject.PDPixelMap;
import org.apache.pdfbox.pdmodel.graphics.xobject.PDXObjectImage;

/**
 * Writes a ReportDocument as a real PDF file (Apache PDFBox): A4, EMMS logo, dark blue
 * header, information sections, table with the header repeated on every page,
 * totals, signature line and "Página X de Y" numbering.
 */
public final class PdfReportWriter {
    private static final Color NAVY = new Color(0x1E, 0x2B, 0x3C);
    private static final Color ACCENT = new Color(0x8E, 0xA4, 0xBF);
    private static final Color TEXT = new Color(0x2B, 0x2F, 0x36);
    private static final Color MUTED = new Color(0x60, 0x6A, 0x78);
    private static final Color ZEBRA = new Color(0xF6, 0xF7, 0xF9);
    private static final Color LINE = new Color(0xDD, 0xE1, 0xE6);
    private static final PDFont REGULAR = PDType1Font.HELVETICA;
    private static final PDFont BOLD = PDType1Font.HELVETICA_BOLD;
    private static final float MARGIN = 40f;
    private static final float HEADER_HEIGHT = 62f;
    private static final float TABLE_HEADER_HEIGHT = 20f;
    private static final float ROW_HEIGHT = 16f;
    private static final float FOOTER_SPACE = 46f;
    private static final String LOGO = "/ec/edu/espe/electromechanicalmaintenancemanagementsystem/resources/logo_emms.png";

    private PDDocument pdf;
    private PDPageContentStream content;
    private PDXObjectImage logo;
    private float pageWidth;
    private float pageHeight;
    private float y;
    private final List<PDPage> pages = new ArrayList<>();
    private ReportDocument document;

    private PdfReportWriter() {
    }

    /** Writes the PDF to the given file. */
    public static void write(ReportDocument document, File file) throws IOException {
        try (OutputStream out = new FileOutputStream(file)) {
            write(document, out);
        }
    }

    /** PDF in memory (used for printing and for the preview without creating a file). */
    public static byte[] toBytes(ReportDocument document) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        write(document, out);
        return out.toByteArray();
    }

    public static void write(ReportDocument document, OutputStream out) throws IOException {
        new PdfReportWriter().render(document, out);
    }

    private void render(ReportDocument report, OutputStream out) throws IOException {
        this.document = report;
        PDRectangle size = report.isLandscape()
                ? new PDRectangle(PDPage.PAGE_SIZE_A4.getHeight(), PDPage.PAGE_SIZE_A4.getWidth())
                : PDPage.PAGE_SIZE_A4;
        pageWidth = size.getWidth();
        pageHeight = size.getHeight();
        pdf = new PDDocument();
        try {
            logo = loadLogo();
            newPage(size);
            drawSections();
            drawTable(size);
            drawTotals(size);
            drawSignature(size);
            content.close();
            drawPageNumbers();
            pdf.save(out);
        } catch (COSVisitorException exception) {
            throw new IOException("No se pudo escribir el PDF: " + exception.getMessage(), exception);
        } finally {
            pdf.close();
        }
    }

    // ------------------------------------------------------------------ page structure

    private void newPage(PDRectangle size) throws IOException {
        if (content != null) {
            content.close();
        }
        PDPage page = new PDPage(size);
        pdf.addPage(page);
        pages.add(page);
        content = new PDPageContentStream(pdf, page);
        drawHeader();
    }

    private void drawHeader() throws IOException {
        float top = pageHeight - MARGIN;
        float width = pageWidth - 2 * MARGIN;
        fill(NAVY, MARGIN, top - HEADER_HEIGHT, width, HEADER_HEIGHT);
        fill(ACCENT, MARGIN, top - HEADER_HEIGHT - 3, width, 3);
        if (logo != null) {
            float logoHeight = HEADER_HEIGHT - 12;
            float logoWidth = logoHeight * logo.getWidth() / logo.getHeight();
            content.drawXObject(logo, MARGIN + 8, top - HEADER_HEIGHT + 6, logoWidth, logoHeight);
        } else {
            text("EMMS", BOLD, 20, ACCENT, MARGIN + 12, top - 38);
        }
        textRight(document.getTitle().toUpperCase(), BOLD, 15, Color.WHITE, pageWidth - MARGIN - 12, top - 26);
        textRight(ReportGenerator.COMPANY_NAME, REGULAR, 8.5f, new Color(0xB4, 0xBF, 0xCD),
                pageWidth - MARGIN - 12, top - 42);

        y = top - HEADER_HEIGHT - 20;
        String number = document.getDocumentNumber().isEmpty() ? "-" : document.getDocumentNumber();
        text("N.º: " + number, BOLD, 9, TEXT, MARGIN, y);
        text("Fecha de generación: " + document.getGeneratedDate(), REGULAR, 9, TEXT, MARGIN + 170, y);
        textRight("Usuario responsable: " + document.getGeneratedBy(), REGULAR, 9, TEXT, pageWidth - MARGIN, y);
        y -= 14;
        if (!document.getFilterDescription().isEmpty()) {
            text(fit("Filtros aplicados: " + document.getFilterDescription(), REGULAR, 8, pageWidth - 2 * MARGIN),
                    REGULAR, 8, MUTED, MARGIN, y);
            y -= 12;
        }
        y -= 6;
    }

    private void drawSections() throws IOException {
        List<ReportDocument.Section> sections = document.getSections();
        if (sections.isEmpty()) {
            return;
        }
        float columnWidth = (pageWidth - 2 * MARGIN) / sections.size();
        float lowest = y;
        for (int i = 0; i < sections.size(); i++) {
            ReportDocument.Section section = sections.get(i);
            float x = MARGIN + i * columnWidth;
            float lineY = y;
            text(section.getHeading(), BOLD, 9.5f, NAVY, x, lineY);
            lineY -= 13;
            for (String line : section.getLines()) {
                text(fit(line, REGULAR, 9, columnWidth - 12), REGULAR, 9, TEXT, x, lineY);
                lineY -= 12;
            }
            lowest = Math.min(lowest, lineY);
        }
        y = lowest - 8;
    }

    private void drawTable(PDRectangle size) throws IOException {
        float[] widths = columnWidths();
        drawTableHeader(widths);
        List<String[]> rows = document.getRows();
        if (rows.isEmpty()) {
            text("No existen registros para los filtros seleccionados.", REGULAR, 9, MUTED, MARGIN + 6, y - 12);
            y -= ROW_HEIGHT + 4;
            return;
        }
        for (int r = 0; r < rows.size(); r++) {
            if (y - ROW_HEIGHT < MARGIN + FOOTER_SPACE) {
                newPage(size);
                drawTableHeader(widths);
            }
            if (r % 2 == 1) {
                fill(ZEBRA, MARGIN, y - ROW_HEIGHT, pageWidth - 2 * MARGIN, ROW_HEIGHT);
            }
            drawCells(rows.get(r), widths, REGULAR, TEXT);
            y -= ROW_HEIGHT;
        }
        line(LINE, MARGIN, y, pageWidth - MARGIN, y);
        y -= 10;
    }

    private void drawTableHeader(float[] widths) throws IOException {
        fill(NAVY, MARGIN, y - TABLE_HEADER_HEIGHT, pageWidth - 2 * MARGIN, TABLE_HEADER_HEIGHT);
        float x = MARGIN;
        String[] columns = document.getColumns();
        for (int c = 0; c < columns.length; c++) {
            String label = fit(columns[c], BOLD, 8.5f, widths[c] - 8);
            if (document.isRightAligned(c)) {
                textRight(label, BOLD, 8.5f, Color.WHITE, x + widths[c] - 4, y - 13.5f);
            } else {
                text(label, BOLD, 8.5f, Color.WHITE, x + 4, y - 13.5f);
            }
            x += widths[c];
        }
        y -= TABLE_HEADER_HEIGHT;
    }

    private void drawCells(String[] row, float[] widths, PDFont font, Color color) throws IOException {
        float x = MARGIN;
        for (int c = 0; c < widths.length; c++) {
            String value = fit(row[c], font, 8.5f, widths[c] - 8);
            if (document.isRightAligned(c)) {
                textRight(value, font, 8.5f, color, x + widths[c] - 4, y - 11.5f);
            } else {
                text(value, font, 8.5f, color, x + 4, y - 11.5f);
            }
            x += widths[c];
        }
    }

    private void drawTotals(PDRectangle size) throws IOException {
        List<String[]> totals = document.getTotals();
        if (totals.isEmpty()) {
            return;
        }
        float needed = totals.size() * 15f + 10;
        if (y - needed < MARGIN + FOOTER_SPACE) {
            newPage(size);
        }
        float valueRight = pageWidth - MARGIN - 4;
        float labelRight = valueRight - 150;
        for (String[] total : totals) {
            boolean strong = total[0].equalsIgnoreCase("TOTAL") || total == totals.get(totals.size() - 1);
            PDFont font = strong ? BOLD : REGULAR;
            float fontSize = total[0].equalsIgnoreCase("TOTAL") ? 11 : 9;
            if (total[0].equalsIgnoreCase("TOTAL")) {
                line(NAVY, labelRight - 120, y + 2, valueRight, y + 2);
                y -= 4;
            }
            textRight(total[0] + ":", font, fontSize, TEXT, labelRight, y - 10);
            textRight(fit(total[1], font, fontSize, 260), font, fontSize, TEXT, valueRight, y - 10);
            y -= 15;
        }
        y -= 6;
    }

    private void drawSignature(PDRectangle size) throws IOException {
        if (document.getSignatureLabel().isEmpty()) {
            return;
        }
        if (y - 60 < MARGIN + FOOTER_SPACE) {
            newPage(size);
        }
        y -= 40;
        float x = MARGIN + 20;
        line(TEXT, x, y, x + 190, y);
        text(document.getSignatureLabel(), REGULAR, 9, TEXT, x + 40, y - 12);
        float right = pageWidth - MARGIN - 210;
        line(TEXT, right, y, right + 190, y);
        text("Emitido por: " + document.getGeneratedBy(), REGULAR, 9, TEXT, right + 30, y - 12);
        y -= 24;
    }

    /** Second pass: now that the number of pages is known, writes the footer of every page. */
    private void drawPageNumbers() throws IOException {
        int total = pages.size();
        for (int i = 0; i < total; i++) {
            try (PDPageContentStream footer = new PDPageContentStream(pdf, pages.get(i), true, true)) {
                content = footer;
                line(LINE, MARGIN, MARGIN + 14, pageWidth - MARGIN, MARGIN + 14);
                String note = document.getFooterNote().isEmpty()
                        ? "Generado por " + ec.edu.espe.electromechanicalmaintenancemanagementsystem.utils.AppInfo.NAME_AND_VERSION + " - Universidad de las Fuerzas Armadas ESPE"
                        : document.getFooterNote();
                text(fit(note, REGULAR, 7.5f, pageWidth - 2 * MARGIN - 90), REGULAR, 7.5f, MUTED, MARGIN, MARGIN + 3);
                textRight("Página " + (i + 1) + " de " + total, BOLD, 8, MUTED, pageWidth - MARGIN, MARGIN + 3);
            }
        }
    }

    // ------------------------------------------------------------------ drawing helpers

    private float[] columnWidths() {
        float[] weights = document.getColumnWeights();
        float sum = 0;
        for (float weight : weights) {
            sum += weight;
        }
        float available = pageWidth - 2 * MARGIN;
        float[] widths = new float[weights.length];
        for (int i = 0; i < weights.length; i++) {
            widths[i] = available * weights[i] / sum;
        }
        return widths;
    }

    private void fill(Color color, float x, float yPosition, float width, float height) throws IOException {
        content.setNonStrokingColor(color);
        content.fillRect(x, yPosition, width, height);
    }

    private void line(Color color, float x1, float y1, float x2, float y2) throws IOException {
        content.setStrokingColor(color);
        content.setLineWidth(0.7f);
        content.drawLine(x1, y1, x2, y2);
    }

    private void text(String value, PDFont font, float fontSize, Color color, float x, float yPosition) throws IOException {
        content.beginText();
        content.setFont(font, fontSize);
        content.setNonStrokingColor(color);
        content.moveTextPositionByAmount(x, yPosition);
        content.drawString(clean(value));
        content.endText();
    }

    private void textRight(String value, PDFont font, float fontSize, Color color, float right, float yPosition)
            throws IOException {
        text(value, font, fontSize, color, right - width(value, font, fontSize), yPosition);
    }

    private static float width(String value, PDFont font, float fontSize) throws IOException {
        return font.getStringWidth(clean(value)) / 1000f * fontSize;
    }

    /** Shortens the text with "..." so it never overflows its column. */
    private static String fit(String value, PDFont font, float fontSize, float maxWidth) throws IOException {
        String text = clean(value);
        if (width(text, font, fontSize) <= maxWidth) {
            return text;
        }
        while (text.length() > 1 && width(text + "...", font, fontSize) > maxWidth) {
            text = text.substring(0, text.length() - 1);
        }
        return text + "...";
    }

    /** The standard PDF fonts only support Latin-1: other characters are replaced. */
    static String clean(String value) {
        if (value == null) {
            return "";
        }
        StringBuilder builder = new StringBuilder(value.length());
        for (char character : value.toCharArray()) {
            if (character == '—' || character == '–') {
                builder.append('-');
            } else if (character == '“' || character == '”') {
                builder.append('"');
            } else if (character == '‘' || character == '’') {
                builder.append('\'');
            } else if (character == '…') {
                builder.append("...");
            } else if (character == '\n' || character == '\r' || character == '\t') {
                builder.append(' ');
            } else if (character < 32 || (character >= 127 && character < 160) || character > 255) {
                builder.append('?');
            } else {
                builder.append(character);
            }
        }
        return builder.toString();
    }

    private PDXObjectImage loadLogo() throws IOException {
        try (InputStream in = PdfReportWriter.class.getResourceAsStream(LOGO)) {
            if (in == null) {
                return null;
            }
            BufferedImage image = ImageIO.read(in);
            return image == null ? null : new PDPixelMap(pdf, image);
        }
    }
}
