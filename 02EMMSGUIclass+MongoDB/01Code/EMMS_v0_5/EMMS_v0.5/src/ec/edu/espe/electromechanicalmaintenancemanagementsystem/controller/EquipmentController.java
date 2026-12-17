package ec.edu.espe.electromechanicalmaintenancemanagementsystem.controller;

import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.*;
import java.util.ArrayList;
import java.util.List;

/** CRUD of electromechanical equipment. Each equipment belongs to exactly one client. */
public class EquipmentController extends BaseController {
    public static final String[] STATUSES = {"Operativo", "En mantenimiento", "Fuera de servicio"};

    public EquipmentController(AppContext context) {
        super(context);
    }

    public List<Equipment> getAll() {
        require(Permission.VIEW_EQUIPMENT);
        return new ArrayList<>(state().equipments);
    }

    public List<Equipment> find(String term) {
        require(Permission.VIEW_EQUIPMENT);
        if (term == null || term.isBlank()) {
            return getAll();
        }
        return Searchable.filter(state().equipments, term.trim());
    }

    /** Equipment registered for a client (used by the work order form). */
    public List<Equipment> getEquipmentOf(int clientId) {
        Client client = state().findClient(clientId);
        List<Equipment> result = new ArrayList<>();
        if (client != null) {
            for (Equipment equipment : client.getEquipmentList()) {
                result.add(equipment);
            }
        }
        return result;
    }

    public Client findOwner(int equipmentId) {
        return state().findOwnerOf(equipmentId);
    }

    public Equipment create(String name, String serialNumber, String location, String status, int ownerClientId) {
        require(Permission.MANAGE_EQUIPMENT);
        Client owner = validate(name, serialNumber, location, ownerClientId, -1);
        Equipment equipment = new Equipment(state().nextEquipmentId(), name.trim(), serialNumber.trim(),
                location.trim(), status == null ? STATUSES[0] : status);
        QrCode qrCode = equipment.createQrCode();
        state().equipments.add(equipment);
        state().qrCodes.add(qrCode);
        owner.addEquipment(equipment);
        persist(() -> {
            store().saveEquipment(equipment);
            store().saveQrCode(qrCode);
            store().saveClient(owner);
        });
        return equipment;
    }

    public Equipment update(int equipmentId, String name, String serialNumber, String location, String status,
            int ownerClientId) {
        require(Permission.MANAGE_EQUIPMENT);
        Equipment equipment = state().findEquipment(equipmentId);
        if (equipment == null) {
            throw new IllegalArgumentException("El equipo seleccionado ya no existe.");
        }
        Client newOwner = validate(name, serialNumber, location, ownerClientId, equipmentId);
        Client oldOwner = state().findOwnerOf(equipmentId);
        if (oldOwner != null && oldOwner != newOwner && equipment.hasOpenWorkOrders()) {
            throw new IllegalArgumentException("No se puede cambiar el propietario: el equipo tiene órdenes abiertas.");
        }
        equipment.setName(name.trim());
        equipment.setSerialNumber(serialNumber.trim());
        equipment.setLocation(location.trim());
        equipment.updateStatus(status);
        if (oldOwner != newOwner) {
            if (oldOwner != null) {
                oldOwner.removeEquipment(equipmentId);
            }
            newOwner.addEquipment(equipment);
        }
        persist(() -> {
            store().saveEquipment(equipment);
            store().saveClient(newOwner);
            if (oldOwner != null && oldOwner != newOwner) {
                store().saveClient(oldOwner);
            }
        });
        return equipment;
    }

    public void delete(int equipmentId) {
        require(Permission.DELETE_RECORDS);
        Equipment equipment = state().findEquipment(equipmentId);
        if (equipment == null) {
            throw new IllegalArgumentException("El equipo seleccionado ya no existe.");
        }
        if (!state().findOrdersByEquipment(equipmentId).isEmpty() || equipment.countWorkOrders() > 0) {
            throw new IllegalArgumentException("No se puede eliminar: el equipo tiene órdenes de trabajo registradas.");
        }
        if (!equipment.getMaintenanceSchedules().isEmpty()) {
            throw new IllegalArgumentException("No se puede eliminar: el equipo tiene mantenimientos programados.");
        }
        Client owner = state().findOwnerOf(equipmentId);
        persist(() -> {
            store().deleteEquipment(equipmentId);
            if (owner != null) {
                owner.removeEquipment(equipmentId);
                store().saveClient(owner);
            }
        });
        state().equipments.remove(equipment);
    }

    private Client validate(String name, String serialNumber, String location, int ownerClientId, int ignoredId) {
        requireText(name, "Nombre del equipo");
        requireText(serialNumber, "Número de serie");
        requireText(location, "Ubicación");
        Client owner = state().findClient(ownerClientId);
        if (owner == null) {
            throw new IllegalArgumentException("Seleccione el cliente propietario del equipo.");
        }
        for (Equipment other : state().equipments) {
            if (other.getEquipmentId() != ignoredId && serialNumber.trim().equalsIgnoreCase(other.getSerialNumber())) {
                throw new IllegalArgumentException("Ya existe un equipo con el número de serie " + serialNumber.trim() + ".");
            }
        }
        return owner;
    }
}
