package ec.edu.espe.electromechanicalmaintenancemanagementsystem.view;

import ec.edu.espe.electromechanicalmaintenancemanagementsystem.controller.AppContext;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.controller.DashboardController;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.controller.WorkOrderController;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.Alert;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.ReportGenerator;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.WorkOrder;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.table.DefaultTableModel;

/**
 * Main panel with REAL indicators calculated from the data of MongoDB Atlas.
 * <p>
 * Screen designed with the NetBeans GUI builder (FrmDashboard.form). Every button only calls its
 * method; the logic of the module is in the methods of this class and in the controller.
 *
 * @author Nacimba Mateo, Group5, @ESPE
 */
public class FrmDashboard extends ModuleForm {

    private final DashboardController controller;
    private final WorkOrderController orderController;
    private final Navigator navigator;
    private DefaultTableModel ordersModel;
    private DefaultTableModel alertsModel;

    public FrmDashboard(AppContext context, Navigator navigator) {
        super(context);
        this.controller = new DashboardController(context);
        this.orderController = new WorkOrderController(context);
        this.navigator = navigator;
        initComponents();
        configureComponents();
    }

    /** Style and behaviour that the designer cannot express (accent lines, hover, renderers). */
    private void configureComponents() {

        configureIndicator(pnlTileClients, Theme.NAVY_LIGHT);
        configureIndicator(pnlTileEquipment, Theme.NAVY_LIGHT);
        configureIndicator(pnlTileTechnicians, Theme.NAVY_LIGHT);
        configureIndicator(pnlTilePendingOrders, Theme.STATUS_PENDING_FG);
        configureIndicator(pnlTileInProgressOrders, Theme.STATUS_PROGRESS_FG);
        configureIndicator(pnlTileCompletedOrders, Theme.STATUS_DONE_FG);
        configureIndicator(pnlTileUpcomingMaintenance, Theme.BLUE);
        configureIndicator(pnlTileLowStock, Theme.AMBER);
        configureIndicator(pnlTileCompletedValue, Theme.GREEN);
        configureIndicator(pnlTilePendingAlerts, Theme.RED);
        ordersModel = UiKit.prepareTable(tblOrders);
        UiKit.setWidths(tblOrders, 50, 190, 160, 85, 95, 80);
        UiKit.statusColumn(tblOrders, 4);
        UiKit.alignRight(tblOrders, 5);
        alertsModel = UiKit.prepareTable(tblAlerts);
        UiKit.setWidths(tblAlerts, 85, 70, 300);
        UiKit.statusColumn(tblAlerts, 1);
    }

