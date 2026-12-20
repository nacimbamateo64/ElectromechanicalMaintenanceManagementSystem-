package ec.edu.espe.electromechanicalmaintenancemanagementsystem.controller;

import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.*;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Coordinates the business process of a work order: checks the permissions of the user,
 * delegates the rules to WorkOrderService and saves every changed document in MongoDB Atlas.
 */
public class WorkOrderController extends BaseController {

    public WorkOrderController(AppContext context) {
        super(context);
    }

    private WorkOrderService service() {
        return new WorkOrderService(state(), BillingCalculator.vatRateOf(state()));
    }

    /** VAT rate in force, proposed for new orders and shown on screen. */
    public BigDecimal getVatRate() {
        return BillingCalculator.vatRateOf(state());
    }

    /** All orders for administrators/receptionists; only the assigned ones for a technician. */
    public List<WorkOrder> getVisibleOrders() {
        if (context.can(Permission.VIEW_ALL_ORDERS)) {
            return new ArrayList<>(state().orders);
        }
        require(Permission.VIEW_ASSIGNED_ORDERS);
        return state().findOrdersByTechnician(context.getCurrentUser().getTechnicianId());
    }

    public WorkOrder findOrder(int orderId) {
        WorkOrder order = state().findOrder(orderId);
        if (order == null) {
            throw new IllegalArgumentException("La orden #" + orderId + " no existe.");
        }
        requireVisible(order);
        return order;
    }

    public WorkOrder createOrder(int clientId, int equipmentId, int serviceId, int technicianId, String priority,
            String description) {
        require(Permission.CREATE_ORDERS);
        WorkOrder order = service().createOrder(clientId, equipmentId, serviceId, technicianId, priority, description);
        persist(() -> {
            saveOrderWithChildren(order);
            store().saveEquipment(state().findEquipment(equipmentId));
            if (order.getTechnician() != null) {
                store().saveTechnician(order.getTechnician());
            }
        });
        return order;
    }

    public void assignTechnician(int orderId, int technicianId) {
        require(Permission.CREATE_ORDERS);
        WorkOrder order = findOrder(orderId);
        Technician previous = order.getTechnician();
        service().assignTechnician(order, technicianId);
        persist(() -> {
            saveOrder(order);
            store().saveTechnician(order.getTechnician());
            if (previous != null && previous != order.getTechnician()) {
                store().saveTechnician(previous);
            }
        });
    }

    public void changeService(int orderId, int serviceId) {
        require(Permission.CREATE_ORDERS);
        WorkOrder order = findOrder(orderId);
        service().changeService(order, serviceId);
        persist(() -> saveOrder(order));
    }

    public void updatePriority(int orderId, String priority) {
        require(Permission.CREATE_ORDERS);
        WorkOrder order = findOrder(orderId);
        service().updatePriority(order, priority);
        persist(() -> saveOrder(order));
    }

    public MaintenanceTask addTask(int orderId, String description, String type, float hours, boolean mandatory) {
        context.requireAny(Permission.EXECUTE_ORDERS, Permission.CREATE_ORDERS);
        WorkOrder order = findOrder(orderId);
        MaintenanceTask task = service().addTask(order, description, type, hours, mandatory);
        persist(() -> store().saveTask(task, orderId));
        return task;
    }

    public void removeTask(int orderId, int taskId) {
        context.requireAny(Permission.EXECUTE_ORDERS, Permission.CREATE_ORDERS);
        WorkOrder order = findOrder(orderId);
        service().removeTask(order, taskId);
        persist(() -> store().deleteTask(taskId));
    }

    public void setTaskCompleted(int orderId, int taskId, boolean completed) {
        require(Permission.EXECUTE_ORDERS);
        WorkOrder order = findOrder(orderId);
        service().setTaskCompleted(order, taskId, completed);
        persist(() -> {
            store().saveTask(order.findTask(taskId), orderId);
            saveOrder(order);
        });
    }

    public void addPart(int orderId, int partId, int quantity) {
        context.requireAny(Permission.EXECUTE_ORDERS, Permission.CREATE_ORDERS);
        WorkOrder order = findOrder(orderId);
        service().addPart(order, partId, quantity);
        persist(() -> saveOrder(order));
    }

