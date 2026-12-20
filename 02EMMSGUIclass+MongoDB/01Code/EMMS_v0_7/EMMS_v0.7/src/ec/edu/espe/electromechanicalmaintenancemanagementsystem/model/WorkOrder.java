package ec.edu.espe.electromechanicalmaintenancemanagementsystem.model;

import java.util.ArrayList;
import java.util.List;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.utils.MoneyUtils;

/** POLYMORPHISM: implements Priceable; its price comes from the selected catalogue service. */
public class WorkOrder implements Identifiable, Priceable, Searchable, java.io.Serializable {
    public static final String STATUS_CLOSED = "Closed";

    private int workOrderId;
    private String description;
    private String priority;
    private String status;
    private String creationDate;
    private double price;
    private int clientId;
    private int equipmentId;
    private int serviceId;
    private String serviceName = "";

    private Technician technician;
    private List<MaintenanceTask> tasks = new ArrayList<>();
    private List<Alert> alerts = new ArrayList<>();
    private List<Report> reports = new ArrayList<>();
    // Costing data of the business process (stored with the order to keep historical prices).
    private final List<PartUsage> partUsages = new ArrayList<>();
    private java.math.BigDecimal additionalLabor = java.math.BigDecimal.ZERO.setScale(2);
    private java.math.BigDecimal discount = java.math.BigDecimal.ZERO.setScale(2);
    private java.math.BigDecimal taxRate = java.math.BigDecimal.ZERO.setScale(2);
    private boolean inventoryDeducted;
    private String completedDate = "";
    private String voucherNumber = "";
    private String invoiceNumber = "";
    private transient CostSummary costSummary;

    public WorkOrder(int workOrderId, String description, String priority, String status, String creationDate) {
        this.workOrderId = workOrderId;
        this.description = description;
        this.priority = priority;
        this.status = status;
        this.creationDate = creationDate;
    }

    @Override
    public int getId() {
        return workOrderId;
    }

    public int getWorkOrderId() {
        return workOrderId;
    }
    public void setWorkOrderId(int workOrderId) {
        this.workOrderId = workOrderId;
    }

    public String getDescription() {
        return description;
    }
    public void setDescription(String description) {
        this.description = description;
    }

    public String getPriority() {
        return priority;
    }
    public void setPriority(String priority) {
        this.priority = priority;
    }

    public String getStatus() {
        return status;
    }
    public void setStatus(String status) {
        this.status = status;
    }

    public String getCreationDate() {
        return creationDate;
    }
    public void setCreationDate(String creationDate) {
        this.creationDate = creationDate;
    }

    public double getPrice() {
        return price;
    }

    public void setPrice(double price) {
        if (price < 0 || !Double.isFinite(price)) {
            throw new IllegalArgumentException("El precio debe ser un valor finito no negativo.");
        }
        this.price = price;
    }

    public int getClientId() {
        return clientId;
    }

    public void setClientId(int clientId) {
        this.clientId = clientId;
    }

    public int getEquipmentId() {
        return equipmentId;
    }

    public void setEquipmentId(int equipmentId) {
        this.equipmentId = equipmentId;
    }

    public int getServiceId() {
        return serviceId;
    }

    public void setServiceId(int serviceId) {
        this.serviceId = serviceId;
    }

    public String getServiceName() {
        return serviceName;
    }

    public void setServiceName(String serviceName) {
        this.serviceName = serviceName == null ? "" : serviceName;
    }

    /** Catalogue service of this order (resolved polymorphically), or null for legacy orders. */
    public MaintenanceService findService() {
        return serviceId > 0 ? MaintenancePriceCatalog.findById(serviceId) : null;
    }

    /** Category of the selected service (Preventive, Corrective, Diagnostic, Emergency) or "" if none. */
    public String getServiceCategory() {
        MaintenanceService service = findService();
        return service == null ? "" : service.getCategory();
    }

    /** Applies a catalogue service to this order: ID, name and exact price. */
    public void applyService(MaintenanceService service) {
        if (service == null) {
            throw new IllegalArgumentException("El servicio es obligatorio.");
        }
        this.serviceId = service.getServiceId();
        this.serviceName = service.getServiceName();
        this.price = service.calculatePrice().doubleValue();
    }

    @Override
    public java.math.BigDecimal calculatePrice() {
        return java.math.BigDecimal.valueOf(price).setScale(2, java.math.RoundingMode.HALF_UP);
    }

    public Technician getTechnician() {
        return technician;
    }

    public List<MaintenanceTask> getTasks() {
        return new ArrayList<>(tasks);
    }

    public List<Alert> getAlerts() {
        return new ArrayList<>(alerts);
    }

    public List<Report> getReports() {
        return new ArrayList<>(reports);
    }

    public void assignTechnician(Technician technician) {
        this.technician = technician;
    }

    public void addTask(MaintenanceTask task) {
        if (task != null && !tasks.contains(task)) tasks.add(task);
    }

