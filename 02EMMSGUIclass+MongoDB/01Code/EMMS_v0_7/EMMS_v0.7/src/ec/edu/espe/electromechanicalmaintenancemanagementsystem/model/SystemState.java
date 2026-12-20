package ec.edu.espe.electromechanicalmaintenancemanagementsystem.model;

import java.math.BigDecimal;
import java.util.ArrayList;

/** Every record of the session, loaded from MongoDB Atlas, with search helpers. */
public class SystemState {
    public ArrayList<Client> clients = new ArrayList<>();
    public ArrayList<Equipment> equipments = new ArrayList<>();
    public ArrayList<Technician> technicians = new ArrayList<>();
    public ArrayList<WorkOrder> orders = new ArrayList<>();
    public ArrayList<MaintenanceSchedule> schedules = new ArrayList<>();
    public ArrayList<MaintenanceHistory> histories = new ArrayList<>();
    public ArrayList<Part> parts = new ArrayList<>();
    public ArrayList<SafetyRegulation> regulations = new ArrayList<>();
    public ArrayList<Alert> alerts = new ArrayList<>();
    public ArrayList<Report> reports = new ArrayList<>();
    public ArrayList<QrCode> qrCodes = new ArrayList<>();
    public ArrayList<BillingDocument> billingDocuments = new ArrayList<>();
    /** VAT rate stored in the "settings" collection, or null when it was never configured. */
    private BigDecimal configuredVatRate;

    public BigDecimal getConfiguredVatRate() {
        return configuredVatRate;
    }

    public void setConfiguredVatRate(BigDecimal configuredVatRate) {
        this.configuredVatRate = configuredVatRate;
    }

    public Client findClient(int id) {
        return Identifiable.findById(clients, id).orElse(null);
    }

    public Equipment findEquipment(int id) {
        return Identifiable.findById(equipments, id).orElse(null);
    }

    public Technician findTechnician(int id) {
        return Identifiable.findById(technicians, id).orElse(null);
    }

    public WorkOrder findOrder(int id) {
        return Identifiable.findById(orders, id).orElse(null);
    }

    public int nextClientId() {
        return Identifiable.nextId(clients);
    }

    /** Also looks at the orders attached to each equipment, so an ID is never reused. */
    public int nextOrderId() {
        int next = Identifiable.nextId(orders);
        for (Equipment equipment : equipments) {
            next = Math.max(next, Identifiable.nextId(equipment.getWorkOrders()));
        }
        return next;
    }

    public int nextEquipmentId() {
        return Identifiable.nextId(equipments);
    }

    public int nextReportId() {
        return Identifiable.nextId(reports);
    }

    public int nextTechnicianId() {
        return Identifiable.nextId(technicians);
    }

    public int nextScheduleId() {
        return Identifiable.nextId(schedules);
    }

    public int nextPartId() {
        return Identifiable.nextId(parts);
    }

    public int nextRegulationId() {
        return Identifiable.nextId(regulations);
    }

    public int nextHistoryId() {
        return Identifiable.nextId(histories);
    }

    public java.util.List<WorkOrder> findOrdersByClient(int clientId) {
        java.util.List<WorkOrder> clientOrders = new ArrayList<>();
        for (WorkOrder order : orders) {
            if (order.belongsToClient(clientId)) clientOrders.add(order);
        }
        return clientOrders;
    }

    public java.util.List<WorkOrder> findPurchases() {
        java.util.List<WorkOrder> purchases = new ArrayList<>();
        for (WorkOrder order : orders) {
            if (order.isPurchase()) purchases.add(order);
        }
        return purchases;
    }

    public int countOpenOrders() {
        int open = 0;
        for (WorkOrder order : orders) {
            if (!order.isClosed()) open++;
        }
        return open;
    }

    public java.util.List<Technician> findAvailableTechnicians() {
        java.util.List<Technician> available = new ArrayList<>();
        for (Technician technician : technicians) {
            if (technician.isAvailable()) available.add(technician);
        }
        return available;
    }

    // ===================== Helpers for the desktop GUI =====================

    public Part findPart(int id) {
        return Identifiable.findById(parts, id).orElse(null);
    }

    public MaintenanceSchedule findSchedule(int id) {
        return Identifiable.findById(schedules, id).orElse(null);
    }

    public SafetyRegulation findRegulation(int id) {
        return Identifiable.findById(regulations, id).orElse(null);
    }

    public Alert findAlert(int id) {
        return Identifiable.findById(alerts, id).orElse(null);
    }

    public BillingDocument findBillingDocument(int id) {
        return Identifiable.findById(billingDocuments, id).orElse(null);
    }

    /** Client that owns the equipment, or null when the equipment has no owner. */
    public Client findOwnerOf(int equipmentId) {
        for (Client client : clients) {
            if (client.ownsEquipment(equipmentId)) {
                return client;
            }
        }
        return null;
    }

    /** Work order that contains the task, or null. */
    public WorkOrder findOrderOfTask(MaintenanceTask task) {
        for (WorkOrder order : orders) {
            for (MaintenanceTask candidate : order.getTasks()) {
                if (candidate == task) {
                    return order;
                }
            }
        }
        return null;
    }

    /** Task IDs are unique in the whole system (they are the _id in maintenance_tasks). */
    public int nextTaskId() {
        int next = 1;
        for (WorkOrder order : orders) {
            next = Math.max(next, Identifiable.nextId(order.getTasks()));
        }
        return next;
    }

    public int nextAlertId() {
        int next = Identifiable.nextId(alerts);
        for (WorkOrder order : orders) {
            next = Math.max(next, Identifiable.nextId(order.getAlerts()));
        }
        return next;
    }

    public int nextBillingDocumentId() {
        return Identifiable.nextId(billingDocuments);
    }

    public java.util.List<WorkOrder> findOrdersByEquipment(int equipmentId) {
        java.util.List<WorkOrder> result = new ArrayList<>();
        for (WorkOrder order : orders) {
            if (order.getEquipmentId() == equipmentId) {
                result.add(order);
            }
        }
        return result;
    }

    public java.util.List<WorkOrder> findOrdersByTechnician(int technicianId) {
        java.util.List<WorkOrder> result = new ArrayList<>();
        for (WorkOrder order : orders) {
            if (order.getTechnician() != null && order.getTechnician().getTechnicianId() == technicianId) {
                result.add(order);
            }
        }
        return result;
    }

    public int countOrdersWithStatus(WorkOrderStatus status) {
        int count = 0;
        for (WorkOrder order : orders) {
            if (order.getStatusType() == status) {
                count++;
            }
        }
        return count;
    }

    /** Parts used by any order that is still open (not completed and not cancelled). */
    public boolean isPartUsedByOpenOrders(int partId) {
        for (WorkOrder order : orders) {
            if (order.canBeModified() && order.quantityOfPart(partId) > 0) {
                return true;
            }
        }
        return false;
    }

    public boolean isPartReferenced(int partId) {
        for (WorkOrder order : orders) {
            if (order.quantityOfPart(partId) > 0) {
                return true;
            }
            for (MaintenanceTask task : order.getTasks()) {
                for (Part part : task.getParts()) {
                    if (part.getPartId() == partId) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    public java.util.List<BillingDocument> findDocumentsOfOrder(int workOrderId) {
        java.util.List<BillingDocument> result = new ArrayList<>();
        for (BillingDocument document : billingDocuments) {
            if (document.coversOrder(workOrderId)) {
                result.add(document);
            }
        }
        return result;
    }
}
