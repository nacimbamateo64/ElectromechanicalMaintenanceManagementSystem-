package ec.edu.espe.electromechanicalmaintenancemanagementsystem.view;

import ec.edu.espe.electromechanicalmaintenancemanagementsystem.controller.AppContext;
import java.awt.Desktop;
import java.io.File;
import java.io.IOException;
import javax.swing.JOptionPane;

/**
 * Quick user guide inside the application and access to the full PDF manual.
 * <p>
 * Screen designed with the NetBeans GUI builder (FrmHelp.form). Every button only calls its
 * method; the logic of the module is in the methods of this class and in the controller.
 *
 * @author Nacimba Mateo, Group5, @ESPE
 */
public class FrmHelp extends ModuleForm {

    public static final String MANUAL_PATH = "docs/Manual_Usuario_EMMS.pdf";

    public FrmHelp(AppContext context) {
        super(context);
        initComponents();
        configureComponents();
    }

    /** Style and content that the designer cannot express (hover colours, guide text). */
    private void configureComponents() {
        UiKit.styleButton(btnOpenManual, UiKit.Kind.EXPORT);
        scrManual.getViewport().setBackground(Theme.SURFACE);
        edpManual.setText(guideHtml());
        edpManual.setCaretPosition(0);
    }

    private void openManual() {
        File manual = new File(MANUAL_PATH);
        if (!manual.exists()) {
            warn("No se encontró el archivo " + manual.getAbsolutePath());
            return;
        }
        try {
            Desktop.getDesktop().open(manual);
        } catch (IOException | UnsupportedOperationException exception) {
            JOptionPane.showMessageDialog(this, "No se pudo abrir el manual: " + exception.getMessage(), "Aviso",
                    JOptionPane.WARNING_MESSAGE);
        }
    }

    private static String guideHtml() {
        return "<html><body style='font-family:Segoe UI,sans-serif;font-size:11px;color:#2B2F36;margin:8px'>"
                + "<h2 style='color:#1E2B3C'>Uso básico de EMMS</h2>"
                + "<h3 style='color:#2B3A4E'>1. Navegación</h3><p>Use la barra de menús (Archivo, Inicio, Gestión, Mantenimiento, "
                + "Inventario, Facturación y costos, Reportes, Administración, Ayuda). Cada opción abre un módulo en la misma ventana. "
                + "Atajos: Ctrl+1 Panel principal, Ctrl+2 Clientes, Ctrl+3 Equipos, Ctrl+4 Técnicos, Ctrl+O Órdenes, "
                + "Ctrl+I Repuestos, Ctrl+B Comprobantes, Ctrl+F Facturas, Ctrl+R Reportes, F1 Manual, Ctrl+Shift+L Cerrar sesión.</p>"
                + "<p>Los botones de la barra superior funcionan como en el navegador: <b>Atrás</b> (Alt+Flecha izquierda) y "
                + "<b>Adelante</b> (Alt+Flecha derecha) recorren los módulos visitados y <b>Actualizar</b> (F5) vuelve a leer "
                + "MongoDB Atlas sin salir del módulo. Un botón gris indica que no hay a dónde ir.</p>"
                + "<h3 style='color:#2B3A4E'>2. Registros (CRUD)</h3><p><b>Nuevo</b> limpia el formulario, <b>Guardar</b> registra, "
                + "seleccione una fila para <b>Actualizar</b> o <b>Eliminar</b> (se pide confirmación). <b>Buscar</b> filtra por ID, "
                + "nombre u otros datos y <b>Refrescar</b> vuelve a leer MongoDB Atlas.</p>"
                + "<h3 style='color:#2B3A4E'>3. Orden de mantenimiento</h3><ol><li>Mantenimiento &gt; Órdenes de trabajo &gt; "
                + "<b>Nueva orden</b>.</li><li>Seleccione cliente, equipo del cliente, servicio (precio automático), técnico disponible "
                + "y prioridad; pulse <b>Crear orden</b>.</li><li>Pestaña <b>Tareas</b>: agregue tareas y márquelas completadas.</li>"
                + "<li>Pestaña <b>Repuestos y costos</b>: agregue repuestos (se verifica el stock), mano de obra adicional, descuento "
                + "e impuesto; el total se recalcula al escribir. Pulse <b>Guardar costos</b>.</li><li><b>Finalizar orden</b>: descuenta "
                + "el inventario una sola vez, libera al técnico y registra el historial.</li></ol>"
                + "<h3 style='color:#2B3A4E'>4. Comprobantes</h3><p>Facturación y costos &gt; Generación de comprobantes: seleccione "
                + "una orden completada, la forma de pago y pulse <b>Generar comprobante</b>. Cada orden admite un solo comprobante. "
                + "Las cotizaciones (proformas) pueden generarse para órdenes abiertas.</p>"
                + "<p><b>Facturas con IVA</b> (Facturación y costos &gt; Facturas con IVA): elija el cliente, marque una o varias "
                + "órdenes completadas que aún no se han cobrado y pulse <b>Emitir factura</b>. Se muestran el subtotal sin IVA, "
                + "el descuento, el subtotal gravado con IVA, el IVA (15 % por defecto) y el total. Las órdenes quedan marcadas "
                + "como facturadas; la factura aparece en el Historial de comprobantes para verla, exportarla a PDF o imprimirla.</p>"
                + "<h3 style='color:#2B3A4E'>5. Reportes, PDF e impresión</h3><p>Elija el reporte y los filtros, pulse <b>Generar "
                + "reporte</b>. <b>Vista previa</b> muestra las páginas, <b>Imprimir</b> abre el diálogo de impresión y "
                + "<b>Exportar PDF</b> pide la carpeta y el nombre del archivo.</p>"
                + "<h3 style='color:#2B3A4E'>6. Problemas frecuentes</h3><ul><li><b>Error de conexión con MongoDB Atlas</b>: verifique "
                + "internet y la variable de entorno MONGODB_URI (o la cadena guardada en ~/.emms/config.properties); use Administración "
                + "&gt; Estado de conexión.</li>"
                + "<li><b>Permisos insuficientes</b>: su rol no habilita esa operación.</li><li><b>Stock insuficiente</b>: registre una "
                + "entrada en Inventario &gt; Control de existencias.</li><li><b>No se puede finalizar</b>: complete las tareas "
                + "obligatorias y asigne un técnico.</li></ul></body></html>";
    }

