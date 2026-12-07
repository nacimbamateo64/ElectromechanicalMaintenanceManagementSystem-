package ec.edu.espe.electromechanicalmaintenancemanagementsystem.view;

import ec.edu.espe.electromechanicalmaintenancemanagementsystem.controller.AppContext;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.controller.AuthController;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.AppUser;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.MongoConnection;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.MongoDataStore;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.Permission;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.PersistenceStore;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.ReportType;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.SystemState;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.UserStore;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagLayout;
import java.awt.Toolkit;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JMenu;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JProgressBar;
import javax.swing.SwingWorker;
import javax.swing.UIManager;

/**
 * Main window of EMMS. Navigation is done with a real menu bar (JMenuBar, JMenu, JMenuItem,
 * submenus, mnemonics and keyboard shortcuts, designed in FrmMain.form) and every module is
 * shown inside this single window with a CardLayout. The role of the user decides which menu
 * options are visible; the controllers check the permissions again before every operation.
 *
 * @author Nacimba Mateo, Group5, @ESPE
 */
public class FrmMain extends javax.swing.JFrame implements Navigator {

    private static final java.util.logging.Logger logger = java.util.logging.Logger.getLogger(FrmMain.class.getName());
    private static final String CARD_LOADING = "loading";
    private static final String CARD_ERROR = "error";

    private final SystemState legacyState;
    private final PersistenceStore legacyStore;
    private final AppUser currentUser;
    private final UserStore userStore = new UserStore(Path.of("data"));
    private AppContext context;
    private final Map<String, ModulePanel> cards = new HashMap<>();
    private final Map<String, JMenuItem> menuItems = new LinkedHashMap<>();
    private final JLabel lblModule = new JLabel("Inicio");
    private final JLabel lblStatus = new JLabel("Listo");
    private final JLabel lblConnection = new JLabel();
    private final JLabel lblErrorMessage = new JLabel();
    private String currentCard;

    /** Creates the main window after a successful login (same signature used by FrmLogin). */
    public FrmMain(SystemState state, PersistenceStore dataStore, AppUser currentUser) {
        this.legacyState = state;
        this.legacyStore = dataStore;
        this.currentUser = currentUser;
        configureLookAndFeelDefaults();
        initComponents();
        registerMenuItems();
        styleMenuBar();
        buildHeader();
        buildStatusBar();
        buildFixedCards();
        ImageIcon icon = Theme.loadLogo(64);
        if (icon != null) {
            setIconImage(icon.getImage());
        }
        Dimension screen = Toolkit.getDefaultToolkit().getScreenSize();
        setSize(Math.min(1366, screen.width), Math.min(768, screen.height - 40));
        setLocationRelativeTo(null);
        if (screen.width <= 1440) {
            setExtendedState(MAXIMIZED_BOTH);
        }
        BackgroundTask.setStatusListener(text -> javax.swing.SwingUtilities.invokeLater(() -> lblStatus.setText(text)));
        loadDataFromAtlas();
    }

    private void registerMenuItems() {
        menuItems.put("logout", mniLogout);
        menuItems.put("exit", mniExit);
        menuItems.put("dashboard", mniDashboard);
        menuItems.put("alerts", mniSystemAlerts);
        menuItems.put("clients", mniClients);
        menuItems.put("equipment", mniEquipment);
        menuItems.put("technicians", mniTechnicians);
        menuItems.put("workOrders", mniWorkOrders);
        menuItems.put("schedules", mniSchedules);
        menuItems.put("tasks", mniTasks);
        menuItems.put("history", mniHistory);
        menuItems.put("safety", mniSafety);
        menuItems.put("parts", mniParts);
        menuItems.put("stock", mniStock);
        menuItems.put("stockAlerts", mniStockAlerts);
        menuItems.put("catalog", mniCatalog);
        menuItems.put("quotes", mniQuotes);
        menuItems.put("vouchers", mniVouchers);
        menuItems.put("voucherHistory", mniVoucherHistory);
        menuItems.put("reportClients", mniReportClients);
        menuItems.put("reportEquipment", mniReportEquipment);
        menuItems.put("reportOrders", mniReportOrders);
        menuItems.put("reportMaintenance", mniReportMaintenance);
        menuItems.put("reportInventory", mniReportInventory);
        menuItems.put("reportFinancial", mniReportFinancial);
        menuItems.put("reportClientAnalysis", mniReportClientAnalysis);
        menuItems.put("users", mniUsers);
        menuItems.put("roles", mniRoles);
        menuItems.put("connection", mniConnection);
        menuItems.put("manual", mniManual);
        menuItems.put("about", mniAbout);
    }

    // ------------------------------------------------------------------ layout of the window

