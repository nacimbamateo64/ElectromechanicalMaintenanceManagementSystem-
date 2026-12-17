package ec.edu.espe.electromechanicalmaintenancemanagementsystem.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Standard service catalogue. Prices are illustrative USD estimates and can be adjusted.
 * POLYMORPHISM: the catalogue is a List of MaintenanceService (abstract type);
 * each element is a PreventiveService, CorrectiveService, DiagnosticService or
 * EmergencyService and answers getCategory(), getDefaultPriority() and describe()
 * in its own way.
 */
public final class MaintenancePriceCatalog {
    private static final List<MaintenanceService> SERVICES = new ArrayList<>();

    static {
        SERVICES.addAll(createDefaultServices());
    }

    /** The 14 standard services, used when the service_catalog collection is still empty. */
    public static List<MaintenanceService> createDefaultServices() {
        List<MaintenanceService> services = new ArrayList<>();
        services.add(new CorrectiveService(1, "Reparación o rebobinado de motor pequeño", "85.00"));
        services.add(new DiagnosticService(2, "Inspección y diagnóstico de motor", "25.00"));
        services.add(new PreventiveService(3, "Mantenimiento preventivo de motor eléctrico", "45.00"));
        services.add(new CorrectiveService(4, "Cambio de rodamientos", "55.00"));
        services.add(new CorrectiveService(5, "Reparación de cableado eléctrico", "40.00"));
        services.add(new CorrectiveService(6, "Reparación y mantenimiento de bombas", "65.00"));
        services.add(new PreventiveService(7, "Mantenimiento de ventiladores industriales", "50.00"));
        services.add(new DiagnosticService(8, "Inspección de tablero de control", "35.00"));
        services.add(new CorrectiveService(9, "Cambio de contactor o relé (mano de obra)", "30.00"));
        services.add(new PreventiveService(10, "Mantenimiento de generadores", "90.00"));
        services.add(new DiagnosticService(11, "Inspección de alineación y vibración", "60.00"));
        services.add(new EmergencyService(12, "Visita técnica de emergencia", "75.00"));
        services.add(new PreventiveService(13, "Limpieza y lubricación", "20.00"));
        services.add(new DiagnosticService(14, "Prueba de aislamiento", "35.00"));
        return services;
    }

    /** Replaces the catalogue with the services read from MongoDB. */
    public static synchronized void replaceServices(List<MaintenanceService> services) {
        if (services == null || services.isEmpty()) {
            return;
        }
        SERVICES.clear();
        SERVICES.addAll(services);
    }

    public static synchronized void addService(MaintenanceService service) {
        if (findById(service.getServiceId()) != null) {
            throw new IllegalArgumentException("Ya existe un servicio con el ID " + service.getServiceId() + ".");
        }
        SERVICES.add(service);
    }

    public static int nextServiceId() {
        return Identifiable.nextId(SERVICES);
    }

    /** Only active services can be selected for new orders. */
    public static List<MaintenanceService> getActiveServices() {
        List<MaintenanceService> active = new ArrayList<>();
        for (MaintenanceService service : SERVICES) {
            if (service.isActive()) {
                active.add(service);
            }
        }
        return active;
    }

    private MaintenancePriceCatalog() { }

    public static List<MaintenanceService> getServices() {
        return Collections.unmodifiableList(SERVICES);
    }

    public static MaintenanceService findById(int serviceId) {
        for (MaintenanceService service : SERVICES) {
            if (service.getId() == serviceId) return service;
        }
        return null;
    }

    public static int serviceCount() {
        return SERVICES.size();
    }
}
