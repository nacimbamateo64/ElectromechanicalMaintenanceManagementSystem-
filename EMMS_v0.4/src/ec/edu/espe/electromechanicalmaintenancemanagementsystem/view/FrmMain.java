/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/GUIForms/JFrame.java to edit this template
 */
package ec.edu.espe.electromechanicalmaintenancemanagementsystem.view;

import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.AppUser;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.PersistenceStore;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.SystemState;

/**
 *
 * @author Nacimba Mateo, Group5, @ESPE
 */
public class FrmMain extends javax.swing.JFrame {

    private static final java.util.logging.Logger logger = java.util.logging.Logger.getLogger(FrmMain.class.getName());

    /**
     * Creates new form FrmMain
     */
    public FrmMain(SystemState state, PersistenceStore dataStore, AppUser currentUser) {
        this.state = state;
        this.dataStore = dataStore;
        this.currentUser = currentUser;
        initComponents();
        pnlSideBar.setBackground(Theme.SIDEBAR);
        pnlContent.setBackground(Theme.NAVY);
        buildSidebar();
        setSize(1240, 760);
        setLocationRelativeTo(null);
        showModule("dashboard");
    }

    private static final String[][] MODULES = {
        {"Dashboard", "dashboard"},
        {"Clientes", "clientes"},
        {"Equipos", "equipos"},
        {"Técnicos", "tecnicos"},
        {"Órdenes de trabajo", "ordenes"},
        {"Programación", "programacion"},
        {"Tareas", "tareas"},
        {"Repuestos", "repuestos"},
        {"Seguridad", "seguridad"},
        {"Historial", "historial"},
        {"Alertas", "alertas"},
        {"Reportes", "reportes"},
        {"Analítica de clientes", "analitica"}
    };

    private final java.util.Map<String, javax.swing.JButton> navButtons = new java.util.LinkedHashMap<>();
    private String selectedKey;
    private final SystemState state;
    private final PersistenceStore dataStore;
    private final AppUser currentUser;
    private final java.util.Set<String> loadedCards = new java.util.HashSet<>();
    private PnlDashBoard dashboardPanel;

    private void buildSidebar() {
        pnlSideBar.setLayout(new javax.swing.BoxLayout(pnlSideBar, javax.swing.BoxLayout.Y_AXIS));
        pnlSideBar.setBorder(javax.swing.BorderFactory.createMatteBorder(0, 0, 0, 1, Theme.NAVY_LIGHT));

        javax.swing.JLabel logo = new javax.swing.JLabel();
        javax.swing.ImageIcon icon = Theme.loadLogo(200);
        if (icon != null) {
            logo.setIcon(icon);
        } else {
            logo.setText("EMMS");
            logo.setForeground(Theme.ORANGE);
            logo.setFont(Theme.FONT_TITLE);
        }
        logo.setAlignmentX(java.awt.Component.LEFT_ALIGNMENT);
        logo.setBorder(javax.swing.BorderFactory.createEmptyBorder(20, 18, 20, 18));
        pnlSideBar.add(logo);

        for (String[] module : MODULES) {
            javax.swing.JButton button = createNavButton(module[0], module[1]);
            navButtons.put(module[1], button);
            pnlSideBar.add(button);

        }

        pnlSideBar.add(javax.swing.Box.createVerticalGlue());
        selectModule("dashboard");
    }