    /** Coloured line on the left, hand cursor and hover colour of an indicator. */
    private void configureIndicator(JPanel tile, Color accent) {
        tile.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(Theme.BORDER),
                        BorderFactory.createMatteBorder(0, 4, 0, 0, accent)),
                BorderFactory.createEmptyBorder(8, 12, 8, 10)));
        tile.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        tile.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent event) {
                tile.setBackground(Theme.HOVER);
            }

            @Override
            public void mouseExited(MouseEvent event) {
                tile.setBackground(Theme.SURFACE);
            }
        });
    }

    /** Opens the module of an indicator (or the orders with a double click on the table). */
    private void openModule(String moduleKey) {
        navigator.open(moduleKey);
    }

    @Override
    public void refreshData() {
        DashboardController.Summary summary = controller.calculateSummary();
        JLabel[] values = {lblClientsValue, lblEquipmentValue, lblTechniciansValue, lblPendingOrdersValue,
            lblInProgressOrdersValue, lblCompletedOrdersValue, lblUpcomingMaintenanceValue, lblLowStockValue,
            lblCompletedValueValue, lblPendingAlertsValue};
        Object[] numbers = {summary.clients, summary.equipment, summary.technicians, summary.pendingOrders,
            summary.inProgressOrders, summary.completedOrders, summary.upcomingMaintenance, summary.lowStockParts,
            ReportGenerator.money(summary.completedValue), summary.pendingAlerts};
        for (int i = 0; i < numbers.length; i++) {
            values[i].setText(String.valueOf(numbers[i]));
        }
        lblWelcome.setText("Bienvenido(a), " + context.getCurrentUser().getDisplayName() + " ("
                + context.getCurrentUser().getRoleType().getLabel() + ")  -  "
                + LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, d 'de' MMMM 'de' yyyy", Locale.forLanguageTag("es-EC"))));
        loadRecentOrders();
        loadRecentAlerts();
        showRecordCount(lblRecordCount, ordersModel.getRowCount());
    }

    private void loadRecentOrders() {
        ordersModel.setRowCount(0);
        for (WorkOrder order : controller.getRecentOrders(12)) {
            ordersModel.addRow(new Object[]{order.getWorkOrderId(), orderController.clientName(order.getClientId()),
                orderController.equipmentName(order.getEquipmentId()), order.getCreationDate(),
                order.getStatusType().getLabel(), ReportGenerator.money(order.calculateBillableTotal())});
        }
    }

    private void loadRecentAlerts() {
        alertsModel.setRowCount(0);
        for (Alert alert : controller.getRecentAlerts(10)) {
            alertsModel.addRow(new Object[]{alert.getCreatedDate().isEmpty() ? "-" : alert.getCreatedDate(),
                alert.describeSeverity(), alert.getMessage()});
        }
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
        pnlBody = new javax.swing.JPanel();
        pnlTop = new javax.swing.JPanel();
        lblWelcome = new javax.swing.JLabel();
        pnlIndicators = new javax.swing.JPanel();
        pnlTileClients = new javax.swing.JPanel();
        lblTileClients = new javax.swing.JLabel();
        lblClientsValue = new javax.swing.JLabel();
        pnlTileEquipment = new javax.swing.JPanel();
        lblTileEquipment = new javax.swing.JLabel();
        lblEquipmentValue = new javax.swing.JLabel();
        pnlTileTechnicians = new javax.swing.JPanel();
        lblTileTechnicians = new javax.swing.JLabel();
        lblTechniciansValue = new javax.swing.JLabel();
        pnlTilePendingOrders = new javax.swing.JPanel();
        lblTilePendingOrders = new javax.swing.JLabel();
        lblPendingOrdersValue = new javax.swing.JLabel();
        pnlTileInProgressOrders = new javax.swing.JPanel();
        lblTileInProgressOrders = new javax.swing.JLabel();
        lblInProgressOrdersValue = new javax.swing.JLabel();
        pnlTileCompletedOrders = new javax.swing.JPanel();
        lblTileCompletedOrders = new javax.swing.JLabel();
        lblCompletedOrdersValue = new javax.swing.JLabel();
        pnlTileUpcomingMaintenance = new javax.swing.JPanel();
        lblTileUpcomingMaintenance = new javax.swing.JLabel();
        lblUpcomingMaintenanceValue = new javax.swing.JLabel();
        pnlTileLowStock = new javax.swing.JPanel();
        lblTileLowStock = new javax.swing.JLabel();
        lblLowStockValue = new javax.swing.JLabel();
        pnlTileCompletedValue = new javax.swing.JPanel();
        lblTileCompletedValue = new javax.swing.JLabel();
        lblCompletedValueValue = new javax.swing.JLabel();
        pnlTilePendingAlerts = new javax.swing.JPanel();
        lblTilePendingAlerts = new javax.swing.JLabel();
        lblPendingAlertsValue = new javax.swing.JLabel();
        splDashboard = new javax.swing.JSplitPane();
        pnlOrdersCard = new javax.swing.JPanel();
        lblRecentOrders = new javax.swing.JLabel();
        scrOrders = new javax.swing.JScrollPane();
        tblOrders = new javax.swing.JTable();
        pnlAlertsCard = new javax.swing.JPanel();
        lblRecentAlerts = new javax.swing.JLabel();
        scrAlerts = new javax.swing.JScrollPane();
        tblAlerts = new javax.swing.JTable();

        setBackground(new java.awt.Color(243, 245, 248));
        setBorder(javax.swing.BorderFactory.createEmptyBorder(14, 18, 14, 18));
        setLayout(new java.awt.BorderLayout(0, 12));

        pnlHeader.setOpaque(false);
        pnlHeader.setLayout(new java.awt.BorderLayout());

        pnlTitles.setOpaque(false);
        pnlTitles.setLayout(new javax.swing.BoxLayout(pnlTitles, javax.swing.BoxLayout.Y_AXIS));

        lblTitle.setFont(new java.awt.Font("Segoe UI", 1, 20)); // NOI18N
        lblTitle.setForeground(new java.awt.Color(15, 31, 54));
        lblTitle.setText("Panel principal");
        pnlTitles.add(lblTitle);

        lblDescription.setForeground(new java.awt.Color(91, 103, 120));
        lblDescription.setText("Resumen operativo actualizado con la información registrada en el sistema.");
        pnlTitles.add(lblDescription);

        pnlHeader.add(pnlTitles, java.awt.BorderLayout.LINE_START);

        pnlRecordCountHolder.setOpaque(false);
        pnlRecordCountHolder.setLayout(new java.awt.BorderLayout());

        lblRecordCount.setBackground(new java.awt.Color(232, 237, 244));
        lblRecordCount.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        lblRecordCount.setForeground(new java.awt.Color(15, 31, 54));
        lblRecordCount.setText("0 registros");
        lblRecordCount.setBorder(javax.swing.BorderFactory.createEmptyBorder(4, 10, 4, 10));
        lblRecordCount.setOpaque(true);
        lblRecordCount.setVisible(false);
        pnlRecordCountHolder.add(lblRecordCount, java.awt.BorderLayout.PAGE_END);

        pnlHeader.add(pnlRecordCountHolder, java.awt.BorderLayout.LINE_END);

        add(pnlHeader, java.awt.BorderLayout.PAGE_START);

        pnlBody.setOpaque(false);
        pnlBody.setLayout(new java.awt.BorderLayout(0, 12));

        pnlTop.setOpaque(false);
        pnlTop.setLayout(new java.awt.BorderLayout(0, 8));

        lblWelcome.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblWelcome.setForeground(new java.awt.Color(91, 103, 120));
        lblWelcome.setText("Bienvenido(a)");
        pnlTop.add(lblWelcome, java.awt.BorderLayout.PAGE_START);

        pnlIndicators.setOpaque(false);
        pnlIndicators.setLayout(new java.awt.GridLayout(2, 5, 10, 10));

        pnlTileClients.setBackground(new java.awt.Color(255, 255, 255));
        pnlTileClients.setBorder(javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(220, 226, 234)), javax.swing.BorderFactory.createEmptyBorder(8, 12, 8, 10)));
        pnlTileClients.setToolTipText("Abrir: Clientes registrados");
        pnlTileClients.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                pnlTileClientsMouseClicked(evt);
            }
        });
        pnlTileClients.setLayout(new java.awt.BorderLayout(0, 2));

        lblTileClients.setForeground(new java.awt.Color(91, 103, 120));
        lblTileClients.setText("Clientes registrados");
        pnlTileClients.add(lblTileClients, java.awt.BorderLayout.PAGE_START);

        lblClientsValue.setFont(new java.awt.Font("Segoe UI", 1, 24)); // NOI18N
        lblClientsValue.setForeground(new java.awt.Color(15, 31, 54));
        lblClientsValue.setText("-");
        pnlTileClients.add(lblClientsValue, java.awt.BorderLayout.CENTER);

        pnlIndicators.add(pnlTileClients);

        pnlTileEquipment.setBackground(new java.awt.Color(255, 255, 255));
        pnlTileEquipment.setBorder(javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(220, 226, 234)), javax.swing.BorderFactory.createEmptyBorder(8, 12, 8, 10)));
        pnlTileEquipment.setToolTipText("Abrir: Equipos");
        pnlTileEquipment.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                pnlTileEquipmentMouseClicked(evt);
            }
        });
        pnlTileEquipment.setLayout(new java.awt.BorderLayout(0, 2));

        lblTileEquipment.setForeground(new java.awt.Color(91, 103, 120));
        lblTileEquipment.setText("Equipos");
        pnlTileEquipment.add(lblTileEquipment, java.awt.BorderLayout.PAGE_START);

        lblEquipmentValue.setFont(new java.awt.Font("Segoe UI", 1, 24)); // NOI18N
        lblEquipmentValue.setForeground(new java.awt.Color(15, 31, 54));
        lblEquipmentValue.setText("-");
        pnlTileEquipment.add(lblEquipmentValue, java.awt.BorderLayout.CENTER);

        pnlIndicators.add(pnlTileEquipment);

        pnlTileTechnicians.setBackground(new java.awt.Color(255, 255, 255));
        pnlTileTechnicians.setBorder(javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(220, 226, 234)), javax.swing.BorderFactory.createEmptyBorder(8, 12, 8, 10)));
        pnlTileTechnicians.setToolTipText("Abrir: Técnicos registrados");
        pnlTileTechnicians.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                pnlTileTechniciansMouseClicked(evt);
            }
        });
        pnlTileTechnicians.setLayout(new java.awt.BorderLayout(0, 2));

        lblTileTechnicians.setForeground(new java.awt.Color(91, 103, 120));
        lblTileTechnicians.setText("Técnicos registrados");
        pnlTileTechnicians.add(lblTileTechnicians, java.awt.BorderLayout.PAGE_START);

        lblTechniciansValue.setFont(new java.awt.Font("Segoe UI", 1, 24)); // NOI18N
        lblTechniciansValue.setForeground(new java.awt.Color(15, 31, 54));
        lblTechniciansValue.setText("-");
        pnlTileTechnicians.add(lblTechniciansValue, java.awt.BorderLayout.CENTER);

        pnlIndicators.add(pnlTileTechnicians);

        pnlTilePendingOrders.setBackground(new java.awt.Color(255, 255, 255));
        pnlTilePendingOrders.setBorder(javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(220, 226, 234)), javax.swing.BorderFactory.createEmptyBorder(8, 12, 8, 10)));
        pnlTilePendingOrders.setToolTipText("Abrir: Órdenes pendientes");
        pnlTilePendingOrders.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                pnlTilePendingOrdersMouseClicked(evt);
            }
        });
        pnlTilePendingOrders.setLayout(new java.awt.BorderLayout(0, 2));

        lblTilePendingOrders.setForeground(new java.awt.Color(91, 103, 120));
        lblTilePendingOrders.setText("Órdenes pendientes");
        pnlTilePendingOrders.add(lblTilePendingOrders, java.awt.BorderLayout.PAGE_START);

        lblPendingOrdersValue.setFont(new java.awt.Font("Segoe UI", 1, 24)); // NOI18N
        lblPendingOrdersValue.setForeground(new java.awt.Color(15, 31, 54));
        lblPendingOrdersValue.setText("-");
        pnlTilePendingOrders.add(lblPendingOrdersValue, java.awt.BorderLayout.CENTER);

        pnlIndicators.add(pnlTilePendingOrders);

        pnlTileInProgressOrders.setBackground(new java.awt.Color(255, 255, 255));
        pnlTileInProgressOrders.setBorder(javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(220, 226, 234)), javax.swing.BorderFactory.createEmptyBorder(8, 12, 8, 10)));
        pnlTileInProgressOrders.setToolTipText("Abrir: Órdenes en proceso");
        pnlTileInProgressOrders.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                pnlTileInProgressOrdersMouseClicked(evt);
            }
        });
        pnlTileInProgressOrders.setLayout(new java.awt.BorderLayout(0, 2));

        lblTileInProgressOrders.setForeground(new java.awt.Color(91, 103, 120));
        lblTileInProgressOrders.setText("Órdenes en proceso");
        pnlTileInProgressOrders.add(lblTileInProgressOrders, java.awt.BorderLayout.PAGE_START);

        lblInProgressOrdersValue.setFont(new java.awt.Font("Segoe UI", 1, 24)); // NOI18N
        lblInProgressOrdersValue.setForeground(new java.awt.Color(15, 31, 54));
        lblInProgressOrdersValue.setText("-");
        pnlTileInProgressOrders.add(lblInProgressOrdersValue, java.awt.BorderLayout.CENTER);

        pnlIndicators.add(pnlTileInProgressOrders);

        pnlTileCompletedOrders.setBackground(new java.awt.Color(255, 255, 255));
        pnlTileCompletedOrders.setBorder(javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(220, 226, 234)), javax.swing.BorderFactory.createEmptyBorder(8, 12, 8, 10)));
        pnlTileCompletedOrders.setToolTipText("Abrir: Órdenes completadas");
        pnlTileCompletedOrders.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                pnlTileCompletedOrdersMouseClicked(evt);
            }
        });
        pnlTileCompletedOrders.setLayout(new java.awt.BorderLayout(0, 2));

        lblTileCompletedOrders.setForeground(new java.awt.Color(91, 103, 120));
        lblTileCompletedOrders.setText("Órdenes completadas");
        pnlTileCompletedOrders.add(lblTileCompletedOrders, java.awt.BorderLayout.PAGE_START);

        lblCompletedOrdersValue.setFont(new java.awt.Font("Segoe UI", 1, 24)); // NOI18N
        lblCompletedOrdersValue.setForeground(new java.awt.Color(15, 31, 54));
        lblCompletedOrdersValue.setText("-");
        pnlTileCompletedOrders.add(lblCompletedOrdersValue, java.awt.BorderLayout.CENTER);

        pnlIndicators.add(pnlTileCompletedOrders);

        pnlTileUpcomingMaintenance.setBackground(new java.awt.Color(255, 255, 255));
        pnlTileUpcomingMaintenance.setBorder(javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(220, 226, 234)), javax.swing.BorderFactory.createEmptyBorder(8, 12, 8, 10)));
        pnlTileUpcomingMaintenance.setToolTipText("Abrir: Mantenimientos próximos (30 días)");
        pnlTileUpcomingMaintenance.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                pnlTileUpcomingMaintenanceMouseClicked(evt);
            }
        });
        pnlTileUpcomingMaintenance.setLayout(new java.awt.BorderLayout(0, 2));

        lblTileUpcomingMaintenance.setForeground(new java.awt.Color(91, 103, 120));
        lblTileUpcomingMaintenance.setText("Mantenimientos próximos (30 días)");
        pnlTileUpcomingMaintenance.add(lblTileUpcomingMaintenance, java.awt.BorderLayout.PAGE_START);

        lblUpcomingMaintenanceValue.setFont(new java.awt.Font("Segoe UI", 1, 24)); // NOI18N
        lblUpcomingMaintenanceValue.setForeground(new java.awt.Color(15, 31, 54));
        lblUpcomingMaintenanceValue.setText("-");
        pnlTileUpcomingMaintenance.add(lblUpcomingMaintenanceValue, java.awt.BorderLayout.CENTER);

        pnlIndicators.add(pnlTileUpcomingMaintenance);

        pnlTileLowStock.setBackground(new java.awt.Color(255, 255, 255));
        pnlTileLowStock.setBorder(javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(220, 226, 234)), javax.swing.BorderFactory.createEmptyBorder(8, 12, 8, 10)));
        pnlTileLowStock.setToolTipText("Abrir: Repuestos con stock bajo");
        pnlTileLowStock.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                pnlTileLowStockMouseClicked(evt);
            }
        });
        pnlTileLowStock.setLayout(new java.awt.BorderLayout(0, 2));

        lblTileLowStock.setForeground(new java.awt.Color(91, 103, 120));
        lblTileLowStock.setText("Repuestos con stock bajo");
        pnlTileLowStock.add(lblTileLowStock, java.awt.BorderLayout.PAGE_START);

        lblLowStockValue.setFont(new java.awt.Font("Segoe UI", 1, 24)); // NOI18N
        lblLowStockValue.setForeground(new java.awt.Color(15, 31, 54));
        lblLowStockValue.setText("-");
        pnlTileLowStock.add(lblLowStockValue, java.awt.BorderLayout.CENTER);

        pnlIndicators.add(pnlTileLowStock);

        pnlTileCompletedValue.setBackground(new java.awt.Color(255, 255, 255));
        pnlTileCompletedValue.setBorder(javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(220, 226, 234)), javax.swing.BorderFactory.createEmptyBorder(8, 12, 8, 10)));
        pnlTileCompletedValue.setToolTipText("Abrir: Valor de trabajos completados");
        pnlTileCompletedValue.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                pnlTileCompletedValueMouseClicked(evt);
            }
        });
        pnlTileCompletedValue.setLayout(new java.awt.BorderLayout(0, 2));

        lblTileCompletedValue.setForeground(new java.awt.Color(91, 103, 120));
        lblTileCompletedValue.setText("Valor de trabajos completados");
        pnlTileCompletedValue.add(lblTileCompletedValue, java.awt.BorderLayout.PAGE_START);

        lblCompletedValueValue.setFont(new java.awt.Font("Segoe UI", 1, 24)); // NOI18N
        lblCompletedValueValue.setForeground(new java.awt.Color(15, 31, 54));
        lblCompletedValueValue.setText("-");
        pnlTileCompletedValue.add(lblCompletedValueValue, java.awt.BorderLayout.CENTER);

        pnlIndicators.add(pnlTileCompletedValue);

        pnlTilePendingAlerts.setBackground(new java.awt.Color(255, 255, 255));
        pnlTilePendingAlerts.setBorder(javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(220, 226, 234)), javax.swing.BorderFactory.createEmptyBorder(8, 12, 8, 10)));
        pnlTilePendingAlerts.setToolTipText("Abrir: Alertas pendientes");
        pnlTilePendingAlerts.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                pnlTilePendingAlertsMouseClicked(evt);
            }
        });
        pnlTilePendingAlerts.setLayout(new java.awt.BorderLayout(0, 2));

        lblTilePendingAlerts.setForeground(new java.awt.Color(91, 103, 120));
        lblTilePendingAlerts.setText("Alertas pendientes");
        pnlTilePendingAlerts.add(lblTilePendingAlerts, java.awt.BorderLayout.PAGE_START);

        lblPendingAlertsValue.setFont(new java.awt.Font("Segoe UI", 1, 24)); // NOI18N
        lblPendingAlertsValue.setForeground(new java.awt.Color(15, 31, 54));
        lblPendingAlertsValue.setText("-");
        pnlTilePendingAlerts.add(lblPendingAlertsValue, java.awt.BorderLayout.CENTER);

        pnlIndicators.add(pnlTilePendingAlerts);

        pnlTop.add(pnlIndicators, java.awt.BorderLayout.CENTER);

        pnlBody.add(pnlTop, java.awt.BorderLayout.PAGE_START);

        splDashboard.setBorder(javax.swing.BorderFactory.createEmptyBorder(0, 0, 0, 0));
        splDashboard.setDividerSize(8);
        splDashboard.setResizeWeight(0.65);
        splDashboard.setOpaque(false);

        pnlOrdersCard.setBackground(new java.awt.Color(255, 255, 255));
        pnlOrdersCard.setBorder(javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(220, 226, 234)), javax.swing.BorderFactory.createEmptyBorder(12, 14, 12, 14)));
        pnlOrdersCard.setLayout(new java.awt.BorderLayout(0, 8));

        lblRecentOrders.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        lblRecentOrders.setForeground(new java.awt.Color(15, 31, 54));
        lblRecentOrders.setText("Últimas órdenes de trabajo");
        lblRecentOrders.setBorder(javax.swing.BorderFactory.createEmptyBorder(0, 0, 6, 0));
        pnlOrdersCard.add(lblRecentOrders, java.awt.BorderLayout.PAGE_START);

        scrOrders.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(220, 226, 234)));

        tblOrders.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Orden", "Cliente", "Equipo", "Fecha", "Estado", "Total"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false, false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        tblOrders.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                tblOrdersMouseClicked(evt);
            }
        });
        scrOrders.setViewportView(tblOrders);

        pnlOrdersCard.add(scrOrders, java.awt.BorderLayout.CENTER);

        splDashboard.setLeftComponent(pnlOrdersCard);

        pnlAlertsCard.setBackground(new java.awt.Color(255, 255, 255));
        pnlAlertsCard.setBorder(javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(220, 226, 234)), javax.swing.BorderFactory.createEmptyBorder(12, 14, 12, 14)));
        pnlAlertsCard.setLayout(new java.awt.BorderLayout(0, 8));

        lblRecentAlerts.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        lblRecentAlerts.setForeground(new java.awt.Color(15, 31, 54));
        lblRecentAlerts.setText("Alertas recientes");
        lblRecentAlerts.setBorder(javax.swing.BorderFactory.createEmptyBorder(0, 0, 6, 0));
        pnlAlertsCard.add(lblRecentAlerts, java.awt.BorderLayout.PAGE_START);

        scrAlerts.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(220, 226, 234)));

        tblAlerts.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Fecha", "Severidad", "Alerta"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        scrAlerts.setViewportView(tblAlerts);

        pnlAlertsCard.add(scrAlerts, java.awt.BorderLayout.CENTER);

        splDashboard.setRightComponent(pnlAlertsCard);

        pnlBody.add(splDashboard, java.awt.BorderLayout.CENTER);

        add(pnlBody, java.awt.BorderLayout.CENTER);
    }// </editor-fold>//GEN-END:initComponents

    private void pnlTileClientsMouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_pnlTileClientsMouseClicked
        openModule("clients");
    }//GEN-LAST:event_pnlTileClientsMouseClicked

    private void pnlTileEquipmentMouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_pnlTileEquipmentMouseClicked
        openModule("equipment");
    }//GEN-LAST:event_pnlTileEquipmentMouseClicked

    private void pnlTileTechniciansMouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_pnlTileTechniciansMouseClicked
        openModule("technicians");
    }//GEN-LAST:event_pnlTileTechniciansMouseClicked

    private void pnlTilePendingOrdersMouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_pnlTilePendingOrdersMouseClicked
        openModule("workOrders");
    }//GEN-LAST:event_pnlTilePendingOrdersMouseClicked

    private void pnlTileInProgressOrdersMouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_pnlTileInProgressOrdersMouseClicked
        openModule("workOrders");
    }//GEN-LAST:event_pnlTileInProgressOrdersMouseClicked

    private void pnlTileCompletedOrdersMouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_pnlTileCompletedOrdersMouseClicked
        openModule("workOrders");
    }//GEN-LAST:event_pnlTileCompletedOrdersMouseClicked

    private void pnlTileUpcomingMaintenanceMouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_pnlTileUpcomingMaintenanceMouseClicked
        openModule("schedules");
    }//GEN-LAST:event_pnlTileUpcomingMaintenanceMouseClicked

    private void pnlTileLowStockMouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_pnlTileLowStockMouseClicked
        openModule("stockAlerts");
    }//GEN-LAST:event_pnlTileLowStockMouseClicked

    private void pnlTileCompletedValueMouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_pnlTileCompletedValueMouseClicked
        openModule("reportOrders");
    }//GEN-LAST:event_pnlTileCompletedValueMouseClicked

    private void pnlTilePendingAlertsMouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_pnlTilePendingAlertsMouseClicked
        openModule("alerts");
    }//GEN-LAST:event_pnlTilePendingAlertsMouseClicked

    private void tblOrdersMouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_tblOrdersMouseClicked
        if (evt.getClickCount() == 2) {
            openModule("workOrders");
        }
    }//GEN-LAST:event_tblOrdersMouseClicked

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JLabel lblClientsValue;
    private javax.swing.JLabel lblCompletedOrdersValue;
    private javax.swing.JLabel lblCompletedValueValue;
    private javax.swing.JLabel lblDescription;
    private javax.swing.JLabel lblEquipmentValue;
    private javax.swing.JLabel lblInProgressOrdersValue;
    private javax.swing.JLabel lblLowStockValue;
    private javax.swing.JLabel lblPendingAlertsValue;
    private javax.swing.JLabel lblPendingOrdersValue;
    private javax.swing.JLabel lblRecentAlerts;
    private javax.swing.JLabel lblRecentOrders;
    private javax.swing.JLabel lblRecordCount;
    private javax.swing.JLabel lblTechniciansValue;
    private javax.swing.JLabel lblTileClients;
    private javax.swing.JLabel lblTileCompletedOrders;
    private javax.swing.JLabel lblTileCompletedValue;
    private javax.swing.JLabel lblTileEquipment;
    private javax.swing.JLabel lblTileInProgressOrders;
    private javax.swing.JLabel lblTileLowStock;
    private javax.swing.JLabel lblTilePendingAlerts;
    private javax.swing.JLabel lblTilePendingOrders;
    private javax.swing.JLabel lblTileTechnicians;
    private javax.swing.JLabel lblTileUpcomingMaintenance;
    private javax.swing.JLabel lblTitle;
    private javax.swing.JLabel lblUpcomingMaintenanceValue;
    private javax.swing.JLabel lblWelcome;
    private javax.swing.JPanel pnlAlertsCard;
    private javax.swing.JPanel pnlBody;
    private javax.swing.JPanel pnlHeader;
    private javax.swing.JPanel pnlIndicators;
    private javax.swing.JPanel pnlOrdersCard;
    private javax.swing.JPanel pnlRecordCountHolder;
    private javax.swing.JPanel pnlTileClients;
    private javax.swing.JPanel pnlTileCompletedOrders;
    private javax.swing.JPanel pnlTileCompletedValue;
    private javax.swing.JPanel pnlTileEquipment;
    private javax.swing.JPanel pnlTileInProgressOrders;
    private javax.swing.JPanel pnlTileLowStock;
    private javax.swing.JPanel pnlTilePendingAlerts;
    private javax.swing.JPanel pnlTilePendingOrders;
    private javax.swing.JPanel pnlTileTechnicians;
    private javax.swing.JPanel pnlTileUpcomingMaintenance;
    private javax.swing.JPanel pnlTitles;
    private javax.swing.JPanel pnlTop;
    private javax.swing.JScrollPane scrAlerts;
    private javax.swing.JScrollPane scrOrders;
    private javax.swing.JSplitPane splDashboard;
    private javax.swing.JTable tblAlerts;
    private javax.swing.JTable tblOrders;
    // End of variables declaration//GEN-END:variables
}
