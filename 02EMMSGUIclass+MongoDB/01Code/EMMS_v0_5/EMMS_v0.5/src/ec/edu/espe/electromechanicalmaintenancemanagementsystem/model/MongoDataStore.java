package ec.edu.espe.electromechanicalmaintenancemanagementsystem.model;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.bson.Document;

/**
 * PERSISTENCE: MongoDB Atlas implementation of PersistenceStore (database maintenance_db).
 * load() reads every collection and rebuilds the relations (stored as IDs);
 * the save/delete methods write ONE document each, so existing data is never overwritten in bulk.
 * Document format = the one already used in the mongodb/*.json import files.
 */
public class MongoDataStore implements PersistenceStore {
    public static final String CLIENTS = "clients";
    public static final String EQUIPMENTS = "equipments";
    public static final String TECHNICIANS = "technicians";
    public static final String WORK_ORDERS = "work_orders";
    public static final String TASKS = "maintenance_tasks";
    public static final String SCHEDULES = "maintenance_schedules";
    public static final String HISTORY = "maintenance_history";
    public static final String PARTS = "parts";
    public static final String SERVICE_CATALOG = "service_catalog";
    public static final String REGULATIONS = "safety_regulations";
    public static final String ALERTS = "alerts";
    public static final String REPORTS = "reports";
    public static final String QR_CODES = "qr_codes";
    public static final String BILLING = "billing_documents";
    /** Configuration of the system. Document _id = 1: {vatRate: Decimal128("15.00")}. */
    public static final String SETTINGS = "settings";
    public static final int BILLING_SETTINGS_ID = 1;
    public static final String[] ALL_COLLECTIONS = {CLIENTS, EQUIPMENTS, TECHNICIANS, WORK_ORDERS, TASKS,
        SCHEDULES, HISTORY, PARTS, SERVICE_CATALOG, REGULATIONS, ALERTS, REPORTS, QR_CODES, BILLING,
        SETTINGS, UserStore.USERS_COLLECTION};

    private final Map<String, MongoRepository> repositories = new HashMap<>();

    private MongoRepository repo(String collection) {
        return repositories.computeIfAbsent(collection, MongoRepository::new);
    }

    /** Number of documents of each collection (used by the connection status screen). */
    public Map<String, Long> countDocuments() {
        Map<String, Long> counts = new LinkedHashMap<>();
        for (String collection : ALL_COLLECTIONS) {
            counts.put(collection, repo(collection).count());
        }
        return counts;
    }

    // ============================== LOAD ==============================

