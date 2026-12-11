package ec.edu.espe.electromechanicalmaintenancemanagementsystem.model;

import java.math.BigDecimal;

/** Immutable result of CostCalculator: every amount already rounded to 2 decimals. */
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

    CostSummary(BigDecimal servicePrice, BigDecimal additionalLabor, BigDecimal partsCost, BigDecimal subtotal,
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
}
