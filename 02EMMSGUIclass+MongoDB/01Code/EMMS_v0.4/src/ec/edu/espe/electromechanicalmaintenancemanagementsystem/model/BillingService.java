package ec.edu.espe.electromechanicalmaintenancemanagementsystem.model;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Generates quotes (proformas) and academic vouchers from a work order.
 * Rules: a voucher only for COMPLETED orders and only ONE voucher per order;
 * numbers are sequential and never repeated; amounts are copied from the order.
 */
public class BillingService {
    public static final String[] PAYMENT_METHODS = {"Efectivo", "Transferencia", "Tarjeta de débito",
        "Tarjeta de crédito", "Cheque"};

    private final SystemState state;

    public BillingService(SystemState state) {
        this.state = state;
    }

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
        for (BillingDocument document : state.findDocumentsOfOrder(order.getWorkOrderId())) {
            if (document.isVoucher()) {
                throw new IllegalStateException("La orden #" + order.getWorkOrderId() + " ya tiene el comprobante "
                        + document.getNumber() + ".");
            }
        }
        if (paymentMethod == null || paymentMethod.isBlank()) {
            throw new IllegalArgumentException("Seleccione la forma de pago.");
        }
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
        lines.add(new BillingLine("Servicio: " + order.getServiceName(), 1, order.calculatePrice()));
        if (order.getAdditionalLabor().signum() > 0) {
            lines.add(new BillingLine("Mano de obra adicional", 1, order.getAdditionalLabor()));
        }
        for (PartUsage usage : order.getPartUsages()) {
            lines.add(new BillingLine("Repuesto: " + usage.getPartName(), usage.getQuantity(), usage.getUnitPrice()));
        }
        BillingDocument document = new BillingDocument(state.nextBillingDocumentId(), number, type,
                order.getWorkOrderId(), client.getClientId(), client.getName(), client.getContactInfo(),
                client.getAddress(), equipment == null ? "" : equipment.getName(), LocalDate.now().toString(),
                paymentMethod, issuedBy, lines, order.calculateCostSummary());
        state.billingDocuments.add(document);
        return document;
    }

    /** Next sequential number: COT-000001 for quotes, CMP-000001 for vouchers. */
    public String nextNumber(String type) {
        String prefix = BillingDocument.TYPE_VOUCHER.equals(type) ? "CMP-" : "COT-";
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
}