    public void removePart(int orderId, int partId) {
        context.requireAny(Permission.EXECUTE_ORDERS, Permission.CREATE_ORDERS);
        WorkOrder order = findOrder(orderId);
        service().removePart(order, partId);
        persist(() -> saveOrder(order));
    }

    /** Additional labor, authorised discount and tax rate (in percent). */
    public void updateAdjustments(int orderId, BigDecimal additionalLabor, BigDecimal discount, BigDecimal taxRate) {
        require(Permission.CREATE_ORDERS);
        WorkOrder order = findOrder(orderId);
        BillingCalculator.validateAdjustments(order, additionalLabor, discount, taxRate);
        service().updateAdjustments(order, additionalLabor, discount, taxRate);
        persist(() -> saveOrder(order));
    }

    /** Price breakdown of a new order (not saved yet) with the service chosen on screen. */
    public CostSummary previewNewOrderCost(MaintenanceService service, BigDecimal additionalLabor, BigDecimal discount,
            BigDecimal taxRate) {
        BigDecimal price = service == null ? BigDecimal.ZERO : service.calculatePrice();
        return BillingCalculator.calculate(price, additionalLabor, List.of(), discount, taxRate);
    }

    /** Price breakdown with the values typed on screen, WITHOUT saving them (live calculation). */
    public CostSummary previewCost(int orderId, BigDecimal additionalLabor, BigDecimal discount, BigDecimal taxRate) {
        WorkOrder order = findOrder(orderId);
        return BillingCalculator.calculate(order.calculatePrice(), additionalLabor, order.getPartUsages(), discount, taxRate);
    }

    public void startOrder(int orderId) {
        context.requireAny(Permission.EXECUTE_ORDERS, Permission.CREATE_ORDERS);
        WorkOrder order = findOrder(orderId);
        service().startOrder(order);
        persist(() -> saveOrder(order));
    }

    /** Finishes the order: tasks, inventory, technician, equipment, history and alerts are saved. */
    public WorkOrderService.CompletionResult completeOrder(int orderId) {
        require(Permission.EXECUTE_ORDERS);
        WorkOrder order = findOrder(orderId);
        WorkOrderService.CompletionResult result = service().completeOrder(order);
        persist(() -> {
            saveOrderWithChildren(order);
            for (Part part : result.getChangedParts()) {
                store().savePart(part);
            }
            store().saveHistory(result.getHistory());
            store().saveTechnician(result.getTechnician());
            if (result.getEquipment() != null) {
                store().saveEquipment(result.getEquipment());
            }
            for (Alert alert : result.getNewAlerts()) {
                store().saveAlert(alert, 0);
            }
        });
        return result;
    }

    public void cancelOrder(int orderId) {
        require(Permission.CANCEL_ORDERS);
        WorkOrder order = findOrder(orderId);
        Technician technician = order.getTechnician();
        service().cancelOrder(order);
        persist(() -> {
            saveOrder(order);
            if (technician != null) {
                store().saveTechnician(technician);
            }
        });
    }

    // ---------------------------------------------------------------- data for the form

    public List<Client> getClients() {
        return new ArrayList<>(state().clients);
    }

    public List<Equipment> getEquipmentOf(int clientId) {
        return new EquipmentController(context).getEquipmentOf(clientId);
    }

    public List<MaintenanceService> getActiveServices() {
        return MaintenancePriceCatalog.getActiveServices();
    }

    public List<Technician> getTechnicians() {
        return new ArrayList<>(state().technicians);
    }

    public List<Part> getParts() {
        return new ArrayList<>(state().parts);
    }

    public String clientName(int clientId) {
        Client client = state().findClient(clientId);
        return client == null ? "Sin cliente" : client.getName();
    }

    public String equipmentName(int equipmentId) {
        Equipment equipment = state().findEquipment(equipmentId);
        return equipment == null ? "Sin equipo" : equipment.getName();
    }

    /** A technician can only work on the orders assigned to him/her. */
    private void requireVisible(WorkOrder order) {
        if (context.can(Permission.VIEW_ALL_ORDERS)) {
            return;
        }
        int technicianId = context.getCurrentUser().getTechnicianId();
        if (order.getTechnician() == null || order.getTechnician().getTechnicianId() != technicianId) {
            throw new PermissionDeniedException("La orden #" + order.getWorkOrderId() + " no está asignada a su usuario.");
        }
    }
}
