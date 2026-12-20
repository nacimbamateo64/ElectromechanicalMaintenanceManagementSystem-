package ec.edu.espe.electromechanicalmaintenancemanagementsystem.controller;

import ec.edu.espe.electromechanicalmaintenancemanagementsystem.utils.InputValidator;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.utils.TextNormalizer;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.*;
import java.util.ArrayList;
import java.util.List;

import java.time.LocalDate;

/** Inventory of spare parts: CRUD, stock control (entries/exits) and low-stock alerts. */
public class PartController extends BaseController {

    public PartController(AppContext context) {
        super(context);
    }

    public List<Part> getAll() {
        context.requireAny(Permission.VIEW_INVENTORY, Permission.MANAGE_INVENTORY);
        return new ArrayList<>(state().parts);
    }

    public List<Part> find(String term) {
        if (term == null || term.isBlank()) {
            return getAll();
        }
        context.requireAny(Permission.VIEW_INVENTORY, Permission.MANAGE_INVENTORY);
        return Searchable.filter(state().parts, term.trim());
    }

    public List<Part> getLowStock() {
        List<Part> low = new ArrayList<>();
        for (Part part : getAll()) {
            if (part.needsRestock()) {
                low.add(part);
            }
        }
        return low;
    }

    public Part create(String name, int stock, String unitCostText, String supplier, int minimumStock) {
        require(Permission.MANAGE_INVENTORY);
        requireText(name, "Nombre del repuesto");
        requireText(supplier, "Proveedor");
        if (stock < 0 || minimumStock < 0) {
            throw new IllegalArgumentException("Las cantidades no pueden ser negativas.");
        }
        float unitCost = InputValidator.parseMoney(unitCostText, "El precio unitario").floatValue();
        rejectDuplicatedName(name.trim(), -1);
        Part part = new Part(state().nextPartId(), name.trim(), stock, unitCost, supplier.trim());
        part.setMinimumStock(minimumStock);
        state().parts.add(part);
        try {
            persist(() -> store().savePart(part));
        } catch (RuntimeException exception) {
            state().parts.remove(part);
            throw exception;
        }
        return part;
    }

    public Part update(int partId, String name, String unitCostText, String supplier, int minimumStock) {
        require(Permission.MANAGE_INVENTORY);
        Part part = requirePart(partId);
        requireText(name, "Nombre del repuesto");
        requireText(supplier, "Proveedor");
        if (minimumStock < 0) {
            throw new IllegalArgumentException("El stock mínimo no puede ser negativo.");
        }
        float unitCost = InputValidator.parseMoney(unitCostText, "El precio unitario").floatValue();
        rejectDuplicatedName(name.trim(), partId);
        part.setName(name.trim());
        part.setUnitCost(unitCost);
        part.setSupplier(supplier.trim());
        part.setMinimumStock(minimumStock);
        persist(() -> store().savePart(part));
        return part;
    }

    /**
     * Stock control: positive quantity = entry (purchase), negative = manual exit (damage, loss).
     * Exits cannot leave the stock below the units reserved by open work orders.
     */
    public Part adjustStock(int partId, int quantity, String reason) {
        require(Permission.MANAGE_INVENTORY);
        Part part = requirePart(partId);
        requireText(reason, "Motivo del movimiento");
        if (quantity == 0) {
            throw new IllegalArgumentException("La cantidad del movimiento no puede ser cero.");
        }
        if (quantity > 0) {
            part.increaseStock(quantity);
        } else {
            int reserved = reservedUnits(partId);
            if (part.getStockQuantity() + quantity < reserved) {
                throw new IllegalArgumentException("No se puede retirar: " + reserved
                        + " unidades están reservadas por órdenes abiertas.");
            }
            part.decreaseStock(-quantity);
        }
        Alert alert = createLowStockAlertIfNeeded(part);
        persist(() -> {
            store().savePart(part);
            if (alert != null) {
                store().saveAlert(alert, 0);
            }
        });
        return part;
    }

    /** Units of the part requested by orders that are still open. */
    public int reservedUnits(int partId) {
        int reserved = 0;
        for (WorkOrder order : state().orders) {
            if (order.canBeModified()) {
                reserved += order.quantityOfPart(partId);
            }
        }
        return reserved;
    }

    public void delete(int partId) {
        require(Permission.DELETE_RECORDS);
        Part part = requirePart(partId);
        if (state().isPartReferenced(partId)) {
            throw new IllegalArgumentException("No se puede eliminar: el repuesto está registrado en órdenes de trabajo.");
        }
        persist(() -> store().deletePart(partId));
        state().parts.remove(part);
    }

    private Alert createLowStockAlertIfNeeded(Part part) {
        if (!part.needsRestock()) {
            return null;
        }
        for (Alert alert : state().alerts) {
            if (alert.isPending() && "Inventario".equals(alert.getSource()) && alert.getMessage().contains(part.getName())) {
                return null;
            }
        }
        Alert alert = new Alert(state().nextAlertId(), "Stock bajo de " + part.getName() + ": quedan "
                + part.getStockQuantity() + " unidades (mínimo " + part.getMinimumStock() + ").",
                part.getStockQuantity() == 0 ? "High" : "Medium", false);
        alert.setCreatedDate(LocalDate.now().toString());
        alert.setSource("Inventario");
        state().alerts.add(alert);
        return alert;
    }

    private Part requirePart(int partId) {
        Part part = state().findPart(partId);
        if (part == null) {
            throw new IllegalArgumentException("El repuesto seleccionado ya no existe.");
        }
        return part;
    }

    private void rejectDuplicatedName(String name, int ignoredId) {
        for (Part other : state().parts) {
            if (other.getPartId() != ignoredId && TextNormalizer.sameName(other.getName(), name)) {
                throw new IllegalArgumentException("Ya existe un repuesto llamado " + name + ".");
            }
        }
    }
}
