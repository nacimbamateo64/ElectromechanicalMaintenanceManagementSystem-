package ec.edu.espe.electromechanicalmaintenancemanagementsystem.view;

import java.awt.Color;

/**
 * Colours and fonts of EMMS. Since v0.5 the palette is SOFT and low-saturation (slate blue,
 * sage green, muted brick) so it does not tire the eyes: no bright yellow or orange.
 *
 * @author Nacimba Mateo, Group5, @ESPE
 */
public final class Theme {

    // ---- Dark header, splash and login ----
    public static final Color NAVY = new Color(0x1E2B3C);       // fondo oscuro (pizarra)
    public static final Color NAVY_LIGHT = new Color(0x2B3A4E); // paneles / campos sobre fondo oscuro
    public static final Color ACCENT = new Color(0x8EA4BF);     // acento suave (azul acero claro)
    public static final Color WHITE = new Color(0xF2F5FA);      // texto principal sobre fondo oscuro
    public static final Color MUTED = new Color(0xB4BFCD);      // texto secundario sobre fondo oscuro
    public static final Color SIDEBAR = new Color(0x182433);    // fondo más oscuro

    // ---- Light work area of the main window (FrmMain and the internal panels) ----
    public static final Color BACKGROUND = new Color(0xF4F5F7);   // fondo del área de trabajo
    public static final Color SURFACE = Color.WHITE;               // paneles y formularios
    public static final Color BORDER = new Color(0xDDE1E6);        // bordes suaves
    public static final Color TEXT = new Color(0x2B2F36);          // texto principal
    public static final Color TEXT_MUTED = new Color(0x606A78);    // texto secundario
    public static final Color TABLE_HEADER = new Color(0xECEFF3);
    public static final Color TABLE_STRIPE = new Color(0xF8F9FA);
    public static final Color SELECTION = new Color(0xDCE3EC);
    public static final Color HOVER = new Color(0xF0F2F5);
    public static final Color BLUE = new Color(0x4A6785);          // Nuevo / Buscar (azul acero)
    public static final Color GREEN = new Color(0x4E7A62);         // Guardar (verde salvia)
    public static final Color TEAL = new Color(0x4F7C82);          // Actualizar (verde azulado apagado)
    public static final Color RED = new Color(0x9A4B48);           // Eliminar (ladrillo suave)
    public static final Color GRAY = new Color(0x737B87);          // Limpiar / Cancelar
    public static final Color DISABLED = new Color(0xB8BEC6);      // botones deshabilitados
    public static final Color STATUS_PENDING_BG = new Color(0xF2EEE6);
    public static final Color STATUS_PENDING_FG = new Color(0x6E5B3E);
    public static final Color STATUS_PROGRESS_BG = new Color(0xE4EAF1);
    public static final Color STATUS_PROGRESS_FG = new Color(0x3C5675);
    public static final Color STATUS_DONE_BG = new Color(0xE3EEE7);
    public static final Color STATUS_DONE_FG = new Color(0x3F6B50);
    public static final Color STATUS_CANCEL_BG = new Color(0xF1F2F4);
    public static final Color STATUS_CANCEL_FG = new Color(0x535B66);
    public static final Color STATUS_ALERT_BG = new Color(0xF4E6E5);
    public static final Color STATUS_ALERT_FG = new Color(0x8A4542);
    public static final java.awt.Font FONT_UI = new java.awt.Font("Segoe UI", java.awt.Font.PLAIN, 13);
    public static final java.awt.Font FONT_UI_BOLD = new java.awt.Font("Segoe UI", java.awt.Font.BOLD, 13);
    public static final java.awt.Font FONT_SMALL = new java.awt.Font("Segoe UI", java.awt.Font.PLAIN, 12);
    public static final java.awt.Font FONT_MODULE_TITLE = new java.awt.Font("Segoe UI", java.awt.Font.BOLD, 20);
    public static final java.awt.Font FONT_SECTION = new java.awt.Font("Segoe UI", java.awt.Font.BOLD, 14);
    public static final java.awt.Font FONT_KPI = new java.awt.Font("Segoe UI", java.awt.Font.BOLD, 24);

    public static final java.awt.Font FONT_TITLE = new java.awt.Font("Segoe UI", java.awt.Font.BOLD, 24);
    public static final java.awt.Font FONT_BODY = new java.awt.Font("Segoe UI", java.awt.Font.PLAIN, 14);
    public static final java.awt.Font FONT_BOLD = new java.awt.Font("Segoe UI", java.awt.Font.BOLD, 14);

    
    public static javax.swing.ImageIcon loadLogo(int width) {
        java.net.URL url = Theme.class.getResource(
                "/ec/edu/espe/electromechanicalmaintenancemanagementsystem/resources/logo_emms.png");
        if (url == null) {
            System.err.println("Logo no encontrado: resources/logo_emms.png");
            return null;
        }
        javax.swing.ImageIcon icon = new javax.swing.ImageIcon(url);
        return new javax.swing.ImageIcon(
                icon.getImage().getScaledInstance(width, -1, java.awt.Image.SCALE_SMOOTH));
    }

    private Theme() {
    }
}