    @Override
    public SystemState load() {
        SystemState state = new SystemState();
        loadCatalog();
        state.setConfiguredVatRate(loadConfiguredVatRate());

        Map<Integer, QrCode> qrCodes = new HashMap<>();
        for (Document d : repo(QR_CODES).findAll()) {
            QrCode qr = new QrCode(id(d, "qrId"), MongoValues.string(d, "codeData"), MongoValues.string(d, "generateUrl"));
            state.qrCodes.add(qr);
            qrCodes.put(qr.getQrId(), qr);
        }

        Map<Integer, MaintenanceHistory> histories = new HashMap<>();
        for (Document d : repo(HISTORY).findAll()) {
            MaintenanceHistory history = new MaintenanceHistory(id(d, "historyId"), MongoValues.date(d, "maintenanceDate"),
                    MongoValues.string(d, "maintenanceType"), MongoValues.string(d, "description"));
            history.setEquipmentId(MongoValues.integer(d, "equipmentId", 0));
            history.setWorkOrderId(MongoValues.integer(d, "workOrderId", 0));
            history.setTechnicianName(MongoValues.string(d, "technicianName"));
            state.histories.add(history);
            histories.put(history.getHistoryId(), history);
        }

        Map<Integer, Part> parts = new HashMap<>();
        for (Document d : repo(PARTS).findAll()) {
            Part part = new Part(id(d, "partId"), MongoValues.string(d, "name"), MongoValues.integer(d, "stockQuantity", 0),
                    MongoValues.decimal(d, "unitCost").floatValue(), MongoValues.string(d, "supplier"));
            part.setMinimumStock(MongoValues.integer(d, "minimumStock", Part.DEFAULT_MINIMUM_STOCK));
            state.parts.add(part);
            parts.put(part.getPartId(), part);
        }

        Map<Integer, SafetyRegulation> regulations = new HashMap<>();
        for (Document d : repo(REGULATIONS).findAll()) {
            SafetyRegulation regulation = new SafetyRegulation(id(d, "regulationId"), MongoValues.string(d, "title"),
                    MongoValues.string(d, "description"), MongoValues.string(d, "riskLevel"));
            state.regulations.add(regulation);
            regulations.put(regulation.getRegulationId(), regulation);
        }

        Map<Integer, Technician> technicians = new HashMap<>();
        for (Document d : repo(TECHNICIANS).findAll()) {
            Technician technician = new Technician(id(d, "technicianId"), MongoValues.string(d, "name"),
                    MongoValues.string(d, "expertise"), MongoValues.bool(d, "availabilityStatus", true));
            for (Integer historyId : MongoValues.integerList(d, "reviewedHistoryIds")) {
                technician.reviewHistory(histories.get(historyId));
            }
            state.technicians.add(technician);
            technicians.put(technician.getTechnicianId(), technician);
        }

        Map<Integer, WorkOrder> orders = new HashMap<>();
        for (Document d : repo(WORK_ORDERS).findAll()) {
            WorkOrder order = new WorkOrder(id(d, "workOrderId"), MongoValues.string(d, "description"),
                    MongoValues.string(d, "priority"), MongoValues.string(d, "status"), MongoValues.date(d, "creationDate"));
            order.setPrice(MongoValues.decimal(d, "price").doubleValue());
            order.setClientId(MongoValues.integer(d, "clientId", 0));
            order.setEquipmentId(MongoValues.integer(d, "equipmentId", 0));
            order.setServiceId(MongoValues.integer(d, "serviceId", 0));
            order.setServiceName(MongoValues.string(d, "serviceName"));
            order.setCompletedDate(MongoValues.date(d, "completedDate"));
            order.setVoucherNumber(MongoValues.string(d, "voucherNumber"));
            order.setInvoiceNumber(MongoValues.string(d, "invoiceNumber"));
            List<PartUsage> usages = new ArrayList<>();
            for (Map<String, Object> line : MongoValues.documentList(d, "partsUsed")) {
                usages.add(new PartUsage(MongoValues.integer(line, "partId", 0), MongoValues.string(line, "partName"),
                        Math.max(1, MongoValues.integer(line, "quantity", 1)), MongoValues.decimal(line, "unitPrice")));
            }
            order.restoreCosting(usages, MongoValues.decimal(d, "additionalLabor"), MongoValues.decimal(d, "discount"),
                    MongoValues.decimal(d, "taxRate"), MongoValues.bool(d, "inventoryDeducted", false));
            Technician technician = technicians.get(MongoValues.optionalInteger(d, "technicianId"));
            if (technician != null) {
                order.assignTechnician(technician);
            }
            state.orders.add(order);
            orders.put(order.getWorkOrderId(), order);
        }

        for (Document d : repo(TASKS).findAll()) {
            MaintenanceTask task = new MaintenanceTask(id(d, "taskId"), MongoValues.string(d, "taskDescription"),
                    MongoValues.string(d, "taskType"), MongoValues.decimal(d, "estimatedDuration").floatValue(),
                    MongoValues.bool(d, "isCompleted", false));
            task.setMandatory(MongoValues.bool(d, "mandatory", true));
            task.setCompletedDate(MongoValues.date(d, "completedDate"));
            for (Integer partId : MongoValues.integerList(d, "partIds")) {
                task.recordPart(parts.get(partId));
            }
            for (Integer regulationId : MongoValues.integerList(d, "regulationIds")) {
                task.verifySafety(regulations.get(regulationId));
            }
            WorkOrder order = orders.get(MongoValues.optionalInteger(d, "workOrderId"));
            if (order != null) {
                order.addTask(task);
            }
        }

        for (Document d : repo(ALERTS).findAll()) {
            Alert alert = new Alert(id(d, "alertId"), MongoValues.string(d, "message"),
                    MongoValues.string(d, "severity"), MongoValues.bool(d, "isResolved", false));
            alert.setCreatedDate(MongoValues.date(d, "createdDate"));
            alert.setSource(MongoValues.string(d, "source"));
            alert.setResolvedBy(MongoValues.string(d, "resolvedBy"));
            state.alerts.add(alert);
            WorkOrder order = orders.get(MongoValues.optionalInteger(d, "workOrderId"));
            if (order != null) {
                order.addAlert(alert);
                if (alert.getSource().isEmpty()) {
                    alert.setSource("Orden #" + order.getWorkOrderId());
                }
            }
        }

        for (Document d : repo(REPORTS).findAll()) {
            Report report = new Report(id(d, "reportId"), MongoValues.string(d, "reportType"),
                    MongoValues.date(d, "generatedDate"), MongoValues.string(d, "dataContent"));
            state.reports.add(report);
            WorkOrder order = orders.get(MongoValues.optionalInteger(d, "workOrderId"));
            if (order != null) {
                order.addReport(report);
            }
        }

        Map<Integer, MaintenanceSchedule> schedules = new HashMap<>();
        for (Document d : repo(SCHEDULES).findAll()) {
            MaintenanceSchedule schedule = new MaintenanceSchedule(id(d, "scheduleId"), MongoValues.string(d, "frequency"),
                    MongoValues.date(d, "scheduleDate"), MongoValues.bool(d, "isPreventive", true));
            for (Integer orderId : MongoValues.integerList(d, "workOrderIds")) {
                schedule.addWorkOrder(orders.get(orderId));
            }
            state.schedules.add(schedule);
            schedules.put(schedule.getScheduleId(), schedule);
        }

        Map<Integer, Equipment> equipments = new HashMap<>();
        for (Document d : repo(EQUIPMENTS).findAll()) {
            Equipment equipment = new Equipment(id(d, "equipmentId"), MongoValues.string(d, "name"),
                    MongoValues.string(d, "serialNumber"), MongoValues.string(d, "location"), MongoValues.string(d, "status"));
            equipment.attachQrCode(qrCodes.get(MongoValues.optionalInteger(d, "qrId")));
            for (Integer historyId : MongoValues.integerList(d, "historyIds")) {
                equipment.attachHistory(histories.get(historyId));
            }
            for (Integer scheduleId : MongoValues.integerList(d, "scheduleIds")) {
                equipment.assignSchedule(schedules.get(scheduleId));
            }
            for (Integer orderId : MongoValues.integerList(d, "workOrderIds")) {
                equipment.attachWorkOrder(orders.get(orderId));
            }
            state.equipments.add(equipment);
            equipments.put(equipment.getEquipmentId(), equipment);
        }
        for (WorkOrder order : state.orders) {
            Equipment equipment = equipments.get(order.getEquipmentId());
            if (equipment != null) {
                equipment.attachWorkOrder(order);
            }
        }

        for (Document d : repo(CLIENTS).findAll()) {
            Client client = new Client(id(d, "clientId"), MongoValues.string(d, "name"),
                    MongoValues.string(d, "contactInfo"), MongoValues.string(d, "address"));
            client.setIdentification(MongoValues.string(d, "identification"));
            client.setEmail(MongoValues.string(d, "email"));
            for (Integer equipmentId : MongoValues.integerList(d, "equipmentIds")) {
                Equipment equipment = equipments.get(equipmentId);
                if (equipment != null) {
                    client.addEquipment(equipment);
                }
            }
            state.clients.add(client);
        }

        for (Document d : repo(BILLING).findAll()) {
            state.billingDocuments.add(toBillingDocument(d));
        }
        markInvoicedOrders(state);
        return state;
    }