    @Override
    public void refreshData() {
        // static content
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
        pnlHelpCard = new javax.swing.JPanel();
        pnlHelpToolbar = new javax.swing.JPanel();
        btnOpenManual = new javax.swing.JButton();
        scrManual = new javax.swing.JScrollPane();
        edpManual = new javax.swing.JEditorPane();

        setBackground(new java.awt.Color(244, 245, 247));
        setBorder(javax.swing.BorderFactory.createEmptyBorder(14, 18, 14, 18));
        setLayout(new java.awt.BorderLayout(0, 12));

        pnlHeader.setOpaque(false);
        pnlHeader.setLayout(new java.awt.BorderLayout());

        pnlTitles.setOpaque(false);
        pnlTitles.setLayout(new javax.swing.BoxLayout(pnlTitles, javax.swing.BoxLayout.Y_AXIS));

        lblTitle.setFont(new java.awt.Font("Segoe UI", 1, 20)); // NOI18N
        lblTitle.setForeground(new java.awt.Color(30, 43, 60));
        lblTitle.setText("Manual de usuario");
        pnlTitles.add(lblTitle);

        lblDescription.setForeground(new java.awt.Color(96, 106, 120));
        lblDescription.setText("Guía rápida de uso. El manual completo se encuentra en docs/Manual_Usuario_EMMS.pdf.");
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

        pnlHelpCard.setBackground(new java.awt.Color(255, 255, 255));
        pnlHelpCard.setBorder(javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(221, 225, 230)), javax.swing.BorderFactory.createEmptyBorder(12, 14, 12, 14)));
        pnlHelpCard.setLayout(new java.awt.BorderLayout(0, 8));

        pnlHelpToolbar.setOpaque(false);
        pnlHelpToolbar.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 6, 0));

        btnOpenManual.setBackground(new java.awt.Color(30, 43, 60));
        btnOpenManual.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        btnOpenManual.setForeground(new java.awt.Color(255, 255, 255));
        btnOpenManual.setText("Abrir manual completo (PDF)");
        btnOpenManual.setBorder(javax.swing.BorderFactory.createEmptyBorder(7, 14, 7, 14));
        btnOpenManual.setBorderPainted(false);
        btnOpenManual.setContentAreaFilled(false);
        btnOpenManual.setFocusPainted(false);
        btnOpenManual.setOpaque(true);
        btnOpenManual.addActionListener(this::btnOpenManualActionPerformed);
        pnlHelpToolbar.add(btnOpenManual);

        pnlHelpCard.add(pnlHelpToolbar, java.awt.BorderLayout.PAGE_START);

        scrManual.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(221, 225, 230)));

        edpManual.setContentType("text/html"); // NOI18N
        edpManual.setEditable(false);
        scrManual.setViewportView(edpManual);

        pnlHelpCard.add(scrManual, java.awt.BorderLayout.CENTER);

        add(pnlHelpCard, java.awt.BorderLayout.CENTER);
    }// </editor-fold>//GEN-END:initComponents

    private void btnOpenManualActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnOpenManualActionPerformed
        openManual();
    }//GEN-LAST:event_btnOpenManualActionPerformed

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnOpenManual;
    private javax.swing.JEditorPane edpManual;
    private javax.swing.JLabel lblDescription;
    private javax.swing.JLabel lblRecordCount;
    private javax.swing.JLabel lblTitle;
    private javax.swing.JPanel pnlHeader;
    private javax.swing.JPanel pnlHelpCard;
    private javax.swing.JPanel pnlHelpToolbar;
    private javax.swing.JPanel pnlRecordCountHolder;
    private javax.swing.JPanel pnlTitles;
    private javax.swing.JScrollPane scrManual;
    // End of variables declaration//GEN-END:variables
}
