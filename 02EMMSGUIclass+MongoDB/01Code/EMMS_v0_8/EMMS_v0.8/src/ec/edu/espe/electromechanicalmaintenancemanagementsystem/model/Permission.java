package ec.edu.espe.electromechanicalmaintenancemanagementsystem.model;

/** Every operation of EMMS that is protected by the role of the user. */
public enum Permission {
    VIEW_DASHBOARD("Ver panel principal"),
    VIEW_CLIENTS("Consultar clientes"),
    MANAGE_CLIENTS("Registrar y actualizar clientes"),
    VIEW_EQUIPMENT("Consultar equipos"),
    MANAGE_EQUIPMENT("Registrar y actualizar equipos"),
    VIEW_TECHNICIANS("Consultar técnicos"),
    MANAGE_TECHNICIANS("Gestionar técnicos"),
    VIEW_ALL_ORDERS("Consultar todas las órdenes"),
    VIEW_ASSIGNED_ORDERS("Consultar órdenes asignadas"),
    CREATE_ORDERS("Crear órdenes de trabajo"),
    EXECUTE_ORDERS("Registrar tareas, repuestos y estado"),
    CANCEL_ORDERS("Cancelar órdenes"),
    MANAGE_SCHEDULES("Programar mantenimientos"),
    VIEW_HISTORY("Consultar historial técnico"),
    MANAGE_SAFETY("Gestionar normas de seguridad"),
    VIEW_INVENTORY("Consultar inventario"),
    MANAGE_INVENTORY("Gestionar inventario"),
    MANAGE_ALERTS("Atender alertas"),
    VIEW_CATALOG("Consultar catálogo de servicios"),
    MANAGE_PRICES("Gestionar precios del catálogo"),
    CREATE_QUOTES("Elaborar cotizaciones"),
    GENERATE_VOUCHERS("Generar comprobantes"),
    GENERATE_INVOICES("Emitir facturas con IVA"),
    VIEW_OPERATIONAL_REPORTS("Consultar reportes operativos"),
    VIEW_FINANCIAL_REPORTS("Consultar reportes financieros"),
    MANAGE_USERS("Gestionar usuarios y roles"),
    DELETE_RECORDS("Autorizar eliminaciones"),
    VIEW_CONNECTION("Ver estado de conexión");

    private final String description;

    Permission(String description) {
        this.description = description;
    }

    public String getDescription() {
        return description;
    }
}
