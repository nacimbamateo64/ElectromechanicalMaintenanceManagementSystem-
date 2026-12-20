package ec.edu.espe.electromechanicalmaintenancemanagementsystem.controller;

import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.BillingDocument;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.BillingLine;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.Client;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.CostSummary;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.Equipment;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.PartUsage;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.SystemState;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.WorkOrder;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.WorkOrderStatus;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.utils.MoneyUtils;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * BUSINESS RULES of the billing documents (they only change objects in memory; BillingController
 * checks the permissions and saves the result in MongoDB):
 * <ul>
 * <li>Quote (COT-000001): any order that is not cancelled.</li>
 * <li>Academic voucher (CMP-000001): one COMPLETED order, only once.</li>
 * <li>Invoice (FAC-000001): one or more COMPLETED orders of the same client that were never
 *     charged before (no voucher and no invoice). One line per service, additional labor and
 *     spare part; VAT of the settings collection (15 % by default).</li>
 * </ul>
 * Numbers are sequential per type and never repeated.
 */
public class BillingService {
    /** Kept for compatibility: the list now lives in the model (BillingDocument). */
    public static final String[] PAYMENT_METHODS = BillingDocument.PAYMENT_METHODS;

    private final SystemState state;

    public BillingService(SystemState state) {
        this.state = state;
    }

    // ------------------------------------------------------------------ quotes and vouchers

    public BillingDocument createQuote(WorkOrder order, String issuedBy) {
        if (order == null) {
            throw new IllegalArgumentException("Seleccione una orden de trabajo.");
        }
        if (order.getStatusType() == WorkOrderStatus.CANCELLED) {
            throw new IllegalStateException("No se puede cotizar una orden cancelada.");
        }
        return build(order, BillingDocument.TYPE_QUOTE, nextNumber(BillingDocument.TYPE_QUOTE), "No aplica", issuedBy);
    }

    public BillingDocument issueVoucher(WorkOrder order, String paymentMethod, String issuedBy) {
        if (order == null) {
            throw new IllegalArgumentException("Seleccione una orden de trabajo.");
        }
        if (order.getStatusType() != WorkOrderStatus.COMPLETED) {
            throw new IllegalStateException("Solo se emiten comprobantes de órdenes completadas. La orden #"
                    + order.getWorkOrderId() + " está " + order.getStatusType().getLabel().toLowerCase() + ".");
        }
        if (order.hasVoucher()) {
            throw new IllegalStateException("La orden #" + order.getWorkOrderId() + " ya tiene el comprobante "
                    + order.getVoucherNumber() + ". No se generan comprobantes duplicados.");
        }
        if (order.isInvoiced()) {
            throw new IllegalStateException("La orden #" + order.getWorkOrderId() + " ya fue cobrada con la factura "
                    + order.getInvoiceNumber() + ".");
        }
        for (BillingDocument document : state.findDocumentsOfOrder(order.getWorkOrderId())) {
            if (document.isVoucher()) {
                throw new IllegalStateException("La orden #" + order.getWorkOrderId() + " ya tiene el comprobante "
                        + document.getNumber() + ".");
            }
        }
        requirePaymentMethod(paymentMethod);
        BillingDocument document = build(order, BillingDocument.TYPE_VOUCHER,
                nextNumber(BillingDocument.TYPE_VOUCHER), paymentMethod, issuedBy);
        order.setVoucherNumber(document.getNumber());
        return document;
    }

    private BillingDocument build(WorkOrder order, String type, String number, String paymentMethod, String issuedBy) {
        Client client = state.findClient(order.getClientId());
        if (client == null) {
            throw new IllegalStateException("La orden #" + order.getWorkOrderId() + " no tiene un cliente registrado.");
        }
        Equipment equipment = state.findEquipment(order.getEquipmentId());
        List<BillingLine> lines = new ArrayList<>();
        addLinesOf(order, lines, "");
        BillingDocument document = new BillingDocument(state.nextBillingDocumentId(), number, type,
                order.getWorkOrderId(), client.getClientId(), client.getName(), client.getContactInfo(),
                client.getAddress(), equipment == null ? "" : equipment.getName(), LocalDate.now().toString(),
                paymentMethod, issuedBy, lines, BillingCalculator.refresh(order));
        state.billingDocuments.add(document);
        return document;
    }

    // ------------------------------------------------------------------ invoices

