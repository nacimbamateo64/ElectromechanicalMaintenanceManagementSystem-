package ec.edu.espe.electromechanicalmaintenancemanagementsystem.model;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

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

    public static MaintenanceService getService(int index) {
        return SERVICES.get(index);
    }

    public static MaintenanceService findById(int serviceId) {
        for (MaintenanceService service : SERVICES) {
            if (service.getId() == serviceId) return service;
        }
        return null;
    }

    public static void showPrices() {
        System.out.println("\n===== LISTA DE PRECIOS DE SERVICIOS DE MANTENIMIENTO (USD) =====");
        System.out.printf("%-4s %-12s %-45s %10s%n", "N.º", "Categoría", "Servicio", "Precio");
        System.out.println("--------------------------------------------------------------------------");
        for (int i = 0; i < SERVICES.size(); i++) {
            MaintenanceService service = SERVICES.get(i);
            System.out.printf("%-4d %-12s %-45s $%9s%s%n", i + 1, service.getCategory(),
                    service.getServiceName(), service.calculatePrice().toPlainString(),
                    service.requiresImmediateAttention() ? "  (!)" : "");
        }
        System.out.println("\nLos precios son estimados en USD. Repuestos, materiales e impuestos pueden cobrarse por separado.");
    }

    public static int chooseService(UserInput input) {
        showPrices();
        return input.readIntInRange("Elija el servicio de mantenimiento: ", 1, SERVICES.size()) - 1;
    }

    public static int serviceCount() {
        return SERVICES.size();
    }

    /** Catalogue ID of the service at the given zero-based index (IDs start at 1). */
    public static int serviceId(int index) {
        return SERVICES.get(index).getServiceId();
    }

    public static String serviceName(int index) {
        return SERVICES.get(index).getServiceName();
    }

    public static double servicePrice(int index) {
        return SERVICES.get(index).calculatePrice().doubleValue();
    }

    public static void save(Path directory) {
        List<Map<String, Object>> rows = new ArrayList<>();
        for (MaintenanceService service : SERVICES) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("serviceId", service.getServiceId());
            row.put("serviceName", service.getServiceName());
            row.put("serviceType", service.getClass().getSimpleName());
            row.put("category", service.getCategory());
            row.put("defaultPriority", service.getDefaultPriority());
            row.put("taskType", service.getTaskType());
            row.put("requiresImmediateAttention", service.requiresImmediateAttention());
            row.put("priceUSD", service.calculatePrice().doubleValue());
            rows.add(row);
        }
        new JsonFileManager(directory.resolve("service_catalog.json")).writeObjects(rows);
        Path csv = directory.resolve("service_catalog.csv");
        try {
            Files.createDirectories(directory);
            try (BufferedWriter writer = Files.newBufferedWriter(csv, StandardCharsets.UTF_8)) {
                writer.write("Service ID,Service Name,Service Type,Category,Default Priority,Task Type,Immediate Attention,Price USD");
                writer.newLine();
                for (MaintenanceService service : SERVICES) {
                    String name = service.getServiceName().replace("\"", "\"\"");
                    writer.write(service.getServiceId() + ",\"" + name + "\"," + service.getClass().getSimpleName()
                            + "," + service.getCategory() + "," + service.getDefaultPriority() + ","
                            + service.getTaskType() + "," + service.requiresImmediateAttention() + ","
                            + service.calculatePrice().toPlainString());
                    writer.newLine();
                }
            }
        } catch (IOException exception) {
            System.out.println("No se pudo exportar el CSV del catálogo de servicios: " + exception.getMessage());
        }
    }
}
