package ec.edu.espe.electromechanicalmaintenancemanagementsystem.view;

import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.PdfReportWriter;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.ReportDocument;
import java.awt.Component;
import java.awt.Desktop;
import java.awt.image.BufferedImage;
import java.awt.print.PrinterAbortException;
import java.awt.print.PrinterException;
import java.awt.print.PrinterJob;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import javax.print.PrintService;
import javax.swing.JFileChooser;
import javax.swing.JOptionPane;
import javax.swing.filechooser.FileNameExtensionFilter;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageable;

/**
 * The three ways to get a document out of EMMS, independent of each other:
 * export to a PDF file (JFileChooser), print (PrinterJob) and preview on screen.
 */
public final class DocumentOutput {
    private static File lastFolder = new File(System.getProperty("user.home"));

    private DocumentOutput() {
    }

    /** Asks where to save the PDF, writes it and offers to open it. */
    public static void exportPdf(Component parent, ReportDocument document, String suggestedName, Runnable onDone) {
        JFileChooser chooser = new JFileChooser(lastFolder);
        chooser.setDialogTitle("Guardar documento PDF");
        chooser.setFileFilter(new FileNameExtensionFilter("Documento PDF (*.pdf)", "pdf"));
        chooser.setSelectedFile(new File(lastFolder, safeName(suggestedName) + ".pdf"));
        if (chooser.showSaveDialog(parent) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File chosen = chooser.getSelectedFile();
        File file = chosen.getName().toLowerCase().endsWith(".pdf") ? chosen
                : new File(chosen.getParentFile(), chosen.getName() + ".pdf");
        if (file.exists() && JOptionPane.showConfirmDialog(parent, "El archivo " + file.getName()
                + " ya existe. ¿Desea reemplazarlo?", "Confirmar", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
            return;
        }
        lastFolder = file.getParentFile();
        BackgroundTask.run(parent, "Generando PDF...", () -> {
            try {
                PdfReportWriter.write(document, file);
            } catch (IOException exception) {
                throw new IllegalStateException("No se pudo exportar el PDF: " + exception.getMessage(), exception);
            }
            return file;
        }, written -> {
            if (onDone != null) {
                onDone.run();
            }
            int answer = JOptionPane.showConfirmDialog(parent, "PDF generado correctamente:\n" + written.getAbsolutePath()
                    + "\n\n¿Desea abrir el documento ahora?", "Exportación completada", JOptionPane.YES_NO_OPTION,
                    JOptionPane.INFORMATION_MESSAGE);
            if (answer == JOptionPane.YES_OPTION) {
                open(parent, written);
            }
        });
    }

    /** Prints the document with the system print dialog (the user can cancel). */
    public static void print(Component parent, ReportDocument document, Runnable onDone) {
        PrintService[] services = PrinterJob.lookupPrintServices();
        if (services.length == 0) {
            JOptionPane.showMessageDialog(parent, "No se encontró ninguna impresora instalada.\n"
                    + "Puede usar \"Exportar PDF\" y luego imprimir el archivo.", "Impresión", JOptionPane.WARNING_MESSAGE);
            return;
        }
        BackgroundTask.run(parent, "Preparando impresión...", () -> PdfReportWriter.toBytes(document), bytes -> {
            PrinterJob job = PrinterJob.getPrinterJob();
            job.setJobName(document.getTitle());
            PDDocument pdf;
            try {
                pdf = PDDocument.load(new ByteArrayInputStream(bytes));
                job.setPageable(new PDPageable(pdf, job));
            } catch (IOException | PrinterException exception) {
                BackgroundTask.showError(parent, new IllegalStateException("No se pudo preparar la impresión: "
                        + exception.getMessage(), exception));
                return;
            }
            if (!job.printDialog()) {
                closeQuietly(pdf);
                JOptionPane.showMessageDialog(parent, "Impresión cancelada por el usuario.", "Impresión",
                        JOptionPane.INFORMATION_MESSAGE);
                return;
            }
            BackgroundTask.run(parent, "Enviando a la impresora...", () -> {
                try {
                    job.print();
                } catch (PrinterAbortException exception) {
                    throw new IllegalStateException("La impresión fue cancelada.", exception);
                } catch (PrinterException exception) {
                    throw new IllegalStateException("No se pudo imprimir: " + exception.getMessage(), exception);
                } finally {
                    closeQuietly(pdf);
                }
                return null;
            }, ignored -> {
                if (onDone != null) {
                    onDone.run();
                }
                JOptionPane.showMessageDialog(parent, "Documento enviado a la impresora.", "Impresión",
                        JOptionPane.INFORMATION_MESSAGE);
            });
        });
    }

    /** Shows the pages exactly as they will be printed or exported. */
    public static void preview(Component parent, ReportDocument document, String suggestedName, Runnable onExported) {
        BackgroundTask.run(parent, "Generando vista previa...", () -> renderPages(document), pages ->
                new DlgDocumentPreview(parent, document, pages, suggestedName, onExported).setVisible(true));
    }

    /** Renders every page of the PDF as an image (Apache PDFBox). */
    public static List<BufferedImage> renderPages(ReportDocument document) throws IOException {
        List<BufferedImage> images = new ArrayList<>();
        try (PDDocument pdf = PDDocument.load(new ByteArrayInputStream(PdfReportWriter.toBytes(document)))) {
            for (Object page : pdf.getDocumentCatalog().getAllPages()) {
                images.add(((PDPage) page).convertToImage(BufferedImage.TYPE_INT_RGB, 96));
            }
        }
        return images;
    }

    private static void open(Component parent, File file) {
        try {
            if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.OPEN)) {
                Desktop.getDesktop().open(file);
            } else {
                JOptionPane.showMessageDialog(parent, "Abra el archivo manualmente: " + file.getAbsolutePath());
            }
        } catch (IOException exception) {
            JOptionPane.showMessageDialog(parent, "No se pudo abrir el PDF automáticamente: " + exception.getMessage(),
                    "Aviso", JOptionPane.WARNING_MESSAGE);
        }
    }

    private static void closeQuietly(PDDocument pdf) {
        try {
            pdf.close();
        } catch (IOException exception) {
            System.err.println("No se pudo cerrar el documento de impresión: " + exception.getMessage());
        }
    }

    private static String safeName(String name) {
        return name.replaceAll("[^A-Za-z0-9._-]+", "_");
    }
}
