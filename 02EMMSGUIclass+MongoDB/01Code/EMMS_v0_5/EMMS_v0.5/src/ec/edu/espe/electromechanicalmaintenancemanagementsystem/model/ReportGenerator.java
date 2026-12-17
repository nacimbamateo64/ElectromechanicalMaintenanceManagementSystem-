package ec.edu.espe.electromechanicalmaintenancemanagementsystem.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Builds the reports of EMMS from the data loaded from MongoDB, applying the filters chosen by
 * the user. Every report returns a ReportDocument (columns, rows and totals) that the view shows
 * in a JTable and that is exported to PDF or printed without changes.
 */
public class ReportGenerator {
    public static final String COMPANY_NAME = "EMMS - Electromechanical Maintenance Management System";

    private final SystemState state;

    public ReportGenerator(SystemState state) {
        this.state = state;
    }

    /** Values of the "Estado" filter for each report. */
    public static String[] statusOptions(ReportType type) {
        switch (type) {
            case WORK_ORDERS:
            case MAINTENANCE:
                return new String[]{ReportFilter.ALL, WorkOrderStatus.PENDING.getLabel(),
                    WorkOrderStatus.IN_PROGRESS.getLabel(), WorkOrderStatus.COMPLETED.getLabel(),
                    WorkOrderStatus.CANCELLED.getLabel()};
            case INVENTORY:
                return new String[]{ReportFilter.ALL, "Disponible", "Stock bajo", "Agotado"};
            case EQUIPMENT:
                return new String[]{ReportFilter.ALL, "Operativo", "En mantenimiento", "Fuera de servicio", "Available"};
            case FINANCIAL:
                String[] methods = BillingDocument.PAYMENT_METHODS;
                String[] options = new String[methods.length + 1];
                options[0] = ReportFilter.ALL;
                System.arraycopy(methods, 0, options, 1, methods.length);
                return options;
            default:
                return new String[]{ReportFilter.ALL};
        }
    }

    public ReportDocument generate(ReportType type, ReportFilter filter) {
        ReportDocument document;
        switch (type) {
            case CLIENTS:
                document = clients(filter);
                break;
            case EQUIPMENT:
                document = equipment(filter);
                break;
            case WORK_ORDERS:
                document = workOrders(filter);
                break;
            case MAINTENANCE:
                document = maintenance(filter);
                break;
            case INVENTORY:
                document = inventory(filter);
                break;
            case FINANCIAL:
                document = financial(filter);
                break;
            default:
                document = clientAnalysis(filter);
                break;
        }
        document.setFilterDescription(type.usesDates() ? filter.describe()
                : "Estado: " + filter.getStatus() + "   Búsqueda: "
                + (filter.getText().isEmpty() ? "(ninguna)" : "\"" + filter.getText() + "\""));
        document.setGeneratedDate(LocalDate.now().toString());
        return document;
    }

    private ReportDocument clients(ReportFilter filter) {
        ReportDocument document = new ReportDocument(ReportType.CLIENTS.getTitle());
        document.setColumns(new String[]{"ID", "Nombre", "Contacto", "Dirección", "Equipos", "Servicios"},
                new float[]{0.6f, 2.2f, 1.4f, 2.4f, 1f, 1f}, new boolean[]{true, false, false, false, true, true});
        int equipmentTotal = 0;
        int servicesTotal = 0;
        for (Client client : state.clients) {
            if (!filter.acceptsText(client.getClientId(), client.getName(), client.getContactInfo(), client.getAddress())) {
                continue;
            }
            int services = countValidOrders(state.findOrdersByClient(client.getClientId()));
            document.addRow(client.getClientId(), client.getName(), client.getContactInfo(), client.getAddress(),
                    client.countEquipment(), services);
            equipmentTotal += client.countEquipment();
            servicesTotal += services;
        }
        document.addTotal("Clientes listados", String.valueOf(document.getRows().size()));
        document.addTotal("Equipos registrados", String.valueOf(equipmentTotal));
        document.addTotal("Servicios contratados", String.valueOf(servicesTotal));
        return document;
    }

