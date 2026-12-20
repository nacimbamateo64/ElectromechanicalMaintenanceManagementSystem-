package ec.edu.espe.electromechanicalmaintenancemanagementsystem.model;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Quote ("proforma"), academic voucher ("comprobante") or invoice ("factura") with VAT.
 * A quote or voucher belongs to ONE work order; an invoice groups one or more completed
 * orders of the same client. None of them is an electronic invoice authorised by the SRI.
 * All amounts are copied at the moment of issue, so the document never changes afterwards.
 */
public class BillingDocument implements Identifiable, Searchable, java.io.Serializable {
    public static final String TYPE_QUOTE = "Quote";
    public static final String TYPE_VOUCHER = "Voucher";
    public static final String TYPE_INVOICE = "Invoice";
    public static final String[] PAYMENT_METHODS = {"Efectivo", "Transferencia", "Tarjeta de débito",
        "Tarjeta de crédito", "Cheque"};

    private final int documentId;
    private final String number;
    private final String type;
    private final int workOrderId;
    private final int clientId;
    private final String clientName;
    private final String clientContact;
    private final String clientAddress;
    private final String equipmentName;
    private final String issueDate;
    private final String paymentMethod;
    private final String issuedBy;
    private final List<BillingLine> lines = new ArrayList<>();
    private final CostSummary totals;
    private final List<Integer> workOrderIds = new ArrayList<>();
    private String clientIdentification = "";
    private String clientEmail = "";

    public BillingDocument(int documentId, String number, String type, int workOrderId, int clientId,
            String clientName, String clientContact, String clientAddress, String equipmentName,
            String issueDate, String paymentMethod, String issuedBy, List<BillingLine> lines, CostSummary totals) {
        this.documentId = documentId;
        this.number = number;
        this.type = type;
        this.workOrderId = workOrderId;
        this.clientId = clientId;
        this.clientName = clientName;
        this.clientContact = clientContact;
        this.clientAddress = clientAddress;
        this.equipmentName = equipmentName;
        this.issueDate = issueDate;
        this.paymentMethod = paymentMethod;
        this.issuedBy = issuedBy;
        this.lines.addAll(lines);
        this.totals = totals;
        if (workOrderId > 0) {
            this.workOrderIds.add(workOrderId);
        }
    }

    /** Invoice data: every order it includes and the identification and e-mail of the client. */
    public void setInvoiceDetails(List<Integer> orderIds, String identification, String email) {
        workOrderIds.clear();
        if (orderIds != null) {
            workOrderIds.addAll(orderIds);
        }
        clientIdentification = identification == null ? "" : identification;
        clientEmail = email == null ? "" : email;
    }

    @Override
    public int getId() {
        return documentId;
    }

    public int getDocumentId() {
        return documentId;
    }

    public String getNumber() {
        return number;
    }

    public String getType() {
        return type;
    }

    public boolean isVoucher() {
        return TYPE_VOUCHER.equalsIgnoreCase(type);
    }

    public boolean isInvoice() {
        return TYPE_INVOICE.equalsIgnoreCase(type);
    }

    public boolean isQuote() {
        return !isVoucher() && !isInvoice();
    }

    /** Spanish name of the document type. */
    public String describeType() {
        if (isInvoice()) {
            return "Factura";
        }
        return isVoucher() ? "Comprobante académico" : "Cotización (proforma)";
    }

    /** Orders included in the document (one for quotes and vouchers, one or more for invoices). */
    public List<Integer> getWorkOrderIds() {
        return new ArrayList<>(workOrderIds);
    }

    public boolean coversOrder(int orderId) {
        return workOrderIds.contains(orderId);
    }

    /** "#3" or "#3, #5, #8" for the tables and the PDF. */
    public String describeOrders() {
        StringBuilder text = new StringBuilder();
        for (Integer id : workOrderIds) {
            text.append(text.length() == 0 ? "#" : ", #").append(id);
        }
        return text.toString();
    }

    public String getClientIdentification() {
        return clientIdentification;
    }

    public String getClientEmail() {
        return clientEmail;
    }

    public int getWorkOrderId() {
        return workOrderId;
    }

    public int getClientId() {
        return clientId;
    }

    public String getClientName() {
        return clientName;
    }

    public String getClientContact() {
        return clientContact;
    }

    public String getClientAddress() {
        return clientAddress;
    }

    public String getEquipmentName() {
        return equipmentName;
    }

    public String getIssueDate() {
        return issueDate;
    }

    public String getPaymentMethod() {
        return paymentMethod;
    }

    public String getIssuedBy() {
        return issuedBy;
    }

    public List<BillingLine> getLines() {
        return new ArrayList<>(lines);
    }

    public CostSummary getTotals() {
        return totals;
    }

    public BigDecimal getTotal() {
        return totals.getTotal();
    }

    @Override
    public boolean matchesSearchTerm(String term) {
        return Searchable.containsIgnoreCase(number, term)
                || Searchable.containsIgnoreCase(clientName, term)
                || Searchable.containsIgnoreCase(clientIdentification, term)
                || workOrderIds.contains(parseOrNegative(term.trim()));
    }

    private static int parseOrNegative(String text) {
        try {
            return Integer.parseInt(text.replace("#", ""));
        } catch (NumberFormatException exception) {
            return -1;
        }
    }
}
