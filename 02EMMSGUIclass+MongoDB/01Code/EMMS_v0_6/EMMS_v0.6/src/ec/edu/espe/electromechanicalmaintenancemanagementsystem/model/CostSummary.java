package ec.edu.espe.electromechanicalmaintenancemanagementsystem.model;

import java.math.BigDecimal;

/**
 * Immutable breakdown of a charge, calculated by controller.BillingCalculator (the business
 * rules). The model only stores and shows it. Every amount is already rounded to 2 decimals.
 */
public final class CostSummary {
    private final BigDecimal servicePrice;
    private final BigDecimal additionalLabor;
    private final BigDecimal partsCost;
    private final BigDecimal subtotal;
    private final BigDecimal discount;
    private final BigDecimal taxableBase;
    private final BigDecimal taxRate;
    private final BigDecimal tax;
    private final BigDecimal total;

    public CostSummary(BigDecimal servicePrice, BigDecimal additionalLabor, BigDecimal partsCost, BigDecimal subtotal,
            BigDecimal discount, BigDecimal taxableBase, BigDecimal taxRate, BigDecimal tax, BigDecimal total) {
        this.servicePrice = servicePrice;
        this.additionalLabor = additionalLabor;
        this.partsCost = partsCost;
        this.subtotal = subtotal;
        this.discount = discount;
        this.taxableBase = taxableBase;
        this.taxRate = taxRate;
        this.tax = tax;
        this.total = total;
    }

    public BigDecimal getServicePrice() {
        return servicePrice;
    }

    public BigDecimal getAdditionalLabor() {
        return additionalLabor;
    }

    public BigDecimal getPartsCost() {
        return partsCost;
    }

    public BigDecimal getSubtotal() {
        return subtotal;
    }

    public BigDecimal getDiscount() {
        return discount;
    }

    public BigDecimal getTaxableBase() {
        return taxableBase;
    }

    /** Tax rate in percent, for example 15.00. */
    public BigDecimal getTaxRate() {
        return taxRate;
    }

    public BigDecimal getTax() {
        return tax;
    }

    public BigDecimal getTotal() {
        return total;
    }

    /** "Subtotal sin impuestos": subtotal after the discount (the taxable base). */
    public BigDecimal getSubtotalWithoutTaxes() {
        return taxableBase;
    }

    /** "Subtotal gravado con IVA": every service and spare part pays VAT, so it equals the base. */
    public BigDecimal getTaxedSubtotal() {
        return taxableBase;
    }

    /** "Subtotal 0 %": nothing sold by the workshop is VAT exempt. */
    public BigDecimal getZeroRateSubtotal() {
        return BigDecimal.ZERO.setScale(2);
    }

    public boolean hasDiscount() {
        return discount.signum() > 0;
    }
}