    private javax.swing.JButton createNavButton(String text, String key) {
        javax.swing.JButton button = new javax.swing.JButton(text);
        button.setAlignmentX(java.awt.Component.LEFT_ALIGNMENT);
        button.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        button.setMaximumSize(new java.awt.Dimension(Integer.MAX_VALUE, 42));
        button.setPreferredSize(new java.awt.Dimension(240, 42));
        button.setFocusPainted(false);
        button.setContentAreaFilled(false); // sin esto Windows ignora el color de fondo
        button.setOpaque(true);
        button.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
        paintNavButton(button, false);

        button.addActionListener(e -> showModule(key));
        button.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseEntered(java.awt.event.MouseEvent e) {
                if (!key.equals(selectedKey)) {
                    button.setBackground(Theme.NAVY_LIGHT);
                }
            }

            @Override
            public void mouseExited(java.awt.event.MouseEvent e) {
                if (!key.equals(selectedKey)) {
                    button.setBackground(Theme.SIDEBAR);
                }
            }
        });
        return button;
    }

    /**
     * Seleccionado: fondo azul claro, texto naranja y una barra naranja a la
     * izquierda.
     */
    private void paintNavButton(javax.swing.JButton button, boolean selected) {
        button.setBackground(selected ? Theme.NAVY_LIGHT : Theme.SIDEBAR);
        button.setForeground(selected ? Theme.ORANGE : Theme.MUTED);
        button.setFont(selected ? Theme.FONT_BOLD : Theme.FONT_BODY);
        button.setBorder(javax.swing.BorderFactory.createCompoundBorder(
                javax.swing.BorderFactory.createMatteBorder(0, 4, 0, 0, selected ? Theme.ORANGE : Theme.SIDEBAR),
                javax.swing.BorderFactory.createEmptyBorder(0, 18, 0, 10)));
    }

    private void selectModule(String key) {
        selectedKey = key;
        for (java.util.Map.Entry<String, javax.swing.JButton> entry : navButtons.entrySet()) {
            paintNavButton(entry.getValue(), entry.getKey().equals(key));
        }
    }

    private void showModule(String key) {
        if (!loadedCards.contains(key)) {
            pnlContent.add(createCard(key), key);
            loadedCards.add(key);
        }
        ((java.awt.CardLayout) pnlContent.getLayout()).show(pnlContent, key);
        selectModule(key);
        if (key.equals("dashboard") && dashboardPanel != null) {
            dashboardPanel.refresh();
        }
    }

        private javax.swing.JPanel createCard(String key) {
        if (key.equals("dashboard")) {
            dashboardPanel = new PnlDashBoard(state, this::showModule);
            return dashboardPanel;
        }
        if (key.equals("clientes")) {
            return new PnlClients(state, dataStore);
        }
        if (key.equals("reportes")) {
            return new PnlReports(state, dataStore);
        }
        if (key.equals("analitica")) {
            return new PnlClientAnalytics(state);
        }
        return createPlaceholder(moduleTitle(key));
    }
    

    private String moduleTitle(String key) {

        for (String[] module : MODULES) {
            if (module[1].equals(key)) {
                return module[0];
            }
        }
        return key;
    }

    /**
     * Pantalla temporal para los módulos que todavía no tienen interfaz.
     */
    private javax.swing.JPanel createPlaceholder(String title) {
        javax.swing.JPanel panel = new javax.swing.JPanel(new java.awt.GridBagLayout());
        panel.setBackground(Theme.NAVY);
        javax.swing.JLabel label = new javax.swing.JLabel("<html><div style='text-align:center'>"
                + "<span style='font-size:22px;color:#F5A301'><b>" + title + "</b></span><br><br>"
                + "<span style='color:#B7C4DA'>Este módulo se agregará en un próximo paso.</span>"
                + "</div></html>");
        panel.add(label);
        return panel;
    }

    /**
     * This method is called from within the constructor to initialize the form.
     * WARNING: Do NOT modify this code. The content of this method is always
     * regenerated by the Form Editor.
     */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        pnlSideBar = new javax.swing.JPanel();
        pnlContent = new javax.swing.JPanel();

        setDefaultCloseOperation(javax.swing.WindowConstants.EXIT_ON_CLOSE);
        setTitle("EMMS - Mantenimiento Electromecánico");

        pnlSideBar.setPreferredSize(new java.awt.Dimension(240, 600));

        javax.swing.GroupLayout pnlSideBarLayout = new javax.swing.GroupLayout(pnlSideBar);
        pnlSideBar.setLayout(pnlSideBarLayout);
        pnlSideBarLayout.setHorizontalGroup(
            pnlSideBarLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGap(0, 240, Short.MAX_VALUE)
        );
        pnlSideBarLayout.setVerticalGroup(
            pnlSideBarLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGap(0, 525, Short.MAX_VALUE)
        );

        getContentPane().add(pnlSideBar, java.awt.BorderLayout.LINE_START);

        pnlContent.setLayout(new java.awt.CardLayout());
        getContentPane().add(pnlContent, java.awt.BorderLayout.CENTER);

        pack();
    }// </editor-fold>//GEN-END:initComponents


    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JPanel pnlContent;
    private javax.swing.JPanel pnlSideBar;
    // End of variables declaration//GEN-END:variables
}
