package ec.edu.espe.electromechanicalmaintenancemanagementsystem.model;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * ABSTRACTION + INHERITANCE: base class of every service in the price catalogue.
 * Subclasses: PreventiveService, CorrectiveService, DiagnosticService, EmergencyService.
 * POLYMORPHISM: getCategory(), getDefaultPriority() and getTaskType() are abstract;
 * requiresImmediateAttention() is overridden by EmergencyService.
 */
public abstract class MaintenanceService implements Identifiable, Priceable, java.io.Serializable {
    private final int serviceId;
    private String serviceName;
    private BigDecimal basePrice;
    private boolean active = true;

    protected MaintenanceService(int serviceId, String serviceName, String basePrice) {
        if (serviceId <= 0) {
            throw new IllegalArgumentException("El ID del servicio debe ser positivo.");
        }
        BigDecimal price;
        try {
            price = new BigDecimal(basePrice).setScale(2, RoundingMode.UNNECESSARY);
        } catch (ArithmeticException | NumberFormatException | NullPointerException exception) {
            throw new IllegalArgumentException("El precio debe ser un número con máximo 2 decimales: " + basePrice);
        }
        if (price.signum() < 0) {
            throw new IllegalArgumentException("El precio no debe ser negativo.");
        }
        this.serviceId = serviceId;
        this.serviceName = serviceName;
        this.basePrice = price;
    }

    @Override
    public int getId() {
        return serviceId;
    }

    public int getServiceId() {
        return serviceId;
    }

    public String getServiceName() {
        return serviceName;
    }

    public BigDecimal getBasePrice() {
        return basePrice;
    }

    /**
     * Changes the catalogue price. Orders keep the price copied when they were created,
     * so only NEW orders use the new value.
     */
    public void changePrice(BigDecimal newPrice) {
        if (newPrice == null || newPrice.signum() < 0) {
            throw new IllegalArgumentException("El precio no debe ser negativo.");
        }
        this.basePrice = newPrice.setScale(2, RoundingMode.HALF_UP);
    }

    public void rename(String newName) {
        if (newName == null || newName.isBlank()) {
            throw new IllegalArgumentException("El nombre del servicio es obligatorio.");
        }
        this.serviceName = newName.trim();
    }

    /** Inactive services stay in the catalogue (old orders use them) but cannot be chosen for new orders. */
    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    /**
     * Factory used when the catalogue is read from MongoDB: the stored class name
     * (or category) decides which subclass is created, so polymorphism is preserved.
     */
    public static MaintenanceService create(String type, int serviceId, String serviceName, BigDecimal price) {
        String priceText = price.setScale(2, RoundingMode.HALF_UP).toPlainString();
        String key = type == null ? "" : type.toLowerCase(java.util.Locale.ROOT);
        if (key.contains("prevent")) {
            return new PreventiveService(serviceId, serviceName, priceText);
        }
        if (key.contains("diagn")) {
            return new DiagnosticService(serviceId, serviceName, priceText);
        }
        if (key.contains("emerg")) {
            return new EmergencyService(serviceId, serviceName, priceText);
        }
        return new CorrectiveService(serviceId, serviceName, priceText);
    }

    /** Exact catalogue price in USD (2 decimals). */
    @Override
    public BigDecimal calculatePrice() {
        return basePrice;
    }

    public abstract String getCategory();

    public abstract String getDefaultPriority();

    public abstract String getTaskType();

    /** Overridden only by services that must be attended immediately. */
    public boolean requiresImmediateAttention() {
        return false;
    }

    public String describe() {
        return String.format("[%s] %s - %s (prioridad sugerida: %s)",
                getCategory(), serviceName, getFormattedPrice(), getDefaultPriority());
    }

    public boolean belongsToCategory(String category) {
        return getCategory().equalsIgnoreCase(category);
    }

    public boolean costsMoreThan(BigDecimal amount) {
        return basePrice.compareTo(amount) > 0;
    }

    @Override
    public String toString() {
        return getClass().getSimpleName() + "{serviceId=" + serviceId + ", serviceName=" + serviceName
                + ", category=" + getCategory() + ", price=" + basePrice.toPlainString() + "}";
    }
}
