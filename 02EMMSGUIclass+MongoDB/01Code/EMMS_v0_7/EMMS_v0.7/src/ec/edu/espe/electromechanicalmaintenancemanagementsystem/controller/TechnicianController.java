package ec.edu.espe.electromechanicalmaintenancemanagementsystem.controller;

import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.*;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.utils.ClientValidator;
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
        Technician technician = state().findTechnician(technicianId);
        if (technician == null) {
            throw new IllegalArgumentException("El técnico seleccionado ya no existe.");
        }
        ClientValidator.validateName(name);
        requireText(expertise, "Especialidad");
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
        Technician technician = state().findTechnician(technicianId);
        if (technician == null) {
            throw new IllegalArgumentException("El técnico seleccionado ya no existe.");
        }
        if (!state().findOrdersByTechnician(technicianId).isEmpty()) {
            throw new IllegalArgumentException("No se puede eliminar: el técnico tiene órdenes registradas en su historial.");
        }
        persist(() -> store().deleteTechnician(technicianId));
        state().technicians.remove(technician);
    }
}