    /** Reads the catalogue from MongoDB; the first time it stores the 14 standard services. */
    private void loadCatalog() {
        List<MaintenanceService> services = new ArrayList<>();
        for (Document d : repo(SERVICE_CATALOG).findAll()) {
            String type = MongoValues.string(d, "_class");
            if (type.isEmpty()) {
                type = MongoValues.string(d, "category");
            }
            MaintenanceService service = MaintenanceService.create(type, id(d, "serviceId"),
                    MongoValues.string(d, "serviceName"), MongoValues.decimal(d, "priceUSD"));
            service.setActive(MongoValues.bool(d, "active", true));
            services.add(service);
        }
        if (services.isEmpty()) {
            for (MaintenanceService service : MaintenancePriceCatalog.createDefaultServices()) {
                saveService(service);
                services.add(service);
            }
        }
        MaintenancePriceCatalog.replaceServices(services);
    }

    /** Upserts every record of the state, one document at a time. It never deletes documents. */
    @Override
    public void save(SystemState state) {
        for (Client client : state.clients) {
            saveClient(client);
        }
        for (Equipment equipment : state.equipments) {
            saveEquipment(equipment);
        }
        for (Technician technician : state.technicians) {
            saveTechnician(technician);
        }
        for (Part part : state.parts) {
            savePart(part);
        }
        for (WorkOrder order : state.orders) {
            saveWorkOrderWithChildren(order);
        }
        for (MaintenanceSchedule schedule : state.schedules) {
            saveSchedule(schedule, 0);
        }
        for (MaintenanceHistory history : state.histories) {
            saveHistory(history);
        }
        for (SafetyRegulation regulation : state.regulations) {
            saveRegulation(regulation);
        }
        for (Alert alert : state.alerts) {
            saveAlert(alert, 0);
        }
        for (BillingDocument document : state.billingDocuments) {
            saveBillingDocument(document);
        }
    }

