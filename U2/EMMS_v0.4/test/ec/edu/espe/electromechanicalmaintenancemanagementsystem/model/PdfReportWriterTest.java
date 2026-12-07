package ec.edu.espe.electromechanicalmaintenancemanagementsystem.model;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.util.PDFTextStripper;
import org.junit.Test;
import static org.junit.Assert.*;

/** The export creates a real PDF (not a renamed text file) with pages, header and totals. */
public class PdfReportWriterTest {

    private static ReportDocument sample(int rows) {
        ReportDocument document = new ReportDocument("Reporte de prueba");
        document.setDocumentNumber("RPT-TEST");
        document.setGeneratedBy("Usuario Prueba");
        document.setGeneratedDate("2026-12-04");
        document.setFilterDescription("Estado: Todos");
        document.setColumns(new String[]{"ID", "Nombre", "Valor"}, new float[]{1, 3, 1}, new boolean[]{true, false, true});
        for (int i = 1; i <= rows; i++) {
            document.addRow(i, "Registro número " + i + " – ñandú", "$" + i + ".00");
        }
        document.addTotal("Registros", String.valueOf(rows));
        return document;
    }

    @Test
    public void writesAValidPdfFile() throws Exception {
        File file = File.createTempFile("emms-report", ".pdf");
        try {
            PdfReportWriter.write(sample(5), file);
            byte[] bytes = Files.readAllBytes(file.toPath());
            assertTrue(new String(bytes, 0, 5, StandardCharsets.ISO_8859_1).startsWith("%PDF"));
            try (PDDocument pdf = PDDocument.load(file)) {
                assertEquals(1, pdf.getNumberOfPages());
                String text = new PDFTextStripper().getText(pdf);
                assertTrue(text.contains("REPORTE DE PRUEBA"));
                assertTrue(text.contains("Usuario Prueba"));
                assertTrue(text.contains("Página 1 de 1"));
                assertTrue(text.contains("ñandú"));
            }
        } finally {
            Files.deleteIfExists(file.toPath());
        }
    }

    @Test
    public void longReportsUseSeveralPagesWithNumbering() throws Exception {
        byte[] bytes = PdfReportWriter.toBytes(sample(120));
        try (PDDocument pdf = PDDocument.load(new ByteArrayInputStream(bytes))) {
            assertTrue(pdf.getNumberOfPages() >= 3);
            String text = new PDFTextStripper().getText(pdf);
            assertTrue(text.contains("Página " + pdf.getNumberOfPages() + " de " + pdf.getNumberOfPages()));
            assertTrue(text.contains("Registro número 120"));
        }
    }

    @Test
    public void unsupportedCharactersAreReplaced() {
        assertEquals("a-b \"c\" ...", PdfReportWriter.clean("a—b “c” …"));
    }
}