    private ReportDocument equipment(ReportFilter filter) {
        ReportDocument document = new ReportDocument(ReportType.EQUIPMENT.getTitle());
        document.setColumns(new String[]{"ID", "Equipo", "N.º de serie", "Ubicación", "Estado", "Cliente", "Órdenes",
            "Último mantenimiento"},
                new float[]{0.6f, 2f, 1.3f, 1.6f, 1.3f, 2f, 0.9f, 1.5f},
                new boolean[]{true, false, false, false, false, false, true, false});
        document.setLandscape(true);
        for (Equipment equipment : state.equipments) {
            Client owner = state.findOwnerOf(equipment.getEquipmentId());
            String ownerName = owner == null ? "Sin cliente" : owner.getName();
            if (!filter.acceptsStatus(equipment.getStatus())
                    || !filter.acceptsText(equipment.getEquipmentId(), equipment.getName(), equipment.getSerialNumber(),
                            equipment.getLocation(), ownerName)) {
                continue;
            }
            String last = equipment.findLatestHistory().map(MaintenanceHistory::getMaintenanceDate).orElse("Sin registro");
            document.addRow(equipment.getEquipmentId(), equipment.getName(), equipment.getSerialNumber(),
                    equipment.getLocation(), equipment.getStatus(), ownerName,
                    state.findOrdersByEquipment(equipment.getEquipmentId()).size(), last);
        }
        document.addTotal("Equipos listados", String.valueOf(document.getRows().size()));
        return document;
    }

    private ReportDocument workOrders(ReportFilter filter) {
        ReportDocument document = new ReportDocument(ReportType.WORK_ORDERS.getTitle());
        document.setColumns(new String[]{"N.º orden", "Cliente", "Equipo", "Técnico", "Servicio", "Fecha", "Estado", "Costo total"},
                new float[]{0.8f, 1.8f, 1.5f, 1.4f, 2.4f, 1f, 1.1f, 1.1f},
                new boolean[]{true, false, false, false, false, false, false, true});
        document.setLandscape(true);
        BigDecimal total = BigDecimal.ZERO;
        int completed = 0;
        for (WorkOrder order : state.orders) {
            String client = clientName(order.getClientId());
            String equipment = equipmentName(order.getEquipmentId());
            String technician = order.getTechnician() == null ? "Sin asignar" : order.getTechnician().getName();
            String status = order.getStatusType().getLabel();
            if (!filter.acceptsDate(order.getCreationDate()) || !filter.acceptsStatus(status)
                    || !filter.acceptsText(order.getWorkOrderId(), client, equipment, technician, order.getServiceName(),
                            order.getDescription())) {
                continue;
            }
            BigDecimal value = order.calculateBillableTotal();
            document.addRow(order.getWorkOrderId(), client, equipment, technician,
                    order.getServiceName().isEmpty() ? order.getDescription() : order.getServiceName(),
                    order.getCreationDate(), status, money(value));
            total = total.add(value);
            if (order.getStatusType() == WorkOrderStatus.COMPLETED) {
                completed++;
            }
        }
        document.addTotal("Órdenes listadas", String.valueOf(document.getRows().size()));
        document.addTotal("Órdenes completadas", String.valueOf(completed));
        document.addTotal("Valor total (sin canceladas)", money(total));
        return document;
    }

    private ReportDocument maintenance(ReportFilter filter) {
        ReportDocument document = new ReportDocument(ReportType.MAINTENANCE.getTitle());
        document.setColumns(new String[]{"Orden", "Equipo", "Tipo de mantenimiento", "Técnico", "Fecha", "Tareas realizadas",
            "Estado"},
                new float[]{0.7f, 1.9f, 1.6f, 1.6f, 1f, 1.2f, 1.1f},
                new boolean[]{true, false, false, false, false, true, false});
        document.setLandscape(true);
        int tasksDone = 0;
        for (WorkOrder order : state.orders) {
            String equipment = equipmentName(order.getEquipmentId());
            String type = order.getServiceCategory().isEmpty() ? "General" : order.getServiceCategory();
            String technician = order.getTechnician() == null ? "Sin asignar" : order.getTechnician().getName();
            String date = order.getCompletedDate().isEmpty() ? order.getCreationDate() : order.getCompletedDate();
            String status = order.getStatusType().getLabel();
            if (!filter.acceptsDate(date) || !filter.acceptsStatus(status)
                    || !filter.acceptsText(order.getWorkOrderId(), equipment, type, technician)) {
                continue;
            }
            document.addRow(order.getWorkOrderId(), equipment, type, technician, date,
                    order.countCompletedTasks() + " de " + order.countTasks(), status);
            tasksDone += order.countCompletedTasks();
        }
        document.addTotal("Mantenimientos listados", String.valueOf(document.getRows().size()));
        document.addTotal("Tareas realizadas", String.valueOf(tasksDone));
        return document;
    }