    // ============================== WRITE ==============================

    public void saveClient(Client client) {
        List<Integer> equipmentIds = new ArrayList<>();
        for (Equipment equipment : client.getEquipmentList()) {
            equipmentIds.add(equipment.getEquipmentId());
        }
        repo(CLIENTS).save(client.getClientId(), new Document("_class", "Client")
                .append("parentClass", "Person")
                .append("clientId", client.getClientId())
                .append("role", client.getRole())
                .append("name", client.getName())
                .append("contactInfo", client.getContactInfo())
                .append("address", client.getAddress())
                .append("identification", client.getIdentification().isEmpty() ? null : client.getIdentification())
                .append("email", client.getEmail().isEmpty() ? null : client.getEmail())
                .append("equipmentIds", equipmentIds));
    }

    public void deleteClient(int clientId) {
        repo(CLIENTS).delete(clientId);
    }

    public void saveEquipment(Equipment equipment) {
        List<Integer> historyIds = new ArrayList<>();
        for (MaintenanceHistory history : equipment.getMaintenanceHistories()) {
            historyIds.add(history.getHistoryId());
        }
        List<Integer> scheduleIds = new ArrayList<>();
        for (MaintenanceSchedule schedule : equipment.getMaintenanceSchedules()) {
            scheduleIds.add(schedule.getScheduleId());
        }
        List<Integer> orderIds = new ArrayList<>();
        for (WorkOrder order : equipment.getWorkOrders()) {
            orderIds.add(order.getWorkOrderId());
        }
        repo(EQUIPMENTS).save(equipment.getEquipmentId(), new Document("equipmentId", equipment.getEquipmentId())
                .append("name", equipment.getName())
                .append("serialNumber", equipment.getSerialNumber())
                .append("location", equipment.getLocation())
                .append("status", equipment.getStatus())
                .append("qrId", equipment.getQrCode() == null ? null : equipment.getQrCode().getQrId())
                .append("historyIds", historyIds)
                .append("scheduleIds", scheduleIds)
                .append("workOrderIds", orderIds));
    }

    public void deleteEquipment(int equipmentId) {
        repo(EQUIPMENTS).delete(equipmentId);
    }

    public void saveQrCode(QrCode qrCode) {
        repo(QR_CODES).save(qrCode.getQrId(), new Document("qrId", qrCode.getQrId())
                .append("codeData", qrCode.getCodeData())
                .append("generateUrl", qrCode.getGenerateUrl()));
    }

    public void saveTechnician(Technician technician) {
        List<Integer> historyIds = new ArrayList<>();
        for (MaintenanceHistory history : technician.getReviewedHistories()) {
            historyIds.add(history.getHistoryId());
        }
        repo(TECHNICIANS).save(technician.getTechnicianId(), new Document("_class", "Technician")
                .append("parentClass", "Person")
                .append("technicianId", technician.getTechnicianId())
                .append("role", technician.getRole())
                .append("name", technician.getName())
                .append("expertise", technician.getExpertise())
                .append("availabilityStatus", technician.isAvailable())
                .append("reviewedHistoryIds", historyIds));
    }

    public void deleteTechnician(int technicianId) {
        repo(TECHNICIANS).delete(technicianId);
    }

    public void savePart(Part part) {
        repo(PARTS).save(part.getPartId(), new Document("partId", part.getPartId())
                .append("name", part.getName())
                .append("stockQuantity", part.getStockQuantity())
                .append("unitCost", MongoValues.money(part.getUnitPrice()))
                .append("supplier", part.getSupplier())
                .append("minimumStock", part.getMinimumStock()));
    }

    public void deletePart(int partId) {
        repo(PARTS).delete(partId);
    }

