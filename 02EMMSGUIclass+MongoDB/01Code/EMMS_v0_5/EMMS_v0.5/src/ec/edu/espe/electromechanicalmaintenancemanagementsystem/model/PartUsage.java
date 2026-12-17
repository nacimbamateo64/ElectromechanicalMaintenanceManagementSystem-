package ec.edu.espe.electromechanicalmaintenancemanagementsystem.model;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * COMPOSITION: one line "part x quantity" inside a work order.
 * The unit price is copied when the part is added, so later price changes
 * in the inventory do not alter the history of the order.
 * POLYMORPHISM: implements Priceable (quantity x unit price).
 */
public class PartUsage implements Priceable, java.io.Serializable {
    private final int partId;
    private final String partName;
    private int quantity;
    private final BigDecimal unitPrice;

    public PartUsage(int partId, String partName, int quantity, BigDecimal unitPrice) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("La cantidad del repuesto debe ser mayor que cero.");
        }
        if (unitPrice == null || unitPrice.signum() < 0) {
            throw new IllegalArgumentException("El precio unitario no puede ser negativo.");
        }
        this.partId = partId;
        this.partName = partName;
        this.quantity = quantity;
        this.unitPrice = unitPrice.setScale(2, RoundingMode.HALF_UP);
    }

    public int getPartId() {
        return partId;
    }

    public String getPartName() {
        return partName;
    }

    public int getQuantity() {
        return quantity;
    }

    public BigDecimal getUnitPrice() {
        return unitPrice;
    }

    void addQuantity(int extra) {
        if (extra <= 0) {
            throw new IllegalArgumentException("La cantidad del repuesto debe ser mayor que cero.");
        }
        quantity += extra;
    }

    /** Subtotal of the line: quantity x unit price. */
    @Override
    public BigDecimal calculatePrice() {
        return unitPrice.multiply(BigDecimal.valueOf(quantity)).setScale(2, RoundingMode.HALF_UP);
    }

    @Override
    public String toString() {
        return partName + " x " + quantity + " @ " + unitPrice.toPlainString();
    }
}
