package ec.edu.espe.electromechanicalmaintenancemanagementsystem.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * BUSINESS LOGIC (Thursday requirement): complete life cycle of an electromechanical
 * maintenance order, from its creation to its completion.
 *
 * Rules implemented here:
 *  - an order needs a valid client and an equipment that belongs to that client;
 *  - only available technicians can be assigned;
 *  - parts cannot exceed the available stock;
 *  - an order cannot be completed while a mandatory task is pending;
 *  - completing the order updates the inventory exactly once;
 *  - the catalogue price is copied into the order, so later price changes do not alter it;
 *  - completed or cancelled orders cannot be modified and keep their history.
 *
 * This class only changes objects in memory; the controller saves the result in MongoDB.
 */
public class WorkOrderService {
    public static final String[] PRIORITIES = {"Low", "Medium", "High"};
    /**
     * Default tax rate (percent) for new orders. It is configurable for academic purposes
     * (JVM option -Demms.tax.rate=12) and is not presented as a verified legal obligation.
     */
    public static final java.math.BigDecimal DEFAULT_TAX_RATE =
            new java.math.BigDecimal(System.getProperty("emms.tax.rate", "15.00")).setScale(2, java.math.RoundingMode.HALF_UP);

    private final SystemState state;

    public WorkOrderService(SystemState state) {
        this.state = state;
    }

    // ------------------------------------------------------------------ creation

    public WorkOrder createOrder(int clientId, int equipmentId, int serviceId, int technicianId,
            String priority, String description) {
        Client client = state.findClient(clientId);
        if (client == null) {
            throw new IllegalArgumentException("Seleccione un cliente válido.");
        }
        Equipment equipment = state.findEquipment(equipmentId);
        if (equipment == null) {
            throw new IllegalArgumentException("Seleccione un equipo válido.");
        }
        if (!client.ownsEquipment(equipmentId)) {
            throw new IllegalArgumentException("El equipo " + equipment.getName() + " no pertenece al cliente "
                    + client.getName() + ".");
        }
        MaintenanceService service = requireActiveService(serviceId);
        String chosenPriority = normalizePriority(priority, service.getDefaultPriority());

        Technician technician = null;
        if (technicianId > 0) {
            technician = requireAvailableTechnician(technicianId);
        }

        String text = description == null || description.isBlank()
                ? service.getServiceName() + " - " + equipment.getName()
                : description.trim();
        WorkOrder order = new WorkOrder(state.nextOrderId(), text, chosenPriority,
                WorkOrderStatus.PENDING.getCode(), LocalDate.now().toString());
        order.applyService(service);
        order.updateAdjustments(BigDecimal.ZERO, BigDecimal.ZERO, DEFAULT_TAX_RATE);
        order.setClientId(clientId);
        order.setEquipmentId(equipmentId);
        if (technician != null) {
            technician.acceptWorkOrder(order);
        }
        order.addTask(new MaintenanceTask(state.nextTaskId(), "Ejecutar: " + service.getServiceName(),
                service.getTaskType(), 1.0f, false));
        state.orders.add(order);
        equipment.attachWorkOrder(order);

        if (service.requiresImmediateAttention()) {
            Alert alert = newAlert("Orden #" + order.getWorkOrderId() + " de emergencia para " + equipment.getName()
                    + ": requiere atención inmediata.", "High", "Orden #" + order.getWorkOrderId());
            order.addAlert(alert);
        }
        return order;
    }

    // ------------------------------------------------------------------ modifications

    public void assignTechnician(WorkOrder order, int technicianId) {
        requireModifiable(order);
        Technician current = order.getTechnician();
        if (current != null && current.getTechnicianId() == technicianId) {
            return;
        }
        Technician technician = requireAvailableTechnician(technicianId);
        if (current != null) {
            current.markAvailable();
        }
        technician.acceptWorkOrder(order);
    }

    /** Changes the service of an open order and copies the CURRENT catalogue price. */
    public void changeService(WorkOrder order, int serviceId) {
        requireModifiable(order);
        order.applyService(requireActiveService(serviceId));
    }

    public void updatePriority(WorkOrder order, String priority) {
        requireModifiable(order);
        order.setPriority(normalizePriority(priority, order.getPriority()));
    }

    public MaintenanceTask addTask(WorkOrder order, String description, String type, float hours, boolean mandatory) {
        requireModifiable(order);
        if (description == null || description.isBlank()) {
            throw new IllegalArgumentException("La descripción de la tarea es obligatoria.");
        }
        if (hours <= 0 || hours > 200) {
            throw new IllegalArgumentException("La duración estimada debe estar entre 0.1 y 200 horas.");
        }
        MaintenanceTask task = new MaintenanceTask(state.nextTaskId(), description.trim(),
                type == null || type.isBlank() ? "General" : type, hours, false);
        task.setMandatory(mandatory);
        order.addTask(task);
        return task;
    }

