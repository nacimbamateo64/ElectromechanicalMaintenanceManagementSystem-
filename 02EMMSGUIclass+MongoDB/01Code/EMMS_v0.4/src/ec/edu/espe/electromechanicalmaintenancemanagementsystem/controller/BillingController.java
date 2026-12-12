package ec.edu.espe.electromechanicalmaintenancemanagementsystem.controller;

import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.*;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/** Quotes (proformas), academic vouchers and their history. */
public class BillingController extends BaseController {

    public BillingController(AppContext context) {
        super(context);
    }

    public List<BillingDocument> getDocuments() {
        context.requireAny(Permission.CREATE_QUOTES, Permission.GENERATE_VOUCHERS, Permission.VIEW_FINANCIAL_REPORTS);
        List<BillingDocument> documents = new ArrayList<>(state().billingDocuments);
        documents.sort((a, b) -> Integer.compare(b.getDocumentId(), a.getDocumentId()));
        return documents;
    }

    /** Orders that can be billed: with a client and not cancelled. */
    public List<WorkOrder> getBillableOrders() {
        List<WorkOrder> orders = new ArrayList<>();
        for (WorkOrder order : state().orders) {
            if (order.getClientId() > 0 && order.getStatusType() != WorkOrderStatus.CANCELLED) {
                orders.add(order);
            }
        }
        return orders;
    }

    public BillingDocument createQuote(int orderId) {
        require(Permission.CREATE_QUOTES);
        WorkOrder order = requireOrder(orderId);
        BillingDocument document = new BillingService(state()).createQuote(order, context.getCurrentUser().getDisplayName());
        try {
            persist(() -> store().saveBillingDocument(document));
        } catch (RuntimeException exception) {
            state().billingDocuments.remove(document);
            throw exception;
        }
        return document;
    }

    public BillingDocument issueVoucher(int orderId, String paymentMethod) {
        require(Permission.GENERATE_VOUCHERS);
        WorkOrder order = requireOrder(orderId);
        BillingDocument document = new BillingService(state()).issueVoucher(order, paymentMethod,
                context.getCurrentUser().getDisplayName());
        persist(() -> {
            store().saveBillingDocument(document);
            store().saveWorkOrder(order);
        });
        return document;
    }

    /** Printable version of the document (same data for PDF and printer). */
    public ReportDocument toPrintable(BillingDocument document) {
        return ReportGenerator.billingDocument(document);
    }

    public String clientNameOf(WorkOrder order) {
        Client client = state().findClient(order.getClientId());
        return client == null ? "Sin cliente" : client.getName();
    }

    private WorkOrder requireOrder(int orderId) {
        WorkOrder order = state().findOrder(orderId);
        if (order == null) {
            throw new IllegalArgumentException("Seleccione una orden de trabajo.");
        }
        return order;
    }

    public static String timestamp() {
        return LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"));
    }
}