    private void styleMenuBar() {
        mnbMain.setBackground(Theme.SURFACE);
        mnbMain.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.BORDER));
        for (int i = 0; i < mnbMain.getMenuCount(); i++) {
            styleMenu(mnbMain.getMenu(i));
        }
    }

    private void styleMenu(JMenu menu) {
        menu.setFont(Theme.FONT_UI);
        menu.setForeground(Theme.TEXT);
        for (Component component : menu.getMenuComponents()) {
            if (component instanceof JMenu submenu) {
                styleMenu(submenu);
            } else if (component instanceof JMenuItem item) {
                item.setFont(Theme.FONT_UI);
            }
        }
    }

    private void buildHeader() {
        pnlHeader.setBackground(Theme.NAVY);
        pnlHeader.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(0, 0, 3, 0, Theme.ORANGE),
                BorderFactory.createEmptyBorder(6, 14, 6, 16)));
        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        left.setOpaque(false);
        JLabel logo = new JLabel();
        ImageIcon icon = Theme.loadLogo(96);
        if (icon != null) {
            logo.setIcon(icon);
        } else {
            logo.setText("EMMS");
            logo.setFont(Theme.FONT_TITLE);
            logo.setForeground(Theme.ORANGE);
        }
        left.add(logo);
        JPanel titles = new JPanel();
        titles.setOpaque(false);
        titles.setLayout(new BoxLayout(titles, BoxLayout.Y_AXIS));
        JLabel system = new JLabel("Sistema de Gestión de Mantenimiento Electromecánico");
        system.setFont(Theme.FONT_SMALL);
        system.setForeground(Theme.MUTED);
        lblModule.setFont(Theme.FONT_SECTION);
        lblModule.setForeground(Theme.WHITE);
        titles.add(system);
        titles.add(lblModule);
        left.add(titles);

        JPanel right = new JPanel();
        right.setOpaque(false);
        right.setLayout(new BoxLayout(right, BoxLayout.Y_AXIS));
        JLabel user = new JLabel(currentUser.getFullName().isBlank() ? currentUser.getUsername()
                : currentUser.getDisplayName() + "  (" + currentUser.getUsername() + ")");
        user.setFont(Theme.FONT_UI_BOLD);
        user.setForeground(Theme.WHITE);
        user.setAlignmentX(Component.RIGHT_ALIGNMENT);
        JLabel role = new JLabel("Rol: " + currentUser.getRoleType().getLabel());
        role.setFont(Theme.FONT_SMALL);
        role.setForeground(Theme.ORANGE);
        role.setAlignmentX(Component.RIGHT_ALIGNMENT);
        right.add(user);
        right.add(role);
        pnlHeader.add(left, BorderLayout.WEST);
        pnlHeader.add(right, BorderLayout.EAST);
    }

    private void buildStatusBar() {
        pnlStatusBar.setBackground(Theme.SURFACE);
        pnlStatusBar.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, Theme.BORDER),
                BorderFactory.createEmptyBorder(4, 14, 4, 14)));
        lblStatus.setFont(Theme.FONT_SMALL);
        lblStatus.setForeground(Theme.TEXT_MUTED);
        lblConnection.setFont(Theme.FONT_SMALL);
        JLabel date = new JLabel("   |   " + LocalDate.now() + "   |   EMMS v0.4");
        date.setFont(Theme.FONT_SMALL);
        date.setForeground(Theme.TEXT_MUTED);
        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        right.setOpaque(false);
        right.add(lblConnection);
        right.add(date);
        pnlStatusBar.add(lblStatus, BorderLayout.WEST);
        pnlStatusBar.add(right, BorderLayout.EAST);
        setConnectionStatus(null);
    }

    private void setConnectionStatus(Boolean connected) {
        if (connected == null) {
            lblConnection.setText("MongoDB Atlas: conectando...");
            lblConnection.setForeground(Theme.TEXT_MUTED);
        } else if (connected) {
            lblConnection.setText("● MongoDB Atlas: conectado (" + MongoConnection.DATABASE_NAME + ")");
            lblConnection.setForeground(Theme.GREEN);
        } else {
            lblConnection.setText("● MongoDB Atlas: sin conexión");
            lblConnection.setForeground(Theme.RED);
        }
    }

    private void buildFixedCards() {
        pnlContent.setBackground(Theme.BACKGROUND);
        JPanel loading = new JPanel(new GridBagLayout());
        loading.setBackground(Theme.BACKGROUND);
        JPanel box = new JPanel(new BorderLayout(0, 10));
        box.setOpaque(false);
        JLabel text = new JLabel("Cargando información desde MongoDB Atlas...", JLabel.CENTER);
        text.setFont(Theme.FONT_SECTION);
        text.setForeground(Theme.NAVY);
        JProgressBar progress = new JProgressBar();
        progress.setIndeterminate(true);
        progress.setPreferredSize(new Dimension(320, 8));
        box.add(text, BorderLayout.NORTH);
        box.add(progress, BorderLayout.CENTER);
        loading.add(box);
        pnlContent.add(loading, CARD_LOADING);

        JPanel error = new JPanel(new GridBagLayout());
        error.setBackground(Theme.BACKGROUND);
        JPanel errorBox = UiKit.card();
        errorBox.setPreferredSize(new Dimension(620, 260));
        errorBox.add(UiKit.sectionTitle("No se pudo conectar con MongoDB Atlas"), BorderLayout.NORTH);
        lblErrorMessage.setFont(Theme.FONT_UI);
        lblErrorMessage.setVerticalAlignment(JLabel.TOP);
        errorBox.add(lblErrorMessage, BorderLayout.CENTER);
        JButton retry = UiKit.button("Reintentar conexión", UiKit.Kind.NEW);
        JButton logout = UiKit.button("Cerrar sesión", UiKit.Kind.NEUTRAL);
        retry.addActionListener(event -> loadDataFromAtlas());
        logout.addActionListener(event -> handleMenu("logout"));
        errorBox.add(UiKit.buttonRow(retry, logout), BorderLayout.SOUTH);
        error.add(errorBox);
        pnlContent.add(error, CARD_ERROR);
    }

    // ------------------------------------------------------------------ data loading

    /** Reads every collection of maintenance_db in the background (SwingWorker). */
    private void loadDataFromAtlas() {
        showCard(CARD_LOADING, "Conectando...");
        setModulesEnabled(false);
        setConnectionStatus(null);
        new SwingWorker<SystemState, Void>() {
            private final MongoDataStore store = new MongoDataStore();

            @Override
            protected SystemState doInBackground() {
                return store.load();
            }

            @Override
            protected void done() {
                try {
                    SystemState state = get();
                    context = new AppContext(state, store, userStore, currentUser);
                    context.addDataListener(FrmMain.this::onDataChanged);
                    setConnectionStatus(true);
                    applyPermissions();
                    lblStatus.setText("Datos cargados desde MongoDB Atlas: " + state.clients.size() + " clientes, "
                            + state.orders.size() + " órdenes.");
                    open("dashboard");
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                } catch (java.util.concurrent.ExecutionException exception) {
                    logger.log(java.util.logging.Level.WARNING, "No se pudo cargar MongoDB Atlas", exception.getCause());
                    setConnectionStatus(false);
                    lblErrorMessage.setText("<html><p>" + exception.getCause().getMessage() + "</p><br><p>Verifique:</p><ul>"
                            + "<li>La conexión a internet.</li><li>Que la variable de entorno <b>MONGODB_URI</b> contenga la "
                            + "cadena de conexión del clúster (consulte el README).</li><li>Que su IP esté autorizada en "
                            + "Network Access de MongoDB Atlas.</li></ul><p>No se muestran datos para no presentar "
                            + "información desactualizada.</p></html>");
                    showCard(CARD_ERROR, "Sin conexión");
                }
            }
        }.execute();
    }

    private void onDataChanged() {
        for (Map.Entry<String, ModulePanel> entry : cards.entrySet()) {
            if (entry.getKey().equals(currentCard) || entry.getKey().equals("dashboard")) {
                entry.getValue().refreshData();
            }
        }
    }

    // ------------------------------------------------------------------ permissions of the menus

    /** Hides the options that the role of the user cannot use (and empty menus). */
    private void applyPermissions() {
        for (Map.Entry<String, JMenuItem> entry : menuItems.entrySet()) {
            entry.getValue().setVisible(isAllowed(entry.getKey()));
            entry.getValue().setEnabled(true);
        }
        for (int i = 0; i < mnbMain.getMenuCount(); i++) {
            tidyMenu(mnbMain.getMenu(i));
        }
    }

    private void setModulesEnabled(boolean enabled) {
        for (Map.Entry<String, JMenuItem> entry : menuItems.entrySet()) {
            String key = entry.getKey();
            boolean always = key.equals("logout") || key.equals("exit") || key.equals("manual") || key.equals("about");
            entry.getValue().setEnabled(enabled || always);
        }
    }

    /** Hides a menu without visible options and the separators that would be left alone. */
    private boolean tidyMenu(JMenu menu) {
        boolean anyVisible = false;
        boolean previousWasItem = false;
        Component lastSeparator = null;
        for (Component component : menu.getMenuComponents()) {
            if (component instanceof JPopupMenu.Separator) {
                component.setVisible(previousWasItem);
                if (previousWasItem) {
                    lastSeparator = component;
                }
                previousWasItem = false;
            } else {
                boolean visible = component instanceof JMenu submenu ? tidyMenu(submenu) : component.isVisible();
                if (visible) {
                    anyVisible = true;
                    previousWasItem = true;
                    lastSeparator = null;
                }
            }
        }
        if (lastSeparator != null) {
            lastSeparator.setVisible(false);
        }
        menu.setVisible(anyVisible);
        return anyVisible;
    }

    private boolean can(Permission... permissions) {
        for (Permission permission : permissions) {
            if (currentUser.hasPermission(permission)) {
                return true;
            }
        }
        return false;
    }

    private boolean isAllowed(String key) {
        switch (key) {
            case "dashboard":
                return can(Permission.VIEW_DASHBOARD);
            case "clients":
                return can(Permission.VIEW_CLIENTS);
            case "equipment":
                return can(Permission.VIEW_EQUIPMENT);
            case "technicians":
                return can(Permission.VIEW_TECHNICIANS, Permission.MANAGE_TECHNICIANS);
            case "workOrders":
                return can(Permission.VIEW_ALL_ORDERS, Permission.VIEW_ASSIGNED_ORDERS);
            case "schedules":
                return can(Permission.MANAGE_SCHEDULES);
            case "tasks":
                return can(Permission.EXECUTE_ORDERS, Permission.VIEW_ALL_ORDERS);
            case "history":
                return can(Permission.VIEW_HISTORY);
            case "parts":
            case "stock":
            case "stockAlerts":
                return can(Permission.VIEW_INVENTORY, Permission.MANAGE_INVENTORY);
            case "catalog":
                return can(Permission.VIEW_CATALOG, Permission.MANAGE_PRICES);
            case "quotes":
                return can(Permission.CREATE_QUOTES);
            case "vouchers":
                return can(Permission.GENERATE_VOUCHERS);
            case "voucherHistory":
                return can(Permission.CREATE_QUOTES, Permission.GENERATE_VOUCHERS, Permission.VIEW_FINANCIAL_REPORTS);
            case "reportFinancial":
            case "reportClientAnalysis":
                return can(Permission.VIEW_FINANCIAL_REPORTS);
            case "reportClients":
            case "reportEquipment":
            case "reportOrders":
            case "reportMaintenance":
            case "reportInventory":
                return can(Permission.VIEW_OPERATIONAL_REPORTS);
            case "users":
            case "roles":
                return can(Permission.MANAGE_USERS);
            case "connection":
                return can(Permission.VIEW_CONNECTION);
            default:
                return true;
        }
    }

    // ------------------------------------------------------------------ navigation

    /** Every menu option arrives here with its key. */
    private void handleMenu(String key) {
        switch (key) {
            case "logout":
                logout();
                return;
            case "exit":
                exitApplication();
                return;
            case "about":
                showAbout();
                return;
            default:
                open(key);
        }
    }

    @Override
    public void open(String key) {
        if (context == null) {
            if (!key.equals("manual")) {
                JOptionPane.showMessageDialog(this, "Primero debe establecerse la conexión con MongoDB Atlas.",
                        "Sin conexión", JOptionPane.WARNING_MESSAGE);
                return;
            }
        } else if (!isAllowed(key)) {
            JOptionPane.showMessageDialog(this, "Permisos insuficientes: su rol ("
                    + currentUser.getRoleType().getLabel() + ") no puede abrir este módulo.",
                    "Permisos insuficientes", JOptionPane.WARNING_MESSAGE);
            return;
        }
        try {
            switch (key) {
                case "stock":
                    showModule("parts", "Inventario > Control de existencias");
                    ((PnlParts) cards.get("parts")).focusStockControl();
                    break;
                case "stockAlerts":
                    showModule("alerts", "Inventario > Alertas de stock");
                    ((PnlAlerts) cards.get("alerts")).showInventoryAlerts();
                    break;
                case "alerts":
                    showModule("alerts", "Inicio > Alertas del sistema");
                    ((PnlAlerts) cards.get("alerts")).showAllAlerts();
                    break;
                case "quotes":
                case "vouchers":
                case "voucherHistory":
                    showModule("billing", "Facturación y costos > " + menuItems.get(key).getText());
                    ((PnlBilling) cards.get("billing")).showMode(key.equals("quotes") ? "quotes"
                            : key.equals("vouchers") ? "vouchers" : "history");
                    break;
                default:
                    if (key.startsWith("report")) {
                        showModule("reports", "Reportes > " + menuItems.get(key).getText());
                        ((PnlReports) cards.get("reports")).selectReport(reportTypeOf(key));
                    } else {
                        JMenuItem item = menuItems.get(key);
                        showModule(key, item == null ? "Inicio" : breadcrumb(item));
                    }
                    break;
            }
        } catch (RuntimeException exception) {
            BackgroundTask.showError(this, exception);
        }
    }

    private static ReportType reportTypeOf(String key) {
        switch (key) {
            case "reportEquipment":
                return ReportType.EQUIPMENT;
            case "reportOrders":
                return ReportType.WORK_ORDERS;
            case "reportMaintenance":
                return ReportType.MAINTENANCE;
            case "reportInventory":
                return ReportType.INVENTORY;
            case "reportFinancial":
                return ReportType.FINANCIAL;
            case "reportClientAnalysis":
                return ReportType.CLIENT_ANALYSIS;
            default:
                return ReportType.CLIENTS;
        }
    }

    private String breadcrumb(JMenuItem item) {
        for (int i = 0; i < mnbMain.getMenuCount(); i++) {
            JMenu menu = mnbMain.getMenu(i);
            for (Component component : menu.getMenuComponents()) {
                if (component == item) {
                    return menu.getText() + " > " + item.getText();
                }
            }
        }
        return item.getText();
    }

    /** Creates the module the first time (lazy loading) and shows it with the CardLayout. */
    private void showModule(String key, String title) {
        ModulePanel panel = cards.get(key);
        if (panel == null) {
            panel = createModule(key);
            cards.put(key, panel);
            pnlContent.add(panel, key);
        }
        showCard(key, title);
        panel.onShow();
    }

    private void showCard(String key, String title) {
        currentCard = key;
        ((CardLayout) pnlContent.getLayout()).show(pnlContent, key);
        lblModule.setText(title);
    }

    private ModulePanel createModule(String key) {
        switch (key) {
            case "dashboard":
                return new PnlDashboard(context, this);
            case "clients":
                return new PnlClients(context);
            case "equipment":
                return new PnlEquipment(context);
            case "technicians":
                return new PnlTechnicians(context);
            case "workOrders":
                return new PnlWorkOrders(context);
            case "schedules":
                return new PnlMaintenanceSchedules(context);
            case "tasks":
                PnlMaintenanceTasks tasks = new PnlMaintenanceTasks(context);
                tasks.setOrderOpener(orderId -> {
                    open("workOrders");
                    ((PnlWorkOrders) cards.get("workOrders")).openOrder(orderId);
                });
                return tasks;
            case "history":
                return new PnlMaintenanceHistory(context);
            case "safety":
                return new PnlSafetyRegulations(context);
            case "parts":
                return new PnlParts(context);
            case "alerts":
                return new PnlAlerts(context);
            case "catalog":
                return new PnlServiceCatalog(context);
            case "billing":
                return new PnlBilling(context);
            case "reports":
                return new PnlReports(context);
            case "users":
                return new PnlUsers(context);
            case "roles":
                return new PnlRolesPermissions(context);
            case "connection":
                return new PnlConnectionStatus(context);
            case "manual":
                return new PnlHelp(context);
            default:
                throw new IllegalArgumentException("Módulo desconocido: " + key);
        }
    }

    // ------------------------------------------------------------------ session

    private void logout() {
        if (JOptionPane.showConfirmDialog(this, "¿Desea cerrar la sesión de " + currentUser.getDisplayName() + "?",
                "Cerrar sesión", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
            return;
        }
        BackgroundTask.setStatusListener(null);
        dispose();
        new FrmLogin(new AuthController(userStore), legacyState, legacyStore).setVisible(true);
    }

    private void exitApplication() {
        if (JOptionPane.showConfirmDialog(this, "¿Desea salir de EMMS?", "Salir",
                JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
            MongoConnection.close();
            System.exit(0);
        }
    }

    private void showAbout() {
        JPanel panel = new JPanel(new BorderLayout(14, 0));
        JLabel logo = new JLabel(Theme.loadLogo(180));
        logo.setOpaque(true);
        logo.setBackground(Theme.NAVY);
        logo.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        JLabel text = new JLabel("<html><h2 style='color:#0F1F36;margin:0'>EMMS v0.4</h2>"
                + "<p>Electromechanical Maintenance Management System</p><br>"
                + "<p>Sistema de gestión de mantenimiento electromecánico: clientes, equipos, técnicos,<br>"
                + "órdenes de trabajo, inventario, comprobantes académicos y reportes.</p><br>"
                + "<p><b>Universidad de las Fuerzas Armadas ESPE</b> - Ingeniería de Software<br>"
                + "Grupo 5 - Programación Orientada a Objetos</p><br>"
                + "<p style='color:#5B6778'>Java 17 · Swing · MVC · MongoDB Atlas · Apache PDFBox</p></html>");
        panel.add(logo, BorderLayout.WEST);
        panel.add(text, BorderLayout.CENTER);
        JOptionPane.showMessageDialog(this, panel, "Acerca de EMMS", JOptionPane.PLAIN_MESSAGE);
    }

    /** Applies a clean look to the dialogs (JOptionPane, JFileChooser) of the application. */
    static void configureLookAndFeelDefaults() {
        UIManager.put("OptionPane.messageFont", Theme.FONT_UI);
        UIManager.put("OptionPane.buttonFont", Theme.FONT_UI);
        UIManager.put("Menu.font", Theme.FONT_UI);
        UIManager.put("MenuItem.font", Theme.FONT_UI);
        UIManager.put("TabbedPane.font", Theme.FONT_UI_BOLD);
        UIManager.put("ToolTip.font", Theme.FONT_SMALL);
    }

    /**
     * This method is called from within the constructor to initialize the form.
     * WARNING: Do NOT modify this code. The content of this method is always
     * regenerated by the Form Editor.
     */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        pnlHeader = new javax.swing.JPanel();
        pnlContent = new javax.swing.JPanel();
        pnlStatusBar = new javax.swing.JPanel();
        mnbMain = new javax.swing.JMenuBar();
        mnuFile = new javax.swing.JMenu();
        mniLogout = new javax.swing.JMenuItem();
        sep1 = new javax.swing.JPopupMenu.Separator();
        mniExit = new javax.swing.JMenuItem();
        mnuHome = new javax.swing.JMenu();
        mniDashboard = new javax.swing.JMenuItem();
        mniSystemAlerts = new javax.swing.JMenuItem();
        mnuManagement = new javax.swing.JMenu();
        mniClients = new javax.swing.JMenuItem();
        mniEquipment = new javax.swing.JMenuItem();
        mniTechnicians = new javax.swing.JMenuItem();
        mnuMaintenance = new javax.swing.JMenu();
        mniWorkOrders = new javax.swing.JMenuItem();
        mniSchedules = new javax.swing.JMenuItem();
        mniTasks = new javax.swing.JMenuItem();
        sep2 = new javax.swing.JPopupMenu.Separator();
        mniHistory = new javax.swing.JMenuItem();
        mniSafety = new javax.swing.JMenuItem();
        mnuInventory = new javax.swing.JMenu();
        mniParts = new javax.swing.JMenuItem();
        mniStock = new javax.swing.JMenuItem();
        sep3 = new javax.swing.JPopupMenu.Separator();
        mniStockAlerts = new javax.swing.JMenuItem();
        mnuBilling = new javax.swing.JMenu();
        mniCatalog = new javax.swing.JMenuItem();
        sep4 = new javax.swing.JPopupMenu.Separator();
        mniQuotes = new javax.swing.JMenuItem();
        mniVouchers = new javax.swing.JMenuItem();
        mniVoucherHistory = new javax.swing.JMenuItem();
        mnuReports = new javax.swing.JMenu();
        mnuOperationalReports = new javax.swing.JMenu();
        mniReportClients = new javax.swing.JMenuItem();
        mniReportEquipment = new javax.swing.JMenuItem();
        mniReportOrders = new javax.swing.JMenuItem();
        mniReportMaintenance = new javax.swing.JMenuItem();
        mniReportInventory = new javax.swing.JMenuItem();
        mnuFinancialReports = new javax.swing.JMenu();
        mniReportFinancial = new javax.swing.JMenuItem();
        mniReportClientAnalysis = new javax.swing.JMenuItem();
        mnuAdmin = new javax.swing.JMenu();
        mniUsers = new javax.swing.JMenuItem();
        mniRoles = new javax.swing.JMenuItem();
        sep5 = new javax.swing.JPopupMenu.Separator();
        mniConnection = new javax.swing.JMenuItem();
        mnuHelp = new javax.swing.JMenu();
        mniManual = new javax.swing.JMenuItem();
        sep6 = new javax.swing.JPopupMenu.Separator();
        mniAbout = new javax.swing.JMenuItem();

        setDefaultCloseOperation(javax.swing.WindowConstants.DO_NOTHING_ON_CLOSE);
        setTitle("EMMS - Mantenimiento Electromecánico");
        setMinimumSize(new java.awt.Dimension(1024, 640));
        addWindowListener(new java.awt.event.WindowAdapter() {
            public void windowClosing(java.awt.event.WindowEvent evt) {
                formWindowClosing(evt);
            }
        });

        pnlHeader.setLayout(new java.awt.BorderLayout());
        getContentPane().add(pnlHeader, java.awt.BorderLayout.PAGE_START);

        pnlContent.setLayout(new java.awt.CardLayout());
        getContentPane().add(pnlContent, java.awt.BorderLayout.CENTER);

        pnlStatusBar.setLayout(new java.awt.BorderLayout());
        getContentPane().add(pnlStatusBar, java.awt.BorderLayout.PAGE_END);

        mnuFile.setMnemonic('A');
        mnuFile.setText("Archivo");
        mniLogout.setAccelerator(javax.swing.KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_L, java.awt.event.InputEvent.SHIFT_DOWN_MASK | java.awt.event.InputEvent.CTRL_DOWN_MASK));
        mniLogout.setMnemonic('C');
        mniLogout.setText("Cerrar sesión");
        mniLogout.addActionListener(this::mniLogoutActionPerformed);
        mniExit.setAccelerator(javax.swing.KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_Q, java.awt.event.InputEvent.CTRL_DOWN_MASK));
        mniExit.setMnemonic('S');
        mniExit.setText("Salir");
        mniExit.addActionListener(this::mniExitActionPerformed);
        mnuFile.add(mniLogout);
        mnuFile.add(sep1);
        mnuFile.add(mniExit);
        mnuHome.setMnemonic('I');
        mnuHome.setText("Inicio");
        mniDashboard.setAccelerator(javax.swing.KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_1, java.awt.event.InputEvent.CTRL_DOWN_MASK));
        mniDashboard.setMnemonic('P');
        mniDashboard.setText("Panel principal");
        mniDashboard.addActionListener(this::mniDashboardActionPerformed);
        mniSystemAlerts.setAccelerator(javax.swing.KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_A, java.awt.event.InputEvent.SHIFT_DOWN_MASK | java.awt.event.InputEvent.CTRL_DOWN_MASK));
        mniSystemAlerts.setMnemonic('A');
        mniSystemAlerts.setText("Alertas del sistema");
        mniSystemAlerts.addActionListener(this::mniSystemAlertsActionPerformed);
        mnuHome.add(mniDashboard);
        mnuHome.add(mniSystemAlerts);
        mnuManagement.setMnemonic('G');
        mnuManagement.setText("Gestión");
        mniClients.setAccelerator(javax.swing.KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_2, java.awt.event.InputEvent.CTRL_DOWN_MASK));
        mniClients.setMnemonic('C');
        mniClients.setText("Clientes");
        mniClients.addActionListener(this::mniClientsActionPerformed);
        mniEquipment.setAccelerator(javax.swing.KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_3, java.awt.event.InputEvent.CTRL_DOWN_MASK));
        mniEquipment.setMnemonic('E');
        mniEquipment.setText("Equipos electromecánicos");
        mniEquipment.addActionListener(this::mniEquipmentActionPerformed);
        mniTechnicians.setAccelerator(javax.swing.KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_4, java.awt.event.InputEvent.CTRL_DOWN_MASK));
        mniTechnicians.setMnemonic('T');
        mniTechnicians.setText("Técnicos");
        mniTechnicians.addActionListener(this::mniTechniciansActionPerformed);
        mnuManagement.add(mniClients);
        mnuManagement.add(mniEquipment);
        mnuManagement.add(mniTechnicians);
        mnuMaintenance.setMnemonic('M');
        mnuMaintenance.setText("Mantenimiento");
        mniWorkOrders.setAccelerator(javax.swing.KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_O, java.awt.event.InputEvent.CTRL_DOWN_MASK));
        mniWorkOrders.setMnemonic('O');
        mniWorkOrders.setText("Órdenes de trabajo");
        mniWorkOrders.addActionListener(this::mniWorkOrdersActionPerformed);
        mniSchedules.setAccelerator(javax.swing.KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_P, java.awt.event.InputEvent.SHIFT_DOWN_MASK | java.awt.event.InputEvent.CTRL_DOWN_MASK));
        mniSchedules.setMnemonic('P');
        mniSchedules.setText("Programación de mantenimiento");
        mniSchedules.addActionListener(this::mniSchedulesActionPerformed);
        mniTasks.setAccelerator(javax.swing.KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_T, java.awt.event.InputEvent.CTRL_DOWN_MASK));
        mniTasks.setMnemonic('T');
        mniTasks.setText("Tareas de mantenimiento");
        mniTasks.addActionListener(this::mniTasksActionPerformed);
        mniHistory.setAccelerator(javax.swing.KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_H, java.awt.event.InputEvent.SHIFT_DOWN_MASK | java.awt.event.InputEvent.CTRL_DOWN_MASK));
        mniHistory.setMnemonic('H');
        mniHistory.setText("Historial de mantenimiento");
        mniHistory.addActionListener(this::mniHistoryActionPerformed);
        mniSafety.setMnemonic('N');
        mniSafety.setText("Normas de seguridad");
        mniSafety.addActionListener(this::mniSafetyActionPerformed);
        mnuMaintenance.add(mniWorkOrders);
        mnuMaintenance.add(mniSchedules);
        mnuMaintenance.add(mniTasks);
        mnuMaintenance.add(sep2);
        mnuMaintenance.add(mniHistory);
        mnuMaintenance.add(mniSafety);
        mnuInventory.setMnemonic('N');
        mnuInventory.setText("Inventario");
        mniParts.setAccelerator(javax.swing.KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_I, java.awt.event.InputEvent.CTRL_DOWN_MASK));
        mniParts.setMnemonic('G');
        mniParts.setText("Gestión de repuestos");
        mniParts.addActionListener(this::mniPartsActionPerformed);
        mniStock.setMnemonic('C');
        mniStock.setText("Control de existencias");
        mniStock.addActionListener(this::mniStockActionPerformed);
        mniStockAlerts.setMnemonic('A');
        mniStockAlerts.setText("Alertas de stock");
        mniStockAlerts.addActionListener(this::mniStockAlertsActionPerformed);
        mnuInventory.add(mniParts);
        mnuInventory.add(mniStock);
        mnuInventory.add(sep3);
        mnuInventory.add(mniStockAlerts);
        mnuBilling.setMnemonic('F');
        mnuBilling.setText("Facturación y costos");
        mniCatalog.setMnemonic('S');
        mniCatalog.setText("Catálogo de servicios");
        mniCatalog.addActionListener(this::mniCatalogActionPerformed);
        mniQuotes.setMnemonic('O');
        mniQuotes.setText("Cotizaciones");
        mniQuotes.addActionListener(this::mniQuotesActionPerformed);
        mniVouchers.setAccelerator(javax.swing.KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_B, java.awt.event.InputEvent.CTRL_DOWN_MASK));
        mniVouchers.setMnemonic('G');
        mniVouchers.setText("Generación de comprobantes");
        mniVouchers.addActionListener(this::mniVouchersActionPerformed);
        mniVoucherHistory.setMnemonic('H');
        mniVoucherHistory.setText("Historial de comprobantes");
        mniVoucherHistory.addActionListener(this::mniVoucherHistoryActionPerformed);
        mnuBilling.add(mniCatalog);
        mnuBilling.add(sep4);
        mnuBilling.add(mniQuotes);
        mnuBilling.add(mniVouchers);
        mnuBilling.add(mniVoucherHistory);
        mnuReports.setMnemonic('R');
        mnuReports.setText("Reportes");
        mnuOperationalReports.setMnemonic('O');
        mnuOperationalReports.setText("Reportes operativos");
        mniReportClients.setAccelerator(javax.swing.KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_R, java.awt.event.InputEvent.CTRL_DOWN_MASK));
        mniReportClients.setMnemonic('C');
        mniReportClients.setText("Reporte de clientes");
        mniReportClients.addActionListener(this::mniReportClientsActionPerformed);
        mniReportEquipment.setMnemonic('E');
        mniReportEquipment.setText("Reporte de equipos");
        mniReportEquipment.addActionListener(this::mniReportEquipmentActionPerformed);
        mniReportOrders.setMnemonic('O');
        mniReportOrders.setText("Reporte de órdenes de trabajo");
        mniReportOrders.addActionListener(this::mniReportOrdersActionPerformed);
        mniReportMaintenance.setMnemonic('M');
        mniReportMaintenance.setText("Reporte de mantenimiento");
        mniReportMaintenance.addActionListener(this::mniReportMaintenanceActionPerformed);
        mniReportInventory.setMnemonic('I');
        mniReportInventory.setText("Reporte de inventario");
        mniReportInventory.addActionListener(this::mniReportInventoryActionPerformed);
        mnuOperationalReports.add(mniReportClients);
        mnuOperationalReports.add(mniReportEquipment);
        mnuOperationalReports.add(mniReportOrders);
        mnuOperationalReports.add(mniReportMaintenance);
        mnuOperationalReports.add(mniReportInventory);
        mnuFinancialReports.setMnemonic('F');
        mnuFinancialReports.setText("Reportes financieros");
        mniReportFinancial.setMnemonic('F');
        mniReportFinancial.setText("Reporte financiero");
        mniReportFinancial.addActionListener(this::mniReportFinancialActionPerformed);
        mniReportClientAnalysis.setMnemonic('A');
        mniReportClientAnalysis.setText("Análisis de clientes");
        mniReportClientAnalysis.addActionListener(this::mniReportClientAnalysisActionPerformed);
        mnuFinancialReports.add(mniReportFinancial);
        mnuFinancialReports.add(mniReportClientAnalysis);
        mnuReports.add(mnuOperationalReports);
        mnuReports.add(mnuFinancialReports);
        mnuAdmin.setMnemonic('D');
        mnuAdmin.setText("Administración");
        mniUsers.setMnemonic('U');
        mniUsers.setText("Gestión de usuarios");
        mniUsers.addActionListener(this::mniUsersActionPerformed);
        mniRoles.setMnemonic('R');
        mniRoles.setText("Roles y permisos");
        mniRoles.addActionListener(this::mniRolesActionPerformed);
        mniConnection.setMnemonic('E');
        mniConnection.setText("Estado de conexión a MongoDB Atlas");
        mniConnection.addActionListener(this::mniConnectionActionPerformed);
        mnuAdmin.add(mniUsers);
        mnuAdmin.add(mniRoles);
        mnuAdmin.add(sep5);
        mnuAdmin.add(mniConnection);
        mnuHelp.setMnemonic('Y');
        mnuHelp.setText("Ayuda");
        mniManual.setAccelerator(javax.swing.KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_F1, 0));
        mniManual.setMnemonic('M');
        mniManual.setText("Manual de usuario");
        mniManual.addActionListener(this::mniManualActionPerformed);
        mniAbout.setMnemonic('A');
        mniAbout.setText("Acerca de EMMS");
        mniAbout.addActionListener(this::mniAboutActionPerformed);
        mnuHelp.add(mniManual);
        mnuHelp.add(sep6);
        mnuHelp.add(mniAbout);
        mnbMain.add(mnuFile);
        mnbMain.add(mnuHome);
        mnbMain.add(mnuManagement);
        mnbMain.add(mnuMaintenance);
        mnbMain.add(mnuInventory);
        mnbMain.add(mnuBilling);
        mnbMain.add(mnuReports);
        mnbMain.add(mnuAdmin);
        mnbMain.add(mnuHelp);

        setJMenuBar(mnbMain);

        pack();
    }// </editor-fold>//GEN-END:initComponents

    private void mniLogoutActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_mniLogoutActionPerformed
        handleMenu("logout");
    }//GEN-LAST:event_mniLogoutActionPerformed

    private void mniExitActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_mniExitActionPerformed
        handleMenu("exit");
    }//GEN-LAST:event_mniExitActionPerformed

    private void mniDashboardActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_mniDashboardActionPerformed
        handleMenu("dashboard");
    }//GEN-LAST:event_mniDashboardActionPerformed

    private void mniSystemAlertsActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_mniSystemAlertsActionPerformed
        handleMenu("alerts");
    }//GEN-LAST:event_mniSystemAlertsActionPerformed

    private void mniClientsActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_mniClientsActionPerformed
        handleMenu("clients");
    }//GEN-LAST:event_mniClientsActionPerformed

    private void mniEquipmentActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_mniEquipmentActionPerformed
        handleMenu("equipment");
    }//GEN-LAST:event_mniEquipmentActionPerformed

    private void mniTechniciansActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_mniTechniciansActionPerformed
        handleMenu("technicians");
    }//GEN-LAST:event_mniTechniciansActionPerformed

    private void mniWorkOrdersActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_mniWorkOrdersActionPerformed
        handleMenu("workOrders");
    }//GEN-LAST:event_mniWorkOrdersActionPerformed

    private void mniSchedulesActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_mniSchedulesActionPerformed
        handleMenu("schedules");
    }//GEN-LAST:event_mniSchedulesActionPerformed

    private void mniTasksActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_mniTasksActionPerformed
        handleMenu("tasks");
    }//GEN-LAST:event_mniTasksActionPerformed

    private void mniHistoryActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_mniHistoryActionPerformed
        handleMenu("history");
    }//GEN-LAST:event_mniHistoryActionPerformed

    private void mniSafetyActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_mniSafetyActionPerformed
        handleMenu("safety");
    }//GEN-LAST:event_mniSafetyActionPerformed

    private void mniPartsActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_mniPartsActionPerformed
        handleMenu("parts");
    }//GEN-LAST:event_mniPartsActionPerformed

    private void mniStockActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_mniStockActionPerformed
        handleMenu("stock");
    }//GEN-LAST:event_mniStockActionPerformed

    private void mniStockAlertsActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_mniStockAlertsActionPerformed
        handleMenu("stockAlerts");
    }//GEN-LAST:event_mniStockAlertsActionPerformed

    private void mniCatalogActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_mniCatalogActionPerformed
        handleMenu("catalog");
    }//GEN-LAST:event_mniCatalogActionPerformed

    private void mniQuotesActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_mniQuotesActionPerformed
        handleMenu("quotes");
    }//GEN-LAST:event_mniQuotesActionPerformed

    private void mniVouchersActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_mniVouchersActionPerformed
        handleMenu("vouchers");
    }//GEN-LAST:event_mniVouchersActionPerformed

    private void mniVoucherHistoryActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_mniVoucherHistoryActionPerformed
        handleMenu("voucherHistory");
    }//GEN-LAST:event_mniVoucherHistoryActionPerformed

    private void mniReportClientsActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_mniReportClientsActionPerformed
        handleMenu("reportClients");
    }//GEN-LAST:event_mniReportClientsActionPerformed

    private void mniReportEquipmentActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_mniReportEquipmentActionPerformed
        handleMenu("reportEquipment");
    }//GEN-LAST:event_mniReportEquipmentActionPerformed

    private void mniReportOrdersActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_mniReportOrdersActionPerformed
        handleMenu("reportOrders");
    }//GEN-LAST:event_mniReportOrdersActionPerformed

    private void mniReportMaintenanceActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_mniReportMaintenanceActionPerformed
        handleMenu("reportMaintenance");
    }//GEN-LAST:event_mniReportMaintenanceActionPerformed

    private void mniReportInventoryActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_mniReportInventoryActionPerformed
        handleMenu("reportInventory");
    }//GEN-LAST:event_mniReportInventoryActionPerformed

    private void mniReportFinancialActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_mniReportFinancialActionPerformed
        handleMenu("reportFinancial");
    }//GEN-LAST:event_mniReportFinancialActionPerformed

    private void mniReportClientAnalysisActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_mniReportClientAnalysisActionPerformed
        handleMenu("reportClientAnalysis");
    }//GEN-LAST:event_mniReportClientAnalysisActionPerformed

    private void mniUsersActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_mniUsersActionPerformed
        handleMenu("users");
    }//GEN-LAST:event_mniUsersActionPerformed

    private void mniRolesActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_mniRolesActionPerformed
        handleMenu("roles");
    }//GEN-LAST:event_mniRolesActionPerformed

    private void mniConnectionActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_mniConnectionActionPerformed
        handleMenu("connection");
    }//GEN-LAST:event_mniConnectionActionPerformed

    private void mniManualActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_mniManualActionPerformed
        handleMenu("manual");
    }//GEN-LAST:event_mniManualActionPerformed

    private void mniAboutActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_mniAboutActionPerformed
        handleMenu("about");
    }//GEN-LAST:event_mniAboutActionPerformed

    private void formWindowClosing(java.awt.event.WindowEvent evt) {//GEN-FIRST:event_formWindowClosing
        handleMenu("exit");
    }//GEN-LAST:event_formWindowClosing

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JMenuBar mnbMain;
    private javax.swing.JMenuItem mniAbout;
    private javax.swing.JMenuItem mniCatalog;
    private javax.swing.JMenuItem mniClients;
    private javax.swing.JMenuItem mniConnection;
    private javax.swing.JMenuItem mniDashboard;
    private javax.swing.JMenuItem mniEquipment;
    private javax.swing.JMenuItem mniExit;
    private javax.swing.JMenuItem mniHistory;
    private javax.swing.JMenuItem mniLogout;
    private javax.swing.JMenuItem mniManual;
    private javax.swing.JMenuItem mniParts;
    private javax.swing.JMenuItem mniQuotes;
    private javax.swing.JMenuItem mniReportClientAnalysis;
    private javax.swing.JMenuItem mniReportClients;
    private javax.swing.JMenuItem mniReportEquipment;
    private javax.swing.JMenuItem mniReportFinancial;
    private javax.swing.JMenuItem mniReportInventory;
    private javax.swing.JMenuItem mniReportMaintenance;
    private javax.swing.JMenuItem mniReportOrders;
    private javax.swing.JMenuItem mniRoles;
    private javax.swing.JMenuItem mniSafety;
    private javax.swing.JMenuItem mniSchedules;
    private javax.swing.JMenuItem mniStock;
    private javax.swing.JMenuItem mniStockAlerts;
    private javax.swing.JMenuItem mniSystemAlerts;
    private javax.swing.JMenuItem mniTasks;
    private javax.swing.JMenuItem mniTechnicians;
    private javax.swing.JMenuItem mniUsers;
    private javax.swing.JMenuItem mniVoucherHistory;
    private javax.swing.JMenuItem mniVouchers;
    private javax.swing.JMenuItem mniWorkOrders;
    private javax.swing.JMenu mnuAdmin;
    private javax.swing.JMenu mnuBilling;
    private javax.swing.JMenu mnuFile;
    private javax.swing.JMenu mnuFinancialReports;
    private javax.swing.JMenu mnuHelp;
    private javax.swing.JMenu mnuHome;
    private javax.swing.JMenu mnuInventory;
    private javax.swing.JMenu mnuMaintenance;
    private javax.swing.JMenu mnuManagement;
    private javax.swing.JMenu mnuOperationalReports;
    private javax.swing.JMenu mnuReports;
    private javax.swing.JPanel pnlContent;
    private javax.swing.JPanel pnlHeader;
    private javax.swing.JPanel pnlStatusBar;
    private javax.swing.JPopupMenu.Separator sep1;
    private javax.swing.JPopupMenu.Separator sep2;
    private javax.swing.JPopupMenu.Separator sep3;
    private javax.swing.JPopupMenu.Separator sep4;
    private javax.swing.JPopupMenu.Separator sep5;
    private javax.swing.JPopupMenu.Separator sep6;
    // End of variables declaration//GEN-END:variables
}
