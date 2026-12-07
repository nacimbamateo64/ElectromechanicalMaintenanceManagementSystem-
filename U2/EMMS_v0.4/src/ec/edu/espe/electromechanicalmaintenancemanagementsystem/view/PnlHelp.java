package ec.edu.espe.electromechanicalmaintenancemanagementsystem.view;

import ec.edu.espe.electromechanicalmaintenancemanagementsystem.controller.AppContext;
import java.awt.BorderLayout;
import java.awt.Desktop;
import java.io.File;
import java.io.IOException;
import javax.swing.JButton;
import javax.swing.JEditorPane;
import javax.swing.JOptionPane;
import javax.swing.JPanel;

/** Quick user guide inside the application and access to the full PDF manual. */
public class PnlHelp extends ModulePanel {
    public static final String MANUAL_PATH = "docs/Manual_Usuario_EMMS.pdf";

    public PnlHelp(AppContext context) {
        super(context, "Manual de usuario", "Guía rápida de uso. El manual completo se encuentra en " + MANUAL_PATH + ".");
        JEditorPane text = new JEditorPane("text/html", html());
        text.setEditable(false);
        text.setCaretPosition(0);
        JButton btnOpen = UiKit.button("Abrir manual completo (PDF)", UiKit.Kind.EXPORT);
        btnOpen.addActionListener(event -> openManual());
        JPanel card = UiKit.card();
        card.add(UiKit.buttonRow(btnOpen), BorderLayout.NORTH);
        card.add(UiKit.scroll(text), BorderLayout.CENTER);
        setContent(card);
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

    private static String html() {
        return "<html><body style='font-family:Segoe UI,sans-serif;font-size:11px;color:#1F2937;margin:8px'>"
                + "<h2 style='color:#0F1F36'>Uso básico de EMMS</h2>"
                + "<h3 style='color:#1B2F4D'>1. Navegación</h3><p>Use la barra de menús (Archivo, Inicio, Gestión, Mantenimiento, "
                + "Inventario, Facturación y costos, Reportes, Administración, Ayuda). Cada opción abre un módulo en la misma ventana. "
                + "Atajos: Ctrl+1 Panel principal, Ctrl+2 Clientes, Ctrl+3 Equipos, Ctrl+4 Técnicos, Ctrl+O Órdenes, "
                + "Ctrl+I Repuestos, Ctrl+B Comprobantes, Ctrl+R Reportes, F1 Manual, Ctrl+Shift+L Cerrar sesión.</p>"
                + "<h3 style='color:#1B2F4D'>2. Registros (CRUD)</h3><p><b>Nuevo</b> limpia el formulario, <b>Guardar</b> registra, "
                + "seleccione una fila para <b>Actualizar</b> o <b>Eliminar</b> (se pide confirmación). <b>Buscar</b> filtra por ID, "
                + "nombre u otros datos y <b>Refrescar</b> vuelve a leer MongoDB Atlas.</p>"
                + "<h3 style='color:#1B2F4D'>3. Orden de mantenimiento</h3><ol><li>Mantenimiento &gt; Órdenes de trabajo &gt; "
                + "<b>Nueva orden</b>.</li><li>Seleccione cliente, equipo del cliente, servicio (precio automático), técnico disponible "
                + "y prioridad; pulse <b>Crear orden</b>.</li><li>Pestaña <b>Tareas</b>: agregue tareas y márquelas completadas.</li>"
                + "<li>Pestaña <b>Repuestos y costos</b>: agregue repuestos (se verifica el stock), mano de obra adicional, descuento "
                + "e impuesto; el total se recalcula al escribir. Pulse <b>Guardar costos</b>.</li><li><b>Finalizar orden</b>: descuenta "
                + "el inventario una sola vez, libera al técnico y registra el historial.</li></ol>"
                + "<h3 style='color:#1B2F4D'>4. Comprobantes</h3><p>Facturación y costos &gt; Generación de comprobantes: seleccione "
                + "una orden completada, la forma de pago y pulse <b>Generar comprobante</b>. Cada orden admite un solo comprobante. "
                + "Las cotizaciones (proformas) pueden generarse para órdenes abiertas.</p>"
                + "<h3 style='color:#1B2F4D'>5. Reportes, PDF e impresión</h3><p>Elija el reporte y los filtros, pulse <b>Generar "
                + "reporte</b>. <b>Vista previa</b> muestra las páginas, <b>Imprimir</b> abre el diálogo de impresión y "
                + "<b>Exportar PDF</b> pide la carpeta y el nombre del archivo.</p>"
                + "<h3 style='color:#1B2F4D'>6. Problemas frecuentes</h3><ul><li><b>Error de conexión con MongoDB Atlas</b>: verifique "
                + "internet y la variable de entorno MONGODB_URI; use Administración &gt; Estado de conexión.</li>"
                + "<li><b>Permisos insuficientes</b>: su rol no habilita esa operación.</li><li><b>Stock insuficiente</b>: registre una "
                + "entrada en Inventario &gt; Control de existencias.</li><li><b>No se puede finalizar</b>: complete las tareas "
                + "obligatorias y asigne un técnico.</li></ul></body></html>";
    }

    @Override
    public void refreshData() {
        // static content
    }
}
