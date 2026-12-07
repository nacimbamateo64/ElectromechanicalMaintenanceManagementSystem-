package ec.edu.espe.electromechanicalmaintenancemanagementsystem.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/**
 * Business rule for the price of a work order (all amounts in USD, BigDecimal, 2 decimals):
 *
 *   parts cost    = sum(quantity x unit price)
 *   subtotal      = service price + additional labor + parts cost
 *   taxable base  = subtotal - discount
 *   tax           = taxable base x tax rate / 100
 *   total         = taxable base + tax
 *
 * The service price already includes the standard labor of the service; "additional labor"
 * is only extra work, so labor is never charged twice.
 */
public final class CostCalculator {
    private static final int SCALE = 2;
    private static final BigDecimal ONE_HUNDRED = new BigDecimal("100");

    private CostCalculator() {
    }

    public static CostSummary calculate(BigDecimal servicePrice, BigDecimal additionalLabor,
            List<? extends Priceable> parts, BigDecimal discount, BigDecimal taxRatePercent) {
        BigDecimal service = requireNonNegative(servicePrice, "El precio del servicio");
        BigDecimal labor = requireNonNegative(additionalLabor, "La mano de obra adicional");
        BigDecimal discountValue = requireNonNegative(discount, "El descuento");
        BigDecimal rate = requireNonNegative(taxRatePercent, "La tasa de impuesto");
        if (rate.compareTo(ONE_HUNDRED) > 0) {
            throw new IllegalArgumentException("La tasa de impuesto no puede ser mayor que 100 %.");
        }

        BigDecimal partsCost = BigDecimal.ZERO;
        if (parts != null) {
            for (Priceable part : parts) {
                partsCost = partsCost.add(part.calculatePrice());
            }
        }
        partsCost = round(partsCost);

        BigDecimal subtotal = round(service.add(labor).add(partsCost));
        if (discountValue.compareTo(subtotal) > 0) {
            throw new IllegalArgumentException("El descuento ($" + discountValue.toPlainString()
                    + ") no puede ser mayor que el subtotal ($" + subtotal.toPlainString() + ").");
        }
        BigDecimal taxableBase = round(subtotal.subtract(discountValue));
        BigDecimal tax = round(taxableBase.multiply(rate).divide(ONE_HUNDRED, 10, RoundingMode.HALF_UP));
        BigDecimal total = round(taxableBase.add(tax));
        return new CostSummary(service, labor, partsCost, subtotal, discountValue, taxableBase, rate, tax, total);
    }

    private static BigDecimal requireNonNegative(BigDecimal value, String field) {
        if (value == null) {
            return BigDecimal.ZERO.setScale(SCALE);
        }
        if (value.signum() < 0) {
            throw new IllegalArgumentException(field + " no puede ser negativo.");
        }
        return round(value);
    }

    public static BigDecimal round(BigDecimal value) {
        return value.setScale(SCALE, RoundingMode.HALF_UP);
    }

    /** Parses an amount typed by the user ("12.5" or "12,5"); blank means zero. */
    public static BigDecimal parseAmount(String text, String field) {
        if (text == null || text.isBlank()) {
            return BigDecimal.ZERO.setScale(SCALE);
        }
        try {
            BigDecimal value = new BigDecimal(text.trim().replace(',', '.'));
            if (value.signum() < 0) {
                throw new IllegalArgumentException(field + " no puede ser negativo.");
            }
            return round(value);
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException(field + " debe ser un número válido (ejemplo: 12.50).");
        }
    }
}