    private ReportDocument inventory(ReportFilter filter) {
        ReportDocument document = new ReportDocument(ReportType.INVENTORY.getTitle());
        document.setColumns(new String[]{"Código", "Repuesto", "Proveedor", "Disponible", "Mínimo", "Precio unitario",
            "Valor existencias", "Estado de stock"},
                new float[]{0.8f, 2.2f, 1.8f, 1f, 0.9f, 1.2f, 1.3f, 1.2f},
                new boolean[]{false, false, false, true, true, true, true, false});
        document.setLandscape(true);
        BigDecimal total = BigDecimal.ZERO;
        int units = 0;
        for (Part part : state.parts) {
            String level = part.describeStockLevel();
            if (!filter.acceptsStatus(level)
                    || !filter.acceptsText(part.getPartId(), part.getName(), part.getSupplier(), partCode(part))) {
                continue;
            }
            document.addRow(partCode(part), part.getName(), part.getSupplier(), part.getStockQuantity(),
                    part.getMinimumStock(), money(part.getUnitPrice()), money(part.calculatePrice()), level);
            total = total.add(part.calculatePrice());
            units += part.getStockQuantity();
        }
        document.addTotal("Repuestos listados", String.valueOf(document.getRows().size()));
        document.addTotal("Unidades en existencia", String.valueOf(units));
        document.addTotal("Valor total del inventario", money(total));
        return document;
    }

    private ReportDocument financial(ReportFilter filter) {
        ReportDocument document = new ReportDocument(ReportType.FINANCIAL.getTitle());
        document.setColumns(new String[]{"Comprobante", "Cliente", "Orden", "Fecha", "Forma de pago", "Subtotal",
            "Descuento", "Impuesto", "Total"},
                new float[]{1.2f, 2f, 0.7f, 1f, 1.3f, 1f, 1f, 1f, 1f},
                new boolean[]{false, false, true, false, false, true, true, true, true});
        document.setLandscape(true);
        BigDecimal subtotal = BigDecimal.ZERO;
        BigDecimal discount = BigDecimal.ZERO;
        BigDecimal tax = BigDecimal.ZERO;
        BigDecimal total = BigDecimal.ZERO;
        for (BillingDocument voucher : state.billingDocuments) {
            if (!voucher.isVoucher() || !filter.acceptsDate(voucher.getIssueDate())
                    || !filter.acceptsStatus(voucher.getPaymentMethod())
                    || !filter.acceptsText(voucher.getNumber(), voucher.getClientName(), voucher.getWorkOrderId())) {
                continue;
            }
            CostSummary totals = voucher.getTotals();
            document.addRow(voucher.getNumber(), voucher.getClientName(), voucher.getWorkOrderId(), voucher.getIssueDate(),
                    voucher.getPaymentMethod(), money(totals.getSubtotal()), money(totals.getDiscount()),
                    money(totals.getTax()), money(totals.getTotal()));
            subtotal = subtotal.add(totals.getSubtotal());
            discount = discount.add(totals.getDiscount());
            tax = tax.add(totals.getTax());
            total = total.add(totals.getTotal());
        }
        document.addTotal("Comprobantes listados", String.valueOf(document.getRows().size()));
        document.addTotal("Subtotal", money(subtotal));
        document.addTotal("Descuentos", money(discount));
        document.addTotal("Impuestos", money(tax));
        document.addTotal("Total facturado", money(total));
        return document;
    }

    private ReportDocument clientAnalysis(ReportFilter filter) {
        ReportDocument document = new ReportDocument(ReportType.CLIENT_ANALYSIS.getTitle());
        document.setColumns(new String[]{"ID", "Cliente", "Servicios contratados", "Valor total", "Promedio de gasto"},
                new float[]{0.6f, 2.6f, 1.4f, 1.3f, 1.3f}, new boolean[]{true, false, true, true, true});
        SystemState filtered = new SystemState();
        for (Client client : state.clients) {
            if (filter.acceptsText(client.getClientId(), client.getName())) {
                filtered.clients.add(client);
            }
        }
        for (WorkOrder order : state.orders) {
            if (filter.acceptsDate(order.getCreationDate())) {
                filtered.orders.add(order);
            }
        }
        ClientSpendingAnalyzer analyzer = new ClientSpendingAnalyzer(filtered);
        for (ClientSpending spending : analyzer.summarizeSpendingByClient()) {
            document.addRow(spending.getClient().getClientId(), spending.getClient().getName(), spending.getPurchaseCount(),
                    money(spending.getTotalSpent()), money(spending.calculateAveragePerPurchase()));
        }
        Optional<ClientSpending> frequent = analyzer.findMostFrequentClient();
        Optional<ClientSpending> biggest = analyzer.findBiggestSpender();
        document.addTotal("Ingresos totales", money(analyzer.calculateTotalRevenue()));
        document.addTotal("Promedio por orden", money(analyzer.calculateAverageOrderPrice()));
        document.addTotal("Cliente más frecuente", frequent.map(s -> s.getClient().getName()
                + " (" + s.getPurchaseCount() + " servicios)").orElse("Sin datos"));
        document.addTotal("Cliente con mayor gasto", biggest.map(s -> s.getClient().getName()
                + " (" + money(s.getTotalSpent()) + ")").orElse("Sin datos"));
        return document;
    }