    public void addAlert(Alert alert) {
        if (alert != null && !alerts.contains(alert)) alerts.add(alert);
    }

    public void addReport(Report report) {
        if (report != null && !reports.contains(report)) reports.add(report);
    }

    public MaintenanceTask createTask() {
        MaintenanceTask task = new MaintenanceTask(tasks.size() + 1, "Inspección general", "Preventivo", 1.0f, false);
        tasks.add(task);
        return task;
    }

    public Alert createAlert() {
        Alert alert = new Alert(alerts.size() + 1, "Inspección requerida", "Medium", false);
        alerts.add(alert);
        return alert;
    }

    public Report createReport() {
        Report report = new Report(reports.size() + 1, "Work order", java.time.LocalDate.now().toString(), description + " - " + status);
        reports.add(report);
        return report;
    }

    public MaintenanceTask findTask(int taskId) {
        for (MaintenanceTask task : tasks) {
            if (task.getTaskId() == taskId) return task;
        }
        return null;
    }

    /** Equipment ID written in the description as "Equipment ID: n", or -1 when absent. */
    public int extractEquipmentId() {
        if (equipmentId > 0) {
            return equipmentId;
        }
        java.util.regex.Matcher matcher = java.util.regex.Pattern.compile("(?:ID del equipo|Equipment ID): (\\d+)").matcher(description);
        return matcher.find() ? Integer.parseInt(matcher.group(1)) : -1;
    }

    /** Description plus every task and part used, for the maintenance history entry. */
    public String buildMaintenanceDetails() {
        StringBuilder details = new StringBuilder(description);
        for (MaintenanceTask task : tasks) {
            details.append(" | Tarea: ").append(task.getTaskDescription());
            for (Part part : task.getParts()) {
                details.append(" | Repuesto: ").append(part.getName()).append(" x ").append(part.getStockQuantity());
            }
        }
        return details.toString();
    }

    public void closeOrder() {
        for (MaintenanceTask task : tasks) {
            if (!task.getIsCompleted()) return;
        }
        status = STATUS_CLOSED;
        if (technician != null) technician.setAvailabilityStatus(true);
    }

    /** Matches by ID, description, selected service or status. */
    @Override
    public boolean matchesSearchTerm(String term) {
        String normalizedTerm = term.toLowerCase(java.util.Locale.ROOT);
        return String.valueOf(workOrderId).equals(normalizedTerm)
                || Searchable.containsIgnoreCase(description, normalizedTerm)
                || Searchable.containsIgnoreCase(serviceName, normalizedTerm)
                || Searchable.containsIgnoreCase(status, normalizedTerm);
    }

    /** Closed = finished: legacy "Closed", "Completed" or "Cancelled". */
    public boolean isClosed() {
        return STATUS_CLOSED.equalsIgnoreCase(status) || WorkOrderStatus.fromValue(status).isFinished();
    }

    public boolean hasTechnician() {
        return technician != null;
    }

    public boolean hasHighPriority() {
        return "High".equalsIgnoreCase(priority);
    }

    /** A purchase is a work order that was requested by a registered client. */
    public boolean isPurchase() {
        return clientId > 0;
    }

    public boolean belongsToClient(int candidateClientId) {
        return isPurchase() && clientId == candidateClientId;
    }

    public int countTasks() {
        return tasks.size();
    }

    public int countCompletedTasks() {
        int completed = 0;
        for (MaintenanceTask task : tasks) {
            if (task.getIsCompleted()) completed++;
        }
        return completed;
    }

    public double calculateCompletionPercentage() {
        if (tasks.isEmpty()) return 0.0;
        return 100.0 * countCompletedTasks() / tasks.size();
    }

    public float calculateEstimatedDuration() {
        float total = 0f;
        for (MaintenanceTask task : tasks) {
            total += task.getEstimatedDuration();
        }
        return total;
    }

    public java.math.BigDecimal calculatePartsCost() {
        java.math.BigDecimal total = java.math.BigDecimal.ZERO;
        for (MaintenanceTask task : tasks) {
            total = total.add(task.calculatePartsCost());
        }
        return total.setScale(2, java.math.RoundingMode.HALF_UP);
    }

    public java.math.BigDecimal calculateTotalCost() {
        return calculatePrice().add(calculatePartsCost());
    }

    // ===================== Business process (GUI) =====================

    public WorkOrderStatus getStatusType() {
        return WorkOrderStatus.fromValue(status);
    }

    public void changeStatus(WorkOrderStatus newStatus) {
        this.status = newStatus.getCode();
    }

    /** Pending or In Progress: the order can still be modified. */
    public boolean canBeModified() {
        return !getStatusType().isFinished();
    }

    public List<PartUsage> getPartUsages() {
        return new ArrayList<>(partUsages);
    }