    /** Completed orders of the client that can still be invoiced (never charged before). */
    public List<WorkOrder> findInvoiceableOrders(int clientId) {
        List<WorkOrder> result = new ArrayList<>();
        for (WorkOrder order : state.findOrdersByClient(clientId)) {
            if (isInvoiceable(order)) {
                result.add(order);
            }
        }
        return result;
    }

    /** Clients with at least one order ready to be invoiced. */
    public List<Client> findClientsWithInvoiceableOrders() {
        List<Client> result = new ArrayList<>();
        for (Client client : state.clients) {
            if (!findInvoiceableOrders(client.getClientId()).isEmpty()) {
                result.add(client);
            }
        }
        return result;
    }

    public boolean isInvoiceable(WorkOrder order) {
        return order != null && order.getStatusType() == WorkOrderStatus.COMPLETED && !order.isCharged()
                && !isCoveredByAnyInvoice(order.getWorkOrderId());
    }

    /**
     * Totals of an invoice for the selected orders, WITHOUT issuing it (preview on screen):
     * one line per concept, discounts of the orders added together and the VAT in force.
     */
    public InvoicePreview previewInvoice(int clientId, Collection<Integer> orderIds) {
        Client client = requireClient(clientId);
        List<WorkOrder> orders = requireInvoiceableOrders(client, orderIds);
        List<BillingLine> lines = new ArrayList<>();
        BigDecimal services = MoneyUtils.ZERO;
        BigDecimal labor = MoneyUtils.ZERO;
        BigDecimal discount = MoneyUtils.ZERO;
        List<PartUsage> parts = new ArrayList<>();
        boolean severalOrders = orders.size() > 1;
        for (WorkOrder order : orders) {
            addLinesOf(order, lines, severalOrders ? "Orden #" + order.getWorkOrderId() + " - " : "");
            services = services.add(order.calculatePrice());
            labor = labor.add(order.getAdditionalLabor());
            discount = discount.add(order.getDiscount());
            parts.addAll(order.getPartUsages());
        }
        CostSummary totals = BillingCalculator.calculate(services, labor, parts, discount,
                BillingCalculator.vatRateOf(state));
        return new InvoicePreview(client, orders, lines, totals);
    }

    /** Issues the invoice and marks every included order as invoiced (in memory). */
    public BillingDocument issueInvoice(int clientId, Collection<Integer> orderIds, String paymentMethod,
            String issuedBy) {
        requirePaymentMethod(paymentMethod);
        InvoicePreview preview = previewInvoice(clientId, orderIds);
        Client client = preview.getClient();
        String number = nextNumber(BillingDocument.TYPE_INVOICE);
        List<Integer> ids = new ArrayList<>();
        Set<String> equipmentNames = new LinkedHashSet<>();
        for (WorkOrder order : preview.getOrders()) {
            ids.add(order.getWorkOrderId());
            Equipment equipment = state.findEquipment(order.getEquipmentId());
            if (equipment != null) {
                equipmentNames.add(equipment.getName());
            }
        }
        BillingDocument invoice = new BillingDocument(state.nextBillingDocumentId(), number,
                BillingDocument.TYPE_INVOICE, ids.get(0), client.getClientId(), client.getName(),
                client.getContactInfo(), client.getAddress(), String.join(", ", equipmentNames),
                LocalDate.now().toString(), paymentMethod, issuedBy, preview.getLines(), preview.getTotals());
        invoice.setInvoiceDetails(ids, client.getIdentification(), client.getEmail());
        for (WorkOrder order : preview.getOrders()) {
            order.setInvoiceNumber(number);
        }
        state.billingDocuments.add(invoice);
        return invoice;
    }

    /** Undoes issueInvoice in memory when MongoDB could not save it. */
    public void cancelUnsavedInvoice(BillingDocument invoice) {
        if (!state.billingDocuments.remove(invoice)) {
            return; // the session was reloaded from MongoDB: the stored data is already consistent
        }
        for (Integer orderId : invoice.getWorkOrderIds()) {
            WorkOrder order = state.findOrder(orderId);
            if (order != null && invoice.getNumber().equals(order.getInvoiceNumber())) {
                order.setInvoiceNumber("");
            }
        }
    }