    /** Printable document of a quote, voucher or invoice (used for its PDF, preview and printing). */
    public static ReportDocument billingDocument(BillingDocument billing) {
        ReportDocument document = new ReportDocument(billing.describeType());
        document.setDocumentNumber(billing.getNumber());
        document.setGeneratedDate(billing.getIssueDate());
        document.setGeneratedBy(billing.getIssuedBy());
        List<String> client = new ArrayList<>();
        client.add("Nombre: " + billing.getClientName());
        if (billing.isInvoice()) {
            client.add("Cédula / RUC: " + (billing.getClientIdentification().isEmpty() ? "No registrada"
                    : billing.getClientIdentification()));
        }
        client.add("Teléfono: " + billing.getClientContact());
        client.add("Dirección: " + billing.getClientAddress());
        if (billing.isInvoice() && !billing.getClientEmail().isEmpty()) {
            client.add("Correo: " + billing.getClientEmail());
        }
        document.addSection("DATOS DEL CLIENTE", client.toArray(new String[0]));
        String equipment = billing.getEquipmentName().isEmpty() ? "-" : billing.getEquipmentName();
        if (billing.isInvoice()) {
            document.addSection("DATOS DE LA FACTURA", "Órdenes de trabajo: " + billing.describeOrders(),
                    "Equipos: " + equipment, "Forma de pago: " + billing.getPaymentMethod(),
                    "Emitida por: " + billing.getIssuedBy());
        } else {
            document.addSection("DATOS DEL SERVICIO", "Orden de trabajo: #" + billing.getWorkOrderId(),
                    "Equipo: " + equipment, "Forma de pago: " + billing.getPaymentMethod());
        }
        document.setColumns(new String[]{"Descripción", "Cantidad", "Precio unitario", "Total"},
                new float[]{4f, 1f, 1.3f, 1.3f}, new boolean[]{false, true, true, true});
        for (BillingLine line : billing.getLines()) {
            document.addRow(line.getDescription(), line.getQuantity(), money(line.getUnitPrice()), money(line.calculatePrice()));
        }
        addTaxTotals(document, billing.getTotals());
        document.setSignatureLabel(billing.isQuote() ? "Firma del responsable" : "Firma del cliente");
        if (billing.isInvoice()) {
            document.setFooterNote("Factura académica generada por EMMS. No reemplaza al comprobante electrónico "
                    + "autorizado por el SRI.");
        } else {
            document.setFooterNote(billing.isVoucher()
                    ? "Comprobante académico. No constituye factura electrónica autorizada por el SRI."
                    : "Proforma válida por 15 días. Documento académico sin valor tributario.");
        }
        return document;
    }

    /** Totals in the order of an Ecuadorian invoice: subtotals with and without VAT, discount, VAT and total. */
    private static void addTaxTotals(ReportDocument document, CostSummary totals) {
        String rate = totals.getTaxRate().stripTrailingZeros().toPlainString();
        document.addTotal("Subtotal sin IVA", money(totals.getSubtotal()));
        if (totals.hasDiscount()) {
            document.addTotal("Descuento", "-" + money(totals.getDiscount()));
        }
        document.addTotal("Subtotal sin impuestos", money(totals.getSubtotalWithoutTaxes()));
        document.addTotal("Subtotal gravado IVA " + rate + " %", money(totals.getTaxedSubtotal()));
        document.addTotal("Subtotal 0 %", money(totals.getZeroRateSubtotal()));
        document.addTotal("IVA " + rate + " %", money(totals.getTax()));
        document.addTotal("TOTAL", money(totals.getTotal()));
    }

    public static String money(BigDecimal value) {
        return String.format(Locale.US, "$%,.2f", value == null ? BigDecimal.ZERO : value);
    }

    public static String partCode(Part part) {
        return String.format("REP-%03d", part.getPartId());
    }

    private String clientName(int clientId) {
        Client client = state.findClient(clientId);
        return client == null ? "Sin cliente" : client.getName();
    }

    private String equipmentName(int equipmentId) {
        Equipment equipment = state.findEquipment(equipmentId);
        return equipment == null ? "Sin equipo" : equipment.getName();
    }

    private static int countValidOrders(List<WorkOrder> orders) {
        int count = 0;
        for (WorkOrder order : orders) {
            if (order.getStatusType() != WorkOrderStatus.CANCELLED) {
                count++;
            }
        }
        return count;
    }
}