    /** Saves the order and the tasks and alerts that belong to it. */
    public void saveWorkOrderWithChildren(WorkOrder order) {
        saveWorkOrder(order);
        for (MaintenanceTask task : order.getTasks()) {
            saveTask(task, order.getWorkOrderId());
        }
        for (Alert alert : order.getAlerts()) {
            saveAlert(alert, order.getWorkOrderId());
        }
    }

    public void saveWorkOrder(WorkOrder order) {
        List<Document> partsUsed = new ArrayList<>();
        for (PartUsage usage : order.getPartUsages()) {
            partsUsed.add(new Document("partId", usage.getPartId())
                    .append("partName", usage.getPartName())
                    .append("quantity", usage.getQuantity())
                    .append("unitPrice", MongoValues.money(usage.getUnitPrice()))
                    .append("lineTotal", MongoValues.money(usage.calculatePrice())));
        }
        Document document = new Document("workOrderId", order.getWorkOrderId())
                .append("description", order.getDescription())
                .append("priority", order.getPriority())
                .append("status", order.getStatus())
                .append("creationDate", MongoValues.toDate(order.getCreationDate()))
                .append("price", MongoValues.money(order.calculatePrice()))
                .append("clientId", order.getClientId() > 0 ? order.getClientId() : null)
                .append("equipmentId", order.getEquipmentId() > 0 ? order.getEquipmentId() : null)
                .append("serviceId", order.getServiceId() > 0 ? order.getServiceId() : null)
                .append("serviceName", order.getServiceName().isEmpty() ? null : order.getServiceName())
                .append("serviceCategory", order.getServiceCategory().isEmpty() ? null : order.getServiceCategory())
                .append("technicianId", order.getTechnician() == null ? null : order.getTechnician().getTechnicianId())
                .append("additionalLabor", MongoValues.money(order.getAdditionalLabor()))
                .append("discount", MongoValues.money(order.getDiscount()))
                .append("taxRate", MongoValues.money(order.getTaxRate()))
                .append("partsUsed", partsUsed);
        if (order.hasCostSummary()) {
            // Totals calculated by controller.BillingCalculator, stored to make Atlas queries easy.
            CostSummary summary = order.getCostSummary();
            document.append("subtotal", MongoValues.money(summary.getSubtotal()))
                    .append("taxAmount", MongoValues.money(summary.getTax()))
                    .append("total", MongoValues.money(summary.getTotal()));
        }
        document.append("inventoryDeducted", order.isInventoryDeducted())
                .append("completedDate", order.getCompletedDate().isEmpty() ? null : order.getCompletedDate())
                .append("voucherNumber", order.getVoucherNumber().isEmpty() ? null : order.getVoucherNumber())
                .append("invoiceNumber", order.getInvoiceNumber().isEmpty() ? null : order.getInvoiceNumber());
        repo(WORK_ORDERS).save(order.getWorkOrderId(), document);
    }

    public void saveTask(MaintenanceTask task, int workOrderId) {
        List<Integer> partIds = new ArrayList<>();
        for (Part part : task.getParts()) {
            partIds.add(part.getPartId());
        }
        List<Integer> regulationIds = new ArrayList<>();
        for (SafetyRegulation regulation : task.getRegulations()) {
            regulationIds.add(regulation.getRegulationId());
        }
        repo(TASKS).save(task.getTaskId(), new Document("workOrderId", workOrderId)
                .append("taskId", task.getTaskId())
                .append("taskDescription", task.getTaskDescription())
                .append("taskType", task.getTaskType())
                .append("estimatedDuration", (double) task.getEstimatedDuration())
                .append("isCompleted", task.getIsCompleted())
                .append("mandatory", task.isMandatory())
                .append("completedDate", task.getCompletedDate().isEmpty() ? null : task.getCompletedDate())
                .append("partIds", partIds)
                .append("regulationIds", regulationIds));
    }

    public void deleteTask(int taskId) {
        repo(TASKS).delete(taskId);
    }

    /** equipmentId > 0 also records the relation on the equipment document. */
    public void saveSchedule(MaintenanceSchedule schedule, int equipmentId) {
        List<Integer> orderIds = new ArrayList<>();
        for (WorkOrder order : schedule.getWorkOrders()) {
            orderIds.add(order.getWorkOrderId());
        }
        Document document = new Document("scheduleId", schedule.getScheduleId())
                .append("frequency", schedule.getFrequency())
                .append("scheduleDate", schedule.getScheduleDate())
                .append("isPreventive", schedule.getIsPreventive())
                .append("workOrderIds", orderIds);
        if (equipmentId > 0) {
            document.append("equipmentId", equipmentId);
        }
        repo(SCHEDULES).save(schedule.getScheduleId(), document);
    }

