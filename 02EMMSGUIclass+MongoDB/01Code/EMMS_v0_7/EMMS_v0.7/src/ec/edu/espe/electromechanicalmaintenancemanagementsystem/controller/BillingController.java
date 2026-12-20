package ec.edu.espe.electromechanicalmaintenancemanagementsystem.controller;

import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.BillingDocument;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.Client;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.Permission;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.ReportDocument;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.ReportGenerator;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.WorkOrder;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.WorkOrderStatus;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * Quotes (proformas), academic vouchers, invoices with VAT and their history.
 * Checks the permissions of the role, delegates the rules to BillingService/BillingCalculator
 * and saves the result in MongoDB Atlas.
 */
public class BillingController extends BaseController {

    public BillingController(AppContext context) {
        super(context);
    }

    private BillingService service() {
        return new BillingService(state());
    }

    public List<BillingDocument> getDocuments() {
        context.requireAny(Permission.CREATE_QUOTES, Permission.GENERATE_VOUCHERS, Permission.GENERATE_INVOICES,
                Permission.VIEW_FINANCIAL_REPORTS);
        List<BillingDocument> documents = new ArrayList<>(state().billingDocuments);
        documents.sort((a, b) -> Integer.compare(b.getDocumentId(), a.getDocumentId()));
        return documents;
    }

    /** Orders that can be quoted or receive a voucher: with a client and not cancelled. */
    public List<WorkOrder> getBillableOrders() {
        List<WorkOrder> orders = new ArrayList<>();
        for (WorkOrder order : state().orders) {
            if (order.getClientId() > 0 && order.getStatusType() != WorkOrderStatus.CANCELLED) {
                orders.add(order);
            }
        }
        return orders;
    }

    /** Next number of the given type, shown on screen before generating the document. */
    public String nextNumber(String type) {
        return service().nextNumber(type);
    }

    public BillingDocument createQuote(int orderId) {
        require(Permission.CREATE_QUOTES);
        WorkOrder order = requireOrder(orderId);
        BillingDocument document = service().createQuote(order, context.getCurrentUser().getDisplayName());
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
        BillingDocument document = service().issueVoucher(order, paymentMethod,
                context.getCurrentUser().getDisplayName());
        persist(() -> {
            store().saveBillingDocument(document);
            saveOrder(order);
        });
        return document;
    }

    // ------------------------------------------------------------------ invoices

    /** VAT rate in force (settings collection, 15 % by default). */
    public BigDecimal getVatRate() {
        return BillingCalculator.vatRateOf(state());
    }

    /** Clients that have completed orders not charged yet. */
    public List<Client> getClientsToInvoice() {
        require(Permission.GENERATE_INVOICES);
        return service().findClientsWithInvoiceableOrders();
    }

    public List<WorkOrder> getInvoiceableOrders(int clientId) {
        require(Permission.GENERATE_INVOICES);
        return service().findInvoiceableOrders(clientId);
    }

    /** Lines and totals of the invoice for the selected orders, without issuing it. */
    public BillingService.InvoicePreview previewInvoice(int clientId, Collection<Integer> orderIds) {
        require(Permission.GENERATE_INVOICES);
        return service().previewInvoice(clientId, orderIds);
    }

    /**
     * Issues the invoice FAC-000001..., marks the orders as invoiced and saves everything in
     * MongoDB (first the invoice, then each order). If Atlas fails nothing stays in memory.
     */
    public BillingDocument issueInvoice(int clientId, Collection<Integer> orderIds, String paymentMethod) {
        require(Permission.GENERATE_INVOICES);
        BillingService service = service();
        BillingDocument invoice = service.issueInvoice(clientId, orderIds, paymentMethod,
                context.getCurrentUser().getDisplayName());
        List<WorkOrder> invoiced = new ArrayList<>();
        for (Integer orderId : invoice.getWorkOrderIds()) {
            invoiced.add(state().findOrder(orderId));
        }
        try {
            persist(() -> {
                store().saveBillingDocument(invoice);
                for (WorkOrder order : invoiced) {
                    saveOrder(order);
                }
            });
        } catch (RuntimeException exception) {
            service.cancelUnsavedInvoice(invoice);
            throw exception;
        }
        return invoice;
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
