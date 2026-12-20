package ec.edu.espe.electromechanicalmaintenancemanagementsystem.controller;

import ec.edu.espe.electromechanicalmaintenancemanagementsystem.utils.InputValidator;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.*;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;


/** Service catalogue: prices are kept in MongoDB and only affect NEW orders. */
public class CatalogController extends BaseController {
    public static final String[] TYPES = {"PreventiveService", "CorrectiveService", "DiagnosticService", "EmergencyService"};

    public CatalogController(AppContext context) {
        super(context);
    }

    public static String describeType(String type) {
        switch (type) {
            case "PreventiveService":
                return "Preventivo";
            case "DiagnosticService":
                return "Diagnóstico";
            case "EmergencyService":
                return "Emergencia";
            default:
                return "Correctivo";
        }
    }

    public List<MaintenanceService> getAll() {
        context.requireAny(Permission.VIEW_CATALOG, Permission.MANAGE_PRICES, Permission.CREATE_ORDERS);
        return new ArrayList<>(MaintenancePriceCatalog.getServices());
    }

    public MaintenanceService create(String type, String name, String priceText) {
        require(Permission.MANAGE_PRICES);
        requireText(name, "Nombre del servicio");
        rejectDuplicatedName(name, -1);
        BigDecimal price = InputValidator.parseMoney(priceText, "El precio");
        MaintenanceService service = MaintenanceService.create(type, MaintenancePriceCatalog.nextServiceId(), name.trim(), price);
        persist(() -> store().saveService(service));
        MaintenancePriceCatalog.addService(service);
        return service;
    }

    public MaintenanceService update(int serviceId, String name, String priceText, boolean active) {
        require(Permission.MANAGE_PRICES);
        MaintenanceService service = MaintenancePriceCatalog.findById(serviceId);
        if (service == null) {
            throw new IllegalArgumentException("El servicio seleccionado no existe.");
        }
        requireText(name, "Nombre del servicio");
        rejectDuplicatedName(name, serviceId);
        BigDecimal price = InputValidator.parseMoney(priceText, "El precio");
        String oldName = service.getServiceName();
        BigDecimal oldPrice = service.getBasePrice();
        boolean oldActive = service.isActive();
        service.rename(name);
        service.changePrice(price);
        service.setActive(active);
        try {
            persist(() -> store().saveService(service));
        } catch (RuntimeException exception) {
            service.rename(oldName);
            service.changePrice(oldPrice);
            service.setActive(oldActive);
            throw exception;
        }
        return service;
    }

    /** Number of orders that used the service (their stored price does not change). */
    public int countOrdersUsing(int serviceId) {
        int count = 0;
        for (WorkOrder order : state().orders) {
            if (order.getServiceId() == serviceId) {
                count++;
            }
        }
        return count;
    }

    /**
     * v0.6: rejects a service whose name is the same as another one, ignoring upper/lower case,
     * accents and extra spaces (e.g. "Rotulo Luminoso" and "Rótulo  luminoso" are the same service).
     */
    private void rejectDuplicatedName(String name, int ignoredId) {
        String key = normalizeName(name);
        for (MaintenanceService other : MaintenancePriceCatalog.getServices()) {
            if (other.getServiceId() != ignoredId && normalizeName(other.getServiceName()).equals(key)) {
                throw new IllegalArgumentException("Ya existe un servicio con ese nombre: "
                        + other.getServiceName() + " (ID " + other.getServiceId() + ").");
            }
        }
    }

    static String normalizeName(String name) {
        if (name == null) {
            return "";
        }
        String noAccents = java.text.Normalizer.normalize(name, java.text.Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
        return noAccents.trim().replaceAll("\\s+", " ").toLowerCase(java.util.Locale.ROOT);
    }
}
