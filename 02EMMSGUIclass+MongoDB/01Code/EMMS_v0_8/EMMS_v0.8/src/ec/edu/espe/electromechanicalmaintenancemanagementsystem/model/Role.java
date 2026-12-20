package ec.edu.espe.electromechanicalmaintenancemanagementsystem.model;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;

/**
 * Roles of EMMS. The code (English) is stored in MongoDB; the label (Spanish) is shown.
 * Each role owns a fixed set of permissions that the controllers check before every operation.
 */
public enum Role {
    ADMINISTRATOR("Administrator", "Administrador", EnumSet.allOf(Permission.class)),
    TECHNICIAN("Technician", "Técnico", EnumSet.of(
            Permission.VIEW_DASHBOARD, Permission.VIEW_ASSIGNED_ORDERS, Permission.EXECUTE_ORDERS,
            Permission.VIEW_EQUIPMENT, Permission.VIEW_HISTORY, Permission.VIEW_INVENTORY,
            Permission.VIEW_CATALOG, Permission.MANAGE_ALERTS)),
    RECEPTIONIST("Receptionist", "Recepcionista / Operador", EnumSet.of(
            Permission.VIEW_DASHBOARD, Permission.VIEW_CLIENTS, Permission.MANAGE_CLIENTS,
            Permission.VIEW_EQUIPMENT, Permission.MANAGE_EQUIPMENT, Permission.VIEW_TECHNICIANS,
            Permission.VIEW_ALL_ORDERS, Permission.CREATE_ORDERS, Permission.CANCEL_ORDERS,
            Permission.MANAGE_SCHEDULES, Permission.VIEW_HISTORY, Permission.VIEW_INVENTORY,
            Permission.VIEW_CATALOG, Permission.CREATE_QUOTES, Permission.GENERATE_VOUCHERS, Permission.GENERATE_INVOICES,
            Permission.VIEW_OPERATIONAL_REPORTS));

    private final String code;
    private final String label;
    private final Set<Permission> permissions;

    Role(String code, String label, Set<Permission> permissions) {
        this.code = code;
        this.label = label;
        this.permissions = Collections.unmodifiableSet(permissions);
    }

    public String getCode() {
        return code;
    }

    public String getLabel() {
        return label;
    }

    public Set<Permission> getPermissions() {
        return permissions;
    }

    public boolean allows(Permission permission) {
        return permissions.contains(permission);
    }

    /** Accepts the stored code or the Spanish label; unknown values get the most restricted role. */
    public static Role fromValue(String value) {
        if (value != null) {
            for (Role role : values()) {
                if (role.code.equalsIgnoreCase(value.trim()) || role.label.equalsIgnoreCase(value.trim())
                        || role.name().equalsIgnoreCase(value.trim())) {
                    return role;
                }
            }
            if (value.trim().equalsIgnoreCase("Operator") || value.trim().equalsIgnoreCase("Recepcionista")) {
                return RECEPTIONIST;
            }
        }
        return TECHNICIAN;
    }

    @Override
    public String toString() {
        return label;
    }
}
