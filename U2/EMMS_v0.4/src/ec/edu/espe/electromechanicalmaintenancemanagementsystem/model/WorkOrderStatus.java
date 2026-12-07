package ec.edu.espe.electromechanicalmaintenancemanagementsystem.model;

/**
 * Life cycle of a work order. The value stored in MongoDB is in English
 * (code), the label shown in the interface is in Spanish.
 */
public enum WorkOrderStatus {
    PENDING("Pending", "Pendiente"),
    IN_PROGRESS("In Progress", "En proceso"),
    COMPLETED("Completed", "Completada"),
    CANCELLED("Cancelled", "Cancelada");

    private final String code;
    private final String label;

    WorkOrderStatus(String code, String label) {
        this.code = code;
        this.label = label;
    }

    public String getCode() {
        return code;
    }

    public String getLabel() {
        return label;
    }

    /** Accepts the code, the Spanish label and the legacy value "Closed" (= Completed). */
    public static WorkOrderStatus fromValue(String value) {
        if (value == null || value.isBlank()) {
            return PENDING;
        }
        String text = value.trim();
        if (text.equalsIgnoreCase("Closed") || text.equalsIgnoreCase("Cerrada")) {
            return COMPLETED;
        }
        if (text.equalsIgnoreCase("InProgress") || text.equalsIgnoreCase("In_Progress")) {
            return IN_PROGRESS;
        }
        for (WorkOrderStatus status : values()) {
            if (status.code.equalsIgnoreCase(text) || status.label.equalsIgnoreCase(text)) {
                return status;
            }
        }
        return PENDING;
    }

    /** Spanish label of any stored value. */
    public static String labelOf(String value) {
        return fromValue(value).getLabel();
    }

    public boolean isFinished() {
        return this == COMPLETED || this == CANCELLED;
    }

    @Override
    public String toString() {
        return label;
    }
}