    public void deleteSchedule(int scheduleId) {
        repo(SCHEDULES).delete(scheduleId);
    }

    public void saveHistory(MaintenanceHistory history) {
        repo(HISTORY).save(history.getHistoryId(), new Document("historyId", history.getHistoryId())
                .append("maintenanceDate", history.getMaintenanceDate())
                .append("maintenanceType", history.getMaintenanceType())
                .append("description", history.getDescription())
                .append("equipmentId", history.getEquipmentId() > 0 ? history.getEquipmentId() : null)
                .append("workOrderId", history.getWorkOrderId() > 0 ? history.getWorkOrderId() : null)
                .append("technicianName", history.getTechnicianName()));
    }

    public void saveRegulation(SafetyRegulation regulation) {
        repo(REGULATIONS).save(regulation.getRegulationId(), new Document("regulationId", regulation.getRegulationId())
                .append("title", regulation.getTitle())
                .append("description", regulation.getDescription())
                .append("riskLevel", regulation.getRiskLevel()));
    }

    public void deleteRegulation(int regulationId) {
        repo(REGULATIONS).delete(regulationId);
    }

    /** workOrderId = 0 when the alert does not belong to an order (for example low stock). */
    public void saveAlert(Alert alert, int workOrderId) {
        repo(ALERTS).save(alert.getAlertId(), new Document("workOrderId", workOrderId > 0 ? workOrderId : null)
                .append("alertId", alert.getAlertId())
                .append("message", alert.getMessage())
                .append("severity", alert.getSeverity())
                .append("isResolved", alert.getIsResolved())
                .append("createdDate", alert.getCreatedDate().isEmpty() ? null : alert.getCreatedDate())
                .append("source", alert.getSource())
                .append("resolvedBy", alert.getResolvedBy()));
    }

    public void saveReport(Report report, int workOrderId) {
        repo(REPORTS).save(report.getReportId(), new Document("reportId", report.getReportId())
                .append("reportType", report.getReportType())
                .append("generatedDate", MongoValues.toDate(report.getGeneratedDate()))
                .append("dataContent", report.getDataContent())
                .append("workOrderId", workOrderId > 0 ? workOrderId : null));
    }

    public void saveService(MaintenanceService service) {
        repo(SERVICE_CATALOG).save(service.getServiceId(), new Document("_class", service.getClass().getSimpleName())
                .append("parentClass", "MaintenanceService")
                .append("serviceId", service.getServiceId())
                .append("serviceName", service.getServiceName())
                .append("category", service.getCategory())
                .append("defaultPriority", service.getDefaultPriority())
                .append("taskType", service.getTaskType())
                .append("requiresImmediateAttention", service.requiresImmediateAttention())
                .append("priceUSD", MongoValues.money(service.calculatePrice()))
                .append("active", service.isActive()));
    }

    public void saveBillingDocument(BillingDocument document) {
        List<Document> lines = new ArrayList<>();
        for (BillingLine line : document.getLines()) {
            lines.add(new Document("description", line.getDescription())
                    .append("quantity", line.getQuantity())
                    .append("unitPrice", MongoValues.money(line.getUnitPrice()))
                    .append("total", MongoValues.money(line.calculatePrice())));
        }
        CostSummary totals = document.getTotals();
        repo(BILLING).save(document.getDocumentId(), new Document("documentId", document.getDocumentId())
                .append("number", document.getNumber())
                .append("type", document.getType())
                .append("workOrderId", document.getWorkOrderId())
                .append("workOrderIds", document.getWorkOrderIds())
                .append("clientId", document.getClientId())
                .append("clientName", document.getClientName())
                .append("clientContact", document.getClientContact())
                .append("clientAddress", document.getClientAddress())
                .append("clientIdentification", document.getClientIdentification().isEmpty() ? null : document.getClientIdentification())
                .append("clientEmail", document.getClientEmail().isEmpty() ? null : document.getClientEmail())
                .append("equipmentName", document.getEquipmentName())
                .append("issueDate", document.getIssueDate())
                .append("paymentMethod", document.getPaymentMethod())
                .append("issuedBy", document.getIssuedBy())
                .append("lines", lines)
                .append("servicePrice", MongoValues.money(totals.getServicePrice()))
                .append("additionalLabor", MongoValues.money(totals.getAdditionalLabor()))
                .append("partsCost", MongoValues.money(totals.getPartsCost()))
                .append("subtotal", MongoValues.money(totals.getSubtotal()))
                .append("discount", MongoValues.money(totals.getDiscount()))
                .append("taxableBase", MongoValues.money(totals.getTaxableBase()))
                .append("taxRate", MongoValues.money(totals.getTaxRate()))
                .append("tax", MongoValues.money(totals.getTax()))
                .append("total", MongoValues.money(totals.getTotal())));
    }

