package ec.edu.espe.electromechanicalmaintenancemanagementsystem.controller;

import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.*;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;


/** Read-only maintenance history (closed orders keep their history). */
public class HistoryController extends BaseController {

    public HistoryController(AppContext context) {
        super(context);
    }

    public List<MaintenanceHistory> getAll() {
        require(Permission.VIEW_HISTORY);
        List<MaintenanceHistory> histories = new ArrayList<>(state().histories);
        histories.sort((a, b) -> b.getMaintenanceDate().compareTo(a.getMaintenanceDate()));
        return histories;
    }

    /** Equipment of the history: stored ID or, for older records, the equipment that lists it. */
    public String equipmentNameOf(MaintenanceHistory history) {
        Equipment equipment = state().findEquipment(history.getEquipmentId());
        if (equipment == null) {
            for (Equipment candidate : state().equipments) {
                if (candidate.getMaintenanceHistories().contains(history)) {
                    equipment = candidate;
                }
            }
        }
        return equipment == null ? "-" : equipment.getName();
    }

    public String technicianNameOf(MaintenanceHistory history) {
        if (!history.getTechnicianName().isEmpty()) {
            return history.getTechnicianName();
        }
        for (Technician technician : state().technicians) {
            if (technician.getReviewedHistories().contains(history)) {
                return technician.getName();
            }
        }
        return "-";
    }
}
