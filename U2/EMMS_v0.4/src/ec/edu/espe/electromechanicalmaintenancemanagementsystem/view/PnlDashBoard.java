package ec.edu.espe.electromechanicalmaintenancemanagementsystem.view;

import ec.edu.espe.electromechanicalmaintenancemanagementsystem.controller.AppContext;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.controller.DashboardController;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.controller.WorkOrderController;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.Alert;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.ReportGenerator;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.WorkOrder;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.GridLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;

/** Main panel with REAL indicators calculated from the data of MongoDB Atlas. */
public class PnlDashboard extends ModulePanel {
    private final DashboardController controller;
    private final WorkOrderController orderController;
    private final Navigator navigator;
    private final JLabel lblWelcome = new JLabel();
    private final JLabel[] values = new JLabel[10];
    private final DefaultTableModel ordersModel = UiKit.readOnlyModel("Orden", "Cliente", "Equipo", "Fecha", "Estado",
            "Total");
    private final DefaultTableModel alertsModel = UiKit.readOnlyModel("Fecha", "Severidad", "Alerta");

    public PnlDashboard(AppContext context, Navigator navigator) {
        super(context, "Panel principal", "Resumen operativo actualizado con la información registrada en el sistema.");
        this.controller = new DashboardController(context);
        this.orderController = new WorkOrderController(context);
        this.navigator = navigator;

        lblWelcome.setFont(Theme.FONT_UI);
        lblWelcome.setForeground(Theme.TEXT_MUTED);

        String[][] tiles = {
            {"Clientes registrados", "clients"}, {"Equipos", "equipment"}, {"Técnicos registrados", "technicians"},
            {"Órdenes pendientes", "workOrders"}, {"Órdenes en proceso", "workOrders"},
            {"Órdenes completadas", "workOrders"}, {"Mantenimientos próximos (30 días)", "schedules"},
            {"Repuestos con stock bajo", "stockAlerts"}, {"Valor de trabajos completados", "reportOrders"},
            {"Alertas pendientes", "alerts"}};
        Color[] accents = {Theme.NAVY_LIGHT, Theme.NAVY_LIGHT, Theme.NAVY_LIGHT, Theme.STATUS_PENDING_FG,
            Theme.STATUS_PROGRESS_FG, Theme.STATUS_DONE_FG, Theme.BLUE, Theme.AMBER, Theme.GREEN, Theme.RED};
        JPanel grid = new JPanel(new GridLayout(2, 5, 10, 10));
        grid.setOpaque(false);
        for (int i = 0; i < tiles.length; i++) {
            grid.add(tile(i, tiles[i][0], tiles[i][1], accents[i]));
        }

        JTable orders = UiKit.table(ordersModel);
        UiKit.setWidths(orders, 50, 190, 160, 85, 95, 80);
        UiKit.statusColumn(orders, 4);
        UiKit.alignRight(orders, 5);
        orders.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent event) {
                if (event.getClickCount() == 2) {
                    navigator.open("workOrders");
                }
            }
        });
        JPanel ordersCard = UiKit.card();
        ordersCard.add(UiKit.sectionTitle("Últimas órdenes de trabajo"), BorderLayout.NORTH);
        ordersCard.add(UiKit.scroll(orders), BorderLayout.CENTER);

        JTable alerts = UiKit.table(alertsModel);
        UiKit.setWidths(alerts, 85, 70, 300);
        UiKit.statusColumn(alerts, 1);
        JPanel alertsCard = UiKit.card();
        alertsCard.add(UiKit.sectionTitle("Alertas recientes"), BorderLayout.NORTH);
        alertsCard.add(UiKit.scroll(alerts), BorderLayout.CENTER);

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, ordersCard, alertsCard);
        split.setResizeWeight(0.65);
        split.setBorder(BorderFactory.createEmptyBorder());
        split.setOpaque(false);
        split.setDividerSize(8);

        JPanel top = new JPanel(new BorderLayout(0, 8));
        top.setOpaque(false);
        top.add(lblWelcome, BorderLayout.NORTH);
        top.add(grid, BorderLayout.CENTER);
        JPanel body = new JPanel(new BorderLayout(0, 12));
        body.setOpaque(false);
        body.add(top, BorderLayout.NORTH);
        body.add(split, BorderLayout.CENTER);
        setContent(body);
    }

    private JPanel tile(int index, String title, String target, Color accent) {
        JPanel tile = new JPanel(new BorderLayout(0, 2));
        tile.setBackground(Theme.SURFACE);
        tile.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(Theme.BORDER),
                        BorderFactory.createMatteBorder(0, 4, 0, 0, accent)),
                BorderFactory.createEmptyBorder(8, 12, 8, 10)));
        JLabel lblTitle = new JLabel(title);
        lblTitle.setFont(Theme.FONT_SMALL);
        lblTitle.setForeground(Theme.TEXT_MUTED);
        values[index] = new JLabel("-");
        values[index].setFont(Theme.FONT_KPI);
        values[index].setForeground(Theme.NAVY);
        tile.add(lblTitle, BorderLayout.NORTH);
        tile.add(values[index], BorderLayout.CENTER);
        tile.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        tile.setToolTipText("Abrir: " + title);
        tile.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent event) {
                navigator.open(target);
            }

            @Override
            public void mouseEntered(MouseEvent event) {
                tile.setBackground(Theme.HOVER);
            }

            @Override
            public void mouseExited(MouseEvent event) {
                tile.setBackground(Theme.SURFACE);
            }
        });
        return tile;
    }

    @Override
    public void refreshData() {
        DashboardController.Summary summary = controller.calculateSummary();
        Object[] numbers = {summary.clients, summary.equipment, summary.technicians, summary.pendingOrders,
            summary.inProgressOrders, summary.completedOrders, summary.upcomingMaintenance, summary.lowStockParts,
            ReportGenerator.money(summary.completedValue), summary.pendingAlerts};
        for (int i = 0; i < numbers.length; i++) {
            values[i].setText(String.valueOf(numbers[i]));
        }
        lblWelcome.setText("Bienvenido(a), " + context.getCurrentUser().getDisplayName() + " ("
                + context.getCurrentUser().getRoleType().getLabel() + ")  -  "
                + LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, d 'de' MMMM 'de' yyyy", Locale.forLanguageTag("es-EC"))));

        ordersModel.setRowCount(0);
        for (WorkOrder order : controller.getRecentOrders(12)) {
            ordersModel.addRow(new Object[]{order.getWorkOrderId(), orderController.clientName(order.getClientId()),
                orderController.equipmentName(order.getEquipmentId()), order.getCreationDate(),
                order.getStatusType().getLabel(), ReportGenerator.money(order.calculateBillableTotal())});
        }
        alertsModel.setRowCount(0);
        for (Alert alert : controller.getRecentAlerts(10)) {
            alertsModel.addRow(new Object[]{alert.getCreatedDate().isEmpty() ? "-" : alert.getCreatedDate(),
                alert.describeSeverity(), alert.getMessage()});
        }
        setRecordCount(ordersModel.getRowCount());
    }
}