    private static BillingDocument toBillingDocument(Document d) {
        List<BillingLine> lines = new ArrayList<>();
        for (Map<String, Object> line : MongoValues.documentList(d, "lines")) {
            lines.add(new BillingLine(MongoValues.string(line, "description"), MongoValues.integer(line, "quantity", 1),
                    MongoValues.decimal(line, "unitPrice")));
        }
        CostSummary totals = new CostSummary(MongoValues.decimal(d, "servicePrice"), MongoValues.decimal(d, "additionalLabor"),
                MongoValues.decimal(d, "partsCost"), MongoValues.decimal(d, "subtotal"), MongoValues.decimal(d, "discount"),
                MongoValues.decimal(d, "taxableBase"), MongoValues.decimal(d, "taxRate"), MongoValues.decimal(d, "tax"),
                MongoValues.decimal(d, "total"));
        BillingDocument document = new BillingDocument(id(d, "documentId"), MongoValues.string(d, "number"),
                MongoValues.string(d, "type"),
                MongoValues.integer(d, "workOrderId", 0), MongoValues.integer(d, "clientId", 0),
                MongoValues.string(d, "clientName"), MongoValues.string(d, "clientContact"),
                MongoValues.string(d, "clientAddress"), MongoValues.string(d, "equipmentName"),
                MongoValues.date(d, "issueDate"), MongoValues.string(d, "paymentMethod"),
                MongoValues.string(d, "issuedBy"), lines, totals);
        List<Integer> orderIds = MongoValues.integerList(d, "workOrderIds");
        if (!orderIds.isEmpty()) {
            document.setInvoiceDetails(orderIds, MongoValues.string(d, "clientIdentification"),
                    MongoValues.string(d, "clientEmail"));
        }
        return document;
    }

    /**
     * The invoice document is the source of truth: if the connection failed after saving the
     * invoice but before saving its orders, the orders are still marked as invoiced here, so
     * they can never be invoiced twice.
     */
    private static void markInvoicedOrders(SystemState state) {
        for (BillingDocument document : state.billingDocuments) {
            if (!document.isInvoice()) {
                continue;
            }
            for (Integer orderId : document.getWorkOrderIds()) {
                WorkOrder order = state.findOrder(orderId);
                if (order != null && !order.isInvoiced()) {
                    order.setInvoiceNumber(document.getNumber());
                }
            }
        }
    }

    /** Saves an invoice together with the orders it marks as invoiced (one document each). */
    public void saveInvoice(BillingDocument invoice, List<WorkOrder> orders) {
        saveBillingDocument(invoice);
        for (WorkOrder order : orders) {
            saveWorkOrder(order);
        }
    }

    /** VAT rate of the "settings" collection, or null when it was never configured. */
    private BigDecimal loadConfiguredVatRate() {
        Document settings = repo(SETTINGS).findById(BILLING_SETTINGS_ID);
        if (settings == null || settings.get("vatRate") == null) {
            return null;
        }
        return MongoValues.decimal(settings, "vatRate");
    }

    /** Stores the VAT rate in the "settings" collection (document _id = 1). */
    public void saveVatRate(BigDecimal vatRate, String updatedBy) {
        repo(SETTINGS).save(BILLING_SETTINGS_ID, new Document("key", "billing")
                .append("vatRate", MongoValues.money(vatRate))
                .append("updatedBy", updatedBy)
                .append("updatedAt", java.time.LocalDateTime.now().toString()));
    }

    /** Typed ID field (clientId, partId...) or, when missing, the _id of the document. */
    private static int id(Document document, String field) {
        return MongoValues.integer(document, field, MongoValues.integer(document, "_id", 0));
    }

    static BigDecimal zero() {
        return BigDecimal.ZERO.setScale(2);
    }
}
