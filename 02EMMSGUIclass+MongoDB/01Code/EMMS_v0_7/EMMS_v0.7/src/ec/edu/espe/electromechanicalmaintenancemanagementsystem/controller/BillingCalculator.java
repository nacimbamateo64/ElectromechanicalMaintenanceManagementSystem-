package ec.edu.espe.electromechanicalmaintenancemanagementsystem.controller;

import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.CostSummary;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.Priceable;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.SystemState;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.WorkOrder;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.utils.MoneyUtils;
import java.math.BigDecimal;
import java.util.List;

/**
 * BUSINESS RULES of the amounts charged to a client (USD, BigDecimal, 2 decimals, HALF_UP):
 *
 * <pre>
 *   parts cost                      = sum(quantity x unit price)
 *   subtotal without VAT            = service price + additional labor + parts cost
 *   discount                        = never negative, never greater than the subtotal
 *   subtotal without taxes (base)   = subtotal without VAT - discount
 *   subtotal taxed with VAT (x %)   = base      (every service and spare part pays VAT)
 *   subtotal 0 %                    = 0.00
 *   VAT                             = base x rate / 100
 *   total                           = base + VAT
 * </pre>
 *
 * The service price already includes the standard labor of the service; "additional labor"
 * is only extra work, so labor is never charged twice. The model only stores the result
 * (CostSummary); it never calculates taxes itself.
 */
public final class BillingCalculator {
    /** VAT of Ecuador in force (SRI circular NAC-DGECCGC25-00000006). Used when the settings collection has no value. */
    public static final BigDecimal DEFAULT_VAT_RATE = new BigDecimal("15.00");
    private static final BigDecimal ONE_HUNDRED = new BigDecimal("100");
    private static final int INTERMEDIATE_SCALE = 10;

    private BillingCalculator() {
    }

    /** VAT rate configured in the "settings" collection, or 15 % when it was never configured. */
    public static BigDecimal vatRateOf(SystemState state) {
        BigDecimal configured = state == null ? null : state.getConfiguredVatRate();
        return configured == null ? DEFAULT_VAT_RATE : validateRate(configured);
    }

    /** Full breakdown of one charge. */
    public static CostSummary calculate(BigDecimal servicePrice, BigDecimal additionalLabor,
            List<? extends Priceable> parts, BigDecimal discount, BigDecimal vatRatePercent) {
        BigDecimal service = requireNonNegative(servicePrice, "El precio del servicio");
        BigDecimal labor = requireNonNegative(additionalLabor, "La mano de obra adicional");
        BigDecimal discountValue = requireNonNegative(discount, "El descuento");
        BigDecimal rate = validateRate(vatRatePercent);

        BigDecimal partsCost = MoneyUtils.ZERO;
        if (parts != null) {
            for (Priceable part : parts) {
                partsCost = partsCost.add(part.calculatePrice());
            }
        }
        partsCost = MoneyUtils.round(partsCost);

        BigDecimal subtotal = MoneyUtils.round(service.add(labor).add(partsCost));
        if (discountValue.compareTo(subtotal) > 0) {
            throw new IllegalArgumentException("El descuento ($" + discountValue.toPlainString()
                    + ") no puede ser mayor que el subtotal ($" + subtotal.toPlainString() + ").");
        }
        BigDecimal taxableBase = MoneyUtils.round(subtotal.subtract(discountValue));
        BigDecimal vat = calculateVat(taxableBase, rate);
        BigDecimal total = MoneyUtils.round(taxableBase.add(vat));
        return new CostSummary(service, labor, partsCost, subtotal, discountValue, taxableBase, rate, vat, total);
    }

    /** VAT of a taxable base: base x rate / 100, rounded HALF_UP to 2 decimals. */
    public static BigDecimal calculateVat(BigDecimal taxableBase, BigDecimal vatRatePercent) {
        BigDecimal rate = validateRate(vatRatePercent);
        return MoneyUtils.round(MoneyUtils.round(taxableBase)
                .multiply(rate).divide(ONE_HUNDRED, INTERMEDIATE_SCALE, MoneyUtils.ROUNDING));
    }

    /** Breakdown of a work order with its own adjustments (service, labor, parts, discount and rate). */
    public static CostSummary summarize(WorkOrder order) {
        return calculate(order.calculatePrice(), order.getAdditionalLabor(), order.getPartUsages(),
                order.getDiscount(), order.getTaxRate());
    }

    /** Calculates the breakdown and stores it in the order (the model only keeps the result). */
    public static CostSummary refresh(WorkOrder order) {
        CostSummary summary = summarize(order);
        order.applyCostSummary(summary);
        return summary;
    }

    /** Recalculates every order of the session (after reading MongoDB). */
    public static void refreshAll(SystemState state) {
        for (WorkOrder order : state.orders) {
            refresh(order);
        }
    }

    /** Validates new adjustments of an order with the same rules, before changing the order. */
    public static void validateAdjustments(WorkOrder order, BigDecimal additionalLabor, BigDecimal discount,
            BigDecimal vatRatePercent) {
        calculate(order.calculatePrice(), additionalLabor, order.getPartUsages(), discount, vatRatePercent);
    }

    private static BigDecimal validateRate(BigDecimal rate) {
        BigDecimal value = requireNonNegative(rate, "La tasa de IVA");
        if (value.compareTo(ONE_HUNDRED) > 0) {
            throw new IllegalArgumentException("La tasa de IVA no puede ser mayor que 100 %.");
        }
        return value;
    }

    private static BigDecimal requireNonNegative(BigDecimal value, String field) {
        if (value == null) {
            return MoneyUtils.ZERO;
        }
        if (value.signum() < 0) {
            throw new IllegalArgumentException(field + " no puede ser negativo.");
        }
        return MoneyUtils.round(value);
    }
}