    public void removeTask(WorkOrder order, int taskId) {
        requireModifiable(order);
        if (!order.removeTask(taskId)) {
            throw new IllegalArgumentException("La tarea seleccionada no existe.");
        }
    }

    /** Marks a task as done (or pending again). The first completed task starts the order. */
    public void setTaskCompleted(WorkOrder order, int taskId, boolean completed) {
        requireModifiable(order);
        MaintenanceTask task = order.findTask(taskId);
        if (task == null) {
            throw new IllegalArgumentException("La tarea seleccionada no existe.");
        }
        if (completed) {
            if (!order.hasTechnician()) {
                throw new IllegalStateException("Asigne un técnico antes de registrar tareas completadas.");
            }
            task.executeTask();
            task.setCompletedDate(LocalDate.now().toString());
            if (order.getStatusType() == WorkOrderStatus.PENDING) {
                order.changeStatus(WorkOrderStatus.IN_PROGRESS);
            }
        } else {
            task.setIsCompleted(false);
            task.setCompletedDate("");
        }
    }

    /** Adds parts to the order after checking that the stock is enough. Stock is NOT deducted yet. */
    public void addPart(WorkOrder order, int partId, int quantity) {
        requireModifiable(order);
        if (quantity <= 0) {
            throw new IllegalArgumentException("La cantidad debe ser mayor que cero.");
        }
        Part part = state.findPart(partId);
        if (part == null) {
            throw new IllegalArgumentException("Seleccione un repuesto válido.");
        }
        int requested = order.quantityOfPart(partId) + quantity;
        if (requested > part.getStockQuantity()) {
            throw new IllegalArgumentException("Stock insuficiente de " + part.getName() + ": disponible "
                    + part.getStockQuantity() + ", solicitado " + requested + ".");
        }
        order.addPartUsage(new PartUsage(partId, part.getName(), quantity, part.getUnitPrice()));
    }

    public void removePart(WorkOrder order, int partId) {
        requireModifiable(order);
        if (!order.removePartUsage(partId)) {
            throw new IllegalArgumentException("El repuesto no está registrado en la orden.");
        }
    }

    public void updateAdjustments(WorkOrder order, BigDecimal additionalLabor, BigDecimal discount, BigDecimal taxRate) {
        requireModifiable(order);
        order.updateAdjustments(additionalLabor, discount, taxRate);
    }

    public void startOrder(WorkOrder order) {
        requireModifiable(order);
        if (!order.hasTechnician()) {
            throw new IllegalStateException("Asigne un técnico antes de iniciar la orden.");
        }
        order.changeStatus(WorkOrderStatus.IN_PROGRESS);
    }

    // ------------------------------------------------------------------ closing

    /**
     * Completes the order: checks tasks and stock, deducts the inventory ONCE, frees the
     * technician, writes the maintenance history and creates low-stock alerts.
     */
    public CompletionResult completeOrder(WorkOrder order) {
        requireModifiable(order);
        if (!order.hasTechnician()) {
            throw new IllegalStateException("La orden no tiene técnico asignado.");
        }
        if (order.countTasks() == 0) {
            throw new IllegalStateException("Registre al menos una tarea antes de finalizar la orden.");
        }
        if (!order.allMandatoryTasksCompleted()) {
            throw new IllegalStateException("No se puede finalizar: hay tareas obligatorias pendientes ("
                    + (order.countTasks() - order.countCompletedTasks()) + ").");
        }
        for (PartUsage usage : order.getPartUsages()) {
            Part part = state.findPart(usage.getPartId());
            if (part == null) {
                throw new IllegalStateException("El repuesto " + usage.getPartName() + " ya no existe en el inventario.");
            }
            if (!order.isInventoryDeducted() && usage.getQuantity() > part.getStockQuantity()) {
                throw new IllegalStateException("Stock insuficiente de " + part.getName() + ": disponible "
                        + part.getStockQuantity() + ", requerido " + usage.getQuantity() + ".");
            }
        }

        List<Part> changedParts = new ArrayList<>();
        if (!order.isInventoryDeducted()) {
            for (PartUsage usage : order.getPartUsages()) {
                Part part = state.findPart(usage.getPartId());
                part.decreaseStock(usage.getQuantity());
                changedParts.add(part);
            }
            order.markInventoryDeducted();
        }

        String today = LocalDate.now().toString();
        order.changeStatus(WorkOrderStatus.COMPLETED);
        order.setCompletedDate(today);
        Technician technician = order.getTechnician();
        technician.markAvailable();

        MaintenanceHistory history = new MaintenanceHistory(state.nextHistoryId(), today,
                order.getServiceCategory().isEmpty() ? "General" : order.getServiceCategory(),
                order.buildMaintenanceDetails());
        history.setEquipmentId(order.getEquipmentId());
        history.setWorkOrderId(order.getWorkOrderId());
        history.setTechnicianName(technician.getName());
        state.histories.add(history);
        technician.reviewHistory(history);
        Equipment equipment = state.findEquipment(order.getEquipmentId());
        if (equipment != null) {
            equipment.attachHistory(history);
            equipment.updateStatus("Operativo");
        }

        List<Alert> newAlerts = new ArrayList<>();
        for (Part part : changedParts) {
            if (part.needsRestock() && !hasPendingStockAlert(part)) {
                newAlerts.add(newAlert("Stock bajo de " + part.getName() + ": quedan " + part.getStockQuantity()
                        + " unidades (mínimo " + part.getMinimumStock() + ").",
                        part.getStockQuantity() == 0 ? "High" : "Medium", "Inventario"));
            }
        }
        return new CompletionResult(order, history, equipment, technician, changedParts, newAlerts);
    }

