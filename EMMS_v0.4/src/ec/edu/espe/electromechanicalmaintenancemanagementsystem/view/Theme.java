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
