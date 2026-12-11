package ec.edu.espe.electromechanicalmaintenancemanagementsystem.model;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Academic voucher ("comprobante") or quote ("proforma") of a work order.
 * It is NOT an electronic invoice authorised by the SRI.
 * All amounts are copied at the moment of issue, so the document never changes afterwards.
 */
public class BillingDocument implements Identifiable, Searchable, java.io.Serializable {
    public static final String TYPE_QUOTE = "Quote";
    public static final String TYPE_VOUCHER = "Voucher";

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

    /** Spanish name of the document type. */
    public String describeType() {
        return isVoucher() ? "Comprobante académico" : "Cotización (proforma)";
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
                || String.valueOf(workOrderId).equals(term.trim());
    }
}