    public void cancelOrder(WorkOrder order) {
        requireModifiable(order);
        if (order.getTechnician() != null) {
            order.getTechnician().markAvailable();
        }
        order.changeStatus(WorkOrderStatus.CANCELLED);
        order.setCompletedDate(LocalDate.now().toString());
    }

    // ------------------------------------------------------------------ helpers

    private void requireModifiable(WorkOrder order) {
        if (order == null) {
            throw new IllegalArgumentException("Seleccione una orden de trabajo.");
        }
        if (!order.canBeModified()) {
            throw new IllegalStateException("La orden #" + order.getWorkOrderId() + " está "
                    + order.getStatusType().getLabel().toLowerCase() + " y ya no se puede modificar.");
        }
    }

    private MaintenanceService requireActiveService(int serviceId) {
        MaintenanceService service = MaintenancePriceCatalog.findById(serviceId);
        if (service == null) {
            throw new IllegalArgumentException("Seleccione un servicio del catálogo.");
        }
        if (!service.isActive()) {
            throw new IllegalArgumentException("El servicio " + service.getServiceName() + " está inactivo.");
        }
        return service;
    }

    private Technician requireAvailableTechnician(int technicianId) {
        Technician technician = state.findTechnician(technicianId);
        if (technician == null) {
            throw new IllegalArgumentException("El técnico seleccionado no existe.");
        }
        if (!technician.isAvailable()) {
            throw new IllegalArgumentException("El técnico " + technician.getName()
                    + " no está disponible: ya tiene una orden asignada.");
        }
        return technician;
    }

    private static String normalizePriority(String priority, String defaultPriority) {
        String value = priority == null || priority.isBlank() ? defaultPriority : priority;
        for (String option : PRIORITIES) {
            if (option.equalsIgnoreCase(value) || describePriority(option).equalsIgnoreCase(value)) {
                return option;
            }
        }
        return "Medium";
    }

    /** Spanish label of a priority code. */
    public static String describePriority(String priority) {
        if ("High".equalsIgnoreCase(priority)) {
            return "Alta";
        }
        if ("Low".equalsIgnoreCase(priority)) {
            return "Baja";
        }
        return "Media";
    }

    private boolean hasPendingStockAlert(Part part) {
        for (Alert alert : state.alerts) {
            if (alert.isPending() && "Inventario".equals(alert.getSource()) && alert.getMessage().contains(part.getName())) {
                return true;
            }
        }
        return false;
    }

    private Alert newAlert(String message, String severity, String source) {
        Alert alert = new Alert(state.nextAlertId(), message, severity, false);
        alert.setCreatedDate(LocalDate.now().toString());
        alert.setSource(source);
        state.alerts.add(alert);
        return alert;
    }

    /** Everything that changed when an order was completed, so the controller can save it. */
    public static final class CompletionResult {
        private final WorkOrder order;
        private final MaintenanceHistory history;
        private final Equipment equipment;
        private final Technician technician;
        private final List<Part> changedParts;
        private final List<Alert> newAlerts;

        CompletionResult(WorkOrder order, MaintenanceHistory history, Equipment equipment, Technician technician,
                List<Part> changedParts, List<Alert> newAlerts) {
            this.order = order;
            this.history = history;
            this.equipment = equipment;
            this.technician = technician;
            this.changedParts = changedParts;
            this.newAlerts = newAlerts;
        }

        public WorkOrder getOrder() {
            return order;
        }

        public MaintenanceHistory getHistory() {
            return history;
        }

        public Equipment getEquipment() {
            return equipment;
        }

        public Technician getTechnician() {
            return technician;
        }

        public List<Part> getChangedParts() {
            return changedParts;
        }

        public List<Alert> getNewAlerts() {
            return newAlerts;
        }
    }
}