    private List<WorkOrder> requireInvoiceableOrders(Client client, Collection<Integer> orderIds) {
        if (orderIds == null || orderIds.isEmpty()) {
            if (findInvoiceableOrders(client.getClientId()).isEmpty()) {
                throw new IllegalStateException("El cliente " + client.getName()
                        + " no tiene órdenes completadas pendientes de facturar.");
            }
            throw new IllegalArgumentException("Seleccione al menos una orden para facturar.");
        }
        List<WorkOrder> orders = new ArrayList<>();
        for (Integer orderId : new LinkedHashSet<>(orderIds)) {
            WorkOrder order = state.findOrder(orderId);
            if (order == null) {
                throw new IllegalArgumentException("La orden #" + orderId + " ya no existe.");
            }
            if (order.getClientId() != client.getClientId()) {
                throw new IllegalArgumentException("La orden #" + orderId + " no pertenece al cliente " + client.getName() + ".");
            }
            if (order.getStatusType() != WorkOrderStatus.COMPLETED) {
                throw new IllegalStateException("Solo se facturan órdenes completadas. La orden #" + orderId
                        + " está " + order.getStatusType().getLabel().toLowerCase() + ".");
            }
            if (order.isInvoiced() || isCoveredByAnyInvoice(orderId)) {
                throw new IllegalStateException("La orden #" + orderId + " ya fue facturada"
                        + (order.isInvoiced() ? " en la factura " + order.getInvoiceNumber() : "") + ".");
            }
            if (order.hasVoucher()) {
                throw new IllegalStateException("La orden #" + orderId + " ya fue cobrada con el comprobante "
                        + order.getVoucherNumber() + ".");
            }
            orders.add(order);
        }
        return orders;
    }

    private boolean isCoveredByAnyInvoice(int orderId) {
        for (BillingDocument document : state.findDocumentsOfOrder(orderId)) {
            if (document.isInvoice()) {
                return true;
            }
        }
        return false;
    }

    private Client requireClient(int clientId) {
        Client client = state.findClient(clientId);
        if (client == null) {
            throw new IllegalArgumentException("Seleccione un cliente.");
        }
        return client;
    }

    private static void requirePaymentMethod(String paymentMethod) {
        if (paymentMethod == null || paymentMethod.isBlank()) {
            throw new IllegalArgumentException("Seleccione la forma de pago.");
        }
    }

    /** One line for the service, one for additional labor (if any) and one per spare part. */
    private static void addLinesOf(WorkOrder order, List<BillingLine> lines, String prefix) {
        lines.add(new BillingLine(prefix + "Servicio: " + order.getServiceName(), 1, order.calculatePrice()));
        if (order.getAdditionalLabor().signum() > 0) {
            lines.add(new BillingLine(prefix + "Mano de obra adicional", 1, order.getAdditionalLabor()));
        }
        for (PartUsage usage : order.getPartUsages()) {
            lines.add(new BillingLine(prefix + "Repuesto: " + usage.getPartName(), usage.getQuantity(), usage.getUnitPrice()));
        }
    }

    /** Next sequential number: COT-000001 quotes, CMP-000001 vouchers, FAC-000001 invoices. */
    public String nextNumber(String type) {
        String prefix = prefixOf(type);
        int max = 0;
        for (BillingDocument document : state.billingDocuments) {
            String number = document.getNumber();
            if (number != null && number.startsWith(prefix)) {
                try {
                    max = Math.max(max, Integer.parseInt(number.substring(prefix.length())));
                } catch (NumberFormatException ignored) {
                    // a manually edited number is skipped; the sequence continues with the others
                }
            }
        }
        return String.format("%s%06d", prefix, max + 1);
    }

    private static String prefixOf(String type) {
        if (BillingDocument.TYPE_INVOICE.equals(type)) {
            return "FAC-";
        }
        return BillingDocument.TYPE_VOUCHER.equals(type) ? "CMP-" : "COT-";
    }

    /** Lines and totals of an invoice before it is issued. */
    public static final class InvoicePreview {
        private final Client client;
        private final List<WorkOrder> orders;
        private final List<BillingLine> lines;
        private final CostSummary totals;

        InvoicePreview(Client client, List<WorkOrder> orders, List<BillingLine> lines, CostSummary totals) {
            this.client = client;
            this.orders = orders;
            this.lines = lines;
            this.totals = totals;
        }

        public Client getClient() {
            return client;
        }

        public List<WorkOrder> getOrders() {
            return new ArrayList<>(orders);
        }

        public List<BillingLine> getLines() {
            return new ArrayList<>(lines);
        }

        public CostSummary getTotals() {
            return totals;
        }
    }
}
