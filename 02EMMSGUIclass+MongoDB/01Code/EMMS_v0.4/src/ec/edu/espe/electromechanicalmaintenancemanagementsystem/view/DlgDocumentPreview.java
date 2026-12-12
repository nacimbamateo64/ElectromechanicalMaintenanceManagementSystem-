package ec.edu.espe.electromechanicalmaintenancemanagementsystem.view;

import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.ReportDocument;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagLayout;
import java.awt.Toolkit;
import java.awt.image.BufferedImage;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingUtilities;

/** Print preview: shows the real pages of the PDF, one at a time. */
public class DlgDocumentPreview extends JDialog {
    private final List<BufferedImage> pages;
    private final JLabel lblPage = new JLabel();
    private final JLabel lblImage = new JLabel();
    private final JButton btnPrevious = UiKit.button("< Anterior", UiKit.Kind.NEUTRAL);
    private final JButton btnNext = UiKit.button("Siguiente >", UiKit.Kind.NEUTRAL);
    private int current;

    public DlgDocumentPreview(Component parent, ReportDocument document, List<BufferedImage> pages, String suggestedName,
            Runnable onExported) {
        super(SwingUtilities.getWindowAncestor(parent), "Vista previa - " + document.getTitle(), ModalityType.APPLICATION_MODAL);
        this.pages = pages;
        JButton btnPrint = UiKit.button("Imprimir", UiKit.Kind.EXPORT);
        JButton btnPdf = UiKit.button("Exportar PDF", UiKit.Kind.SAVE);
        JButton btnClose = UiKit.button("Cerrar", UiKit.Kind.NEUTRAL);
        lblPage.setFont(Theme.FONT_UI_BOLD);
        lblPage.setForeground(Theme.NAVY);

        JPanel toolbar = new JPanel(new BorderLayout());
        toolbar.setBackground(Theme.SURFACE);
        toolbar.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.BORDER),
                BorderFactory.createEmptyBorder(8, 10, 8, 10)));
        toolbar.add(UiKit.buttonRow(btnPrevious, lblPage, btnNext), BorderLayout.WEST);
        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        right.setOpaque(false);
        right.add(btnPrint);
        right.add(btnPdf);
        right.add(btnClose);
        toolbar.add(right, BorderLayout.EAST);

        JPanel canvas = new JPanel(new GridBagLayout());
        canvas.setBackground(new Color(0x8A94A6));
        lblImage.setBorder(BorderFactory.createLineBorder(new Color(0x5B6778)));
        canvas.add(lblImage);
        JScrollPane scroll = new JScrollPane(canvas);
        scroll.getVerticalScrollBar().setUnitIncrement(24);

        getContentPane().add(toolbar, BorderLayout.NORTH);
        getContentPane().add(scroll, BorderLayout.CENTER);

        btnPrevious.addActionListener(event -> showPage(current - 1));
        btnNext.addActionListener(event -> showPage(current + 1));
        btnClose.addActionListener(event -> dispose());
        btnPrint.addActionListener(event -> DocumentOutput.print(this, document, null));
        btnPdf.addActionListener(event -> DocumentOutput.exportPdf(this, document, suggestedName, onExported));

        Dimension screen = Toolkit.getDefaultToolkit().getScreenSize();
        setSize(Math.min(980, screen.width - 60), Math.min(900, screen.height - 80));
        setLocationRelativeTo(parent);
        showPage(0);
    }

    private void showPage(int index) {
        if (pages.isEmpty()) {
            lblPage.setText("Sin páginas");
            return;
        }
        current = Math.max(0, Math.min(index, pages.size() - 1));
        lblImage.setIcon(new ImageIcon(pages.get(current)));
        lblPage.setText("  Página " + (current + 1) + " de " + pages.size() + "  ");
        btnPrevious.setEnabled(current > 0);
        btnNext.setEnabled(current < pages.size() - 1);
    }
}