    /** Adds a part line; the same part twice increases the quantity of the existing line. */
    public void addPartUsage(PartUsage usage) {
        for (PartUsage existing : partUsages) {
            if (existing.getPartId() == usage.getPartId()) {
                existing.addQuantity(usage.getQuantity());
                return;
            }
        }
        partUsages.add(usage);
    }

    public boolean removePartUsage(int partId) {
        return partUsages.removeIf(usage -> usage.getPartId() == partId);
    }

    /** Units of the given part already requested by this order. */
    public int quantityOfPart(int partId) {
        int total = 0;
        for (PartUsage usage : partUsages) {
            if (usage.getPartId() == partId) {
                total += usage.getQuantity();
            }
        }
        return total;
    }

    public java.math.BigDecimal getAdditionalLabor() {
        return additionalLabor;
    }

    public java.math.BigDecimal getDiscount() {
        return discount;
    }

    /** Tax rate in percent (for example 15.00). */
    public java.math.BigDecimal getTaxRate() {
        return taxRate;
    }

    /**
     * Stores the adjustable amounts (rounded to 2 decimals). The rules that decide whether they
     * are valid (discount not greater than the subtotal, rate 0-100 %) are checked before by
     * controller.BillingCalculator.
     */
    public void updateAdjustments(java.math.BigDecimal additionalLabor, java.math.BigDecimal discount,
            java.math.BigDecimal taxRate) {
        this.additionalLabor = MoneyUtils.round(additionalLabor);
        this.discount = MoneyUtils.round(discount);
        this.taxRate = MoneyUtils.round(taxRate);
    }

    /** Stores the breakdown calculated by controller.BillingCalculator. */
    public void applyCostSummary(CostSummary summary) {
        this.costSummary = summary;
    }

    /**
     * Price breakdown calculated by the controller (service + labor + parts - discount + VAT).
     * Throws IllegalStateException if the controller has not calculated it yet.
     */
    public CostSummary getCostSummary() {
        if (costSummary == null) {
            throw new IllegalStateException("Los totales de la orden #" + getWorkOrderId()
                    + " todavía no fueron calculados por BillingCalculator.");
        }
        return costSummary;
    }

    public boolean hasCostSummary() {
        return costSummary != null;
    }

    /** Amount charged to the client for this order (0 when it was cancelled). */
    public java.math.BigDecimal calculateBillableTotal() {
        if (getStatusType() == WorkOrderStatus.CANCELLED) {
            return MoneyUtils.ZERO;
        }
        return getCostSummary().getTotal();
    }

    public boolean isInventoryDeducted() {
        return inventoryDeducted;
    }

    public void markInventoryDeducted() {
        this.inventoryDeducted = true;
    }

    public String getCompletedDate() {
        return completedDate;
    }

    public void setCompletedDate(String completedDate) {
        this.completedDate = completedDate == null ? "" : completedDate;
    }

    public String getVoucherNumber() {
        return voucherNumber;
    }

    public void setVoucherNumber(String voucherNumber) {
        this.voucherNumber = voucherNumber == null ? "" : voucherNumber;
    }

    public boolean hasVoucher() {
        return !voucherNumber.isEmpty();
    }

    /** Number of the invoice (FAC-000001) that already includes this order, or "". */
    public String getInvoiceNumber() {
        return invoiceNumber;
    }

    public void setInvoiceNumber(String invoiceNumber) {
        this.invoiceNumber = invoiceNumber == null ? "" : invoiceNumber;
    }

    /** True when the order was already included in an invoice. */
    public boolean isInvoiced() {
        return !invoiceNumber.isEmpty();
    }

    /** An order is charged only once: with an academic voucher or with an invoice. */
    public boolean isCharged() {
        return hasVoucher() || isInvoiced();
    }

    /** Restores the stored costing data when the order is loaded from the database. */
    public void restoreCosting(List<PartUsage> usages, java.math.BigDecimal additionalLabor,
            java.math.BigDecimal discount, java.math.BigDecimal taxRate, boolean inventoryDeducted) {
        partUsages.clear();
        partUsages.addAll(usages);
        this.additionalLabor = MoneyUtils.round(additionalLabor);
        this.discount = MoneyUtils.round(discount);
        this.taxRate = MoneyUtils.round(taxRate);
        this.inventoryDeducted = inventoryDeducted;
    }

    /** True when every mandatory task is completed (an order without tasks has nothing pending). */
    public boolean allMandatoryTasksCompleted() {
        for (MaintenanceTask task : tasks) {
            if (task.isMandatory() && !task.getIsCompleted()) {
                return false;
            }
        }
        return true;
    }

    public boolean removeTask(int taskId) {
        return tasks.removeIf(task -> task.getTaskId() == taskId);
    }

    @Override
    public String toString() {
        return "OrdenDeTrabajo{" + "idOrden=" + workOrderId + ", " + "descripción=" + description + ", " + "prioridad=" + priority + ", " + "estado=" + status + ", " + "fechaCreación=" + creationDate + ", " + "precio=" + price + "}";
    }
}
