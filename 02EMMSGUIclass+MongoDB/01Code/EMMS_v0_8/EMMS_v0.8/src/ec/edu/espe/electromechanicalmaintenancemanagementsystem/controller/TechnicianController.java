package ec.edu.espe.electromechanicalmaintenancemanagementsystem.controller;

import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.*;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.utils.ClientValidator;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.utils.TextNormalizer;
import java.util.ArrayList;
import java.util.List;

/** CRUD of technicians. Availability changes automatically with the work orders. */
public class TechnicianController extends BaseController {

    public TechnicianController(AppContext context) {
        super(context);
    }

    public List<Technician> getAll() {
        context.requireAny(Permission.VIEW_TECHNICIANS, Permission.CREATE_ORDERS, Permission.MANAGE_TECHNICIANS);
        return new ArrayList<>(state().technicians);
    }

    public List<Technician> find(String term) {
        if (term == null || term.isBlank()) {
            return getAll();
        }
        context.requireAny(Permission.VIEW_TECHNICIANS, Permission.MANAGE_TECHNICIANS);
        return Searchable.filter(state().technicians, term.trim());
    }

    public List<Technician> getAvailable() {
        context.requireAny(Permission.VIEW_TECHNICIANS, Permission.CREATE_ORDERS, Permission.MANAGE_TECHNICIANS);
        return state().findAvailableTechnicians();
    }

    public int countOpenOrders(int technicianId) {
        int open = 0;
        for (WorkOrder order : state().findOrdersByTechnician(technicianId)) {
            if (order.canBeModified()) {
                open++;
            }
        }
        return open;
    }

    public Technician create(String name, String expertise, boolean available) {
        require(Permission.MANAGE_TECHNICIANS);
        ClientValidator.validateName(name);
        requireText(expertise, "Especialidad");
        rejectDuplicatedName(name, -1);
        Technician technician = new Technician(state().nextTechnicianId(), name.trim(), expertise.trim(), available);
        state().technicians.add(technician);
        try {
            persist(() -> store().saveTechnician(technician));
        } catch (RuntimeException exception) {
            state().technicians.remove(technician);
            throw exception;
        }
        return technician;
    }

    public Technician update(int technicianId, String name, String expertise, boolean available) {
        require(Permission.MANAGE_TECHNICIANS);
        Technician technician = requireTechnician(technicianId);
        ClientValidator.validateName(name);
        requireText(expertise, "Especialidad");
        rejectDuplicatedName(name, technicianId);
        if (available && countOpenOrders(technicianId) > 0) {
            throw new IllegalArgumentException("El técnico tiene una orden abierta; quedará disponible al finalizarla.");
        }
        technician.setName(name.trim());
        technician.setExpertise(expertise.trim());
        technician.setAvailabilityStatus(available);
        persist(() -> store().saveTechnician(technician));
        return technician;
    }

    public void delete(int technicianId) {
        require(Permission.DELETE_RECORDS);
        Technician technician = requireTechnician(technicianId);
        if (!state().findOrdersByTechnician(technicianId).isEmpty()) {
            throw new IllegalArgumentException("No se puede eliminar: el técnico tiene órdenes registradas en su historial.");
        }
        persist(() -> store().deleteTechnician(technicianId));
        state().technicians.remove(technician);
    }

    private Technician requireTechnician(int technicianId) {
        return requireFound(state().findTechnician(technicianId), "El técnico seleccionado ya no existe.");
    }

    private void rejectDuplicatedName(String name, int ignoredId) {
        for (Technician other : state().technicians) {
            if (other.getTechnicianId() != ignoredId && TextNormalizer.sameName(other.getName(), name)) {
                throw new IllegalArgumentException("Ya existe un técnico llamado " + other.getName() + ".");
            }
        }
    }
}
