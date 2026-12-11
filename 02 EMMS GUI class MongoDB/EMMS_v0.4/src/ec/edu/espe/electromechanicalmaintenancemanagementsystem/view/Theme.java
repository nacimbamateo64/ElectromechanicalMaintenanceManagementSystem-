/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package ec.edu.espe.electromechanicalmaintenancemanagementsystem.view;

import java.awt.Color;

/**
 *
 * @author Nacimba Mateo, Group5, @ESPE
 */
public final class Theme {

    public static final Color NAVY = new Color(0x0F1F36);       // fondo principal
    public static final Color NAVY_LIGHT = new Color(0x1B2F4D); // paneles / campos
    public static final Color ORANGE = new Color(0xF5A301);     // acento
    public static final Color WHITE = new Color(0xF2F5FA);      // texto principal
    public static final Color MUTED = new Color(0xB7C4DA);      // texto secundario
    public static final Color SIDEBAR = new Color(0x0A1626);     // menú lateral (más oscuro)

    // ---- Light work area of the main window (FrmMain and the internal panels) ----
    public static final Color BACKGROUND = new Color(0xF3F5F8);   // fondo del área de trabajo
    public static final Color SURFACE = Color.WHITE;               // paneles y formularios
    public static final Color BORDER = new Color(0xDCE2EA);        // bordes suaves
    public static final Color TEXT = new Color(0x1F2937);          // texto principal
    public static final Color TEXT_MUTED = new Color(0x5B6778);    // texto secundario
    public static final Color TABLE_HEADER = new Color(0xE8EDF4);
    public static final Color TABLE_STRIPE = new Color(0xF7F9FC);
    public static final Color SELECTION = new Color(0xD6E4F5);
    public static final Color HOVER = new Color(0xEEF3FA);
    public static final Color BLUE = new Color(0x1F5FAE);          // Nuevo / Buscar
    public static final Color GREEN = new Color(0x1E7A46);         // Guardar
    public static final Color AMBER = new Color(0xC7780A);         // Actualizar (naranja discreto)
    public static final Color RED = new Color(0xB42318);           // Eliminar
    public static final Color GRAY = new Color(0x667085);          // Limpiar / Cancelar
    public static final Color STATUS_PENDING_BG = new Color(0xFEF3C7);
    public static final Color STATUS_PENDING_FG = new Color(0x92400E);
    public static final Color STATUS_PROGRESS_BG = new Color(0xDBEAFE);
    public static final Color STATUS_PROGRESS_FG = new Color(0x1E40AF);
    public static final Color STATUS_DONE_BG = new Color(0xDCFCE7);
    public static final Color STATUS_DONE_FG = new Color(0x166534);
    public static final Color STATUS_CANCEL_BG = new Color(0xF2F4F7);
    public static final Color STATUS_CANCEL_FG = new Color(0x475467);
    public static final Color STATUS_ALERT_BG = new Color(0xFEE4E2);
    public static final Color STATUS_ALERT_FG = new Color(0x912018);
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
            System.out.println("LOGO NO ENCONTRADO: revisa resources/logo_emms.png");
            return null;
        }
        javax.swing.ImageIcon icon = new javax.swing.ImageIcon(url);
        return new javax.swing.ImageIcon(
                icon.getImage().getScaledInstance(width, -1, java.awt.Image.SCALE_SMOOTH));
    }

    private Theme() {
    }
}
