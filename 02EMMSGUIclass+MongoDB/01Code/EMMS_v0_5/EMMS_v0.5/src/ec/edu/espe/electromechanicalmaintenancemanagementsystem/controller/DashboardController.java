package ec.edu.espe.electromechanicalmaintenancemanagementsystem.controller;

import ec.edu.espe.electromechanicalmaintenancemanagementsystem.utils.MoneyUtils;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.*;
import java.math.BigDecimal;
import java.util.List;

import java.time.LocalDate;

/** Real indicators of the main panel, calculated from the data loaded from MongoDB. */
public class DashboardController extends BaseController {

    public DashboardController(AppContext context) {
        super(context);
    }

    public Summary calculateSummary() {
        require(Permission.VIEW_DASHBOARD);
        SystemState data = state();
        BigDecimal completedValue = BigDecimal.ZERO;
        for (WorkOrder order : data.orders) {
            if (order.getStatusType() == WorkOrderStatus.COMPLETED) {
                completedValue = completedValue.add(order.calculateBillableTotal());
            }
        }
        int upcoming = 0;
        LocalDate today = LocalDate.now();
        for (MaintenanceSchedule schedule : data.schedules) {
            try {
                if (schedule.isDueWithinDays(today, 30)) {
                    upcoming++;
                }
            } catch (RuntimeException invalidDate) {
                System.err.println("Fecha inválida en la programación " + schedule.getScheduleId());
            }
        }
        int lowStock = 0;
        for (Part part : data.parts) {
            if (part.needsRestock()) {
                lowStock++;
            }
        }
        int pendingAlerts = 0;
        for (Alert alert : data.alerts) {
            if (alert.isPending()) {
                pendingAlerts++;
            }
        }
        return new Summary(data.clients.size(), data.equipments.size(), data.technicians.size(),
                data.countOrdersWithStatus(WorkOrderStatus.PENDING), data.countOrdersWithStatus(WorkOrderStatus.IN_PROGRESS),
                data.countOrdersWithStatus(WorkOrderStatus.COMPLETED), upcoming, lowStock,
                MoneyUtils.round(completedValue), pendingAlerts);
    }

    /** Most recent orders first (highest ID). */
    public List<WorkOrder> getRecentOrders(int limit) {
        List<WorkOrder> orders = new WorkOrderController(context).getVisibleOrders();
        orders.sort((a, b) -> Integer.compare(b.getWorkOrderId(), a.getWorkOrderId()));
        return orders.subList(0, Math.min(limit, orders.size()));
    }

    public List<Alert> getRecentAlerts(int limit) {
        List<Alert> pending = new AlertController(context).getPending();
        return pending.subList(0, Math.min(limit, pending.size()));
    }

    /** Immutable set of indicators. */
    public static final class Summary {
        public final int clients;
        public final int equipment;
        public final int technicians;
        public final int pendingOrders;
        public final int inProgressOrders;
        public final int completedOrders;
        public final int upcomingMaintenance;
        public final int lowStockParts;
        public final BigDecimal completedValue;
        public final int pendingAlerts;

        Summary(int clients, int equipment, int technicians, int pendingOrders, int inProgressOrders,
                int completedOrders, int upcomingMaintenance, int lowStockParts, BigDecimal completedValue,
                int pendingAlerts) {
            this.clients = clients;
            this.equipment = equipment;
            this.technicians = technicians;
            this.pendingOrders = pendingOrders;
            this.inProgressOrders = inProgressOrders;
            this.completedOrders = completedOrders;
            this.upcomingMaintenance = upcomingMaintenance;
            this.lowStockParts = lowStockParts;
            this.completedValue = completedValue;
            this.pendingAlerts = pendingAlerts;
        }
    }
}
