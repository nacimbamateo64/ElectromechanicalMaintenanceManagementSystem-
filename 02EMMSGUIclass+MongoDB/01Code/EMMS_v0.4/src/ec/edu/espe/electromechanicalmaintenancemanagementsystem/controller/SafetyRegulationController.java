package ec.edu.espe.electromechanicalmaintenancemanagementsystem.controller;

import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.*;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;


/** Safety regulations that technicians must follow (lockout/tagout, PPE...). */
public class SafetyRegulationController extends BaseController {
    public static final String[] RISK_LEVELS = {"Low", "Medium", "High"};

    public SafetyRegulationController(AppContext context) {
        super(context);
    }

    public List<SafetyRegulation> getAll() {
        return new ArrayList<>(state().regulations);
    }

    public SafetyRegulation create(String title, String description, String riskLevel) {
        require(Permission.MANAGE_SAFETY);
        SafetyRegulation regulation = new SafetyRegulation(state().nextRegulationId(), requireText(title, "Título"),
                requireText(description, "Descripción"), riskLevel);
        state().regulations.add(regulation);
        persist(() -> store().saveRegulation(regulation));
        return regulation;
    }

    public SafetyRegulation update(int regulationId, String title, String description, String riskLevel) {
        require(Permission.MANAGE_SAFETY);
        SafetyRegulation regulation = requireRegulation(regulationId);
        regulation.setTitle(requireText(title, "Título"));
        regulation.setDescription(requireText(description, "Descripción"));
        regulation.setRiskLevel(riskLevel);
        persist(() -> store().saveRegulation(regulation));
        return regulation;
    }

    public void delete(int regulationId) {
        require(Permission.DELETE_RECORDS);
        SafetyRegulation regulation = requireRegulation(regulationId);
        for (WorkOrder order : state().orders) {
            for (MaintenanceTask task : order.getTasks()) {
                if (task.getRegulations().contains(regulation)) {
                    throw new IllegalArgumentException("No se puede eliminar: la norma está vinculada a tareas de mantenimiento.");
                }
            }
        }
        persist(() -> store().deleteRegulation(regulationId));
        state().regulations.remove(regulation);
    }

    public static String describeRisk(String risk) {
        if ("High".equalsIgnoreCase(risk)) {
            return "Alto";
        }
        return "Low".equalsIgnoreCase(risk) ? "Bajo" : "Medio";
    }

    private SafetyRegulation requireRegulation(int regulationId) {
        SafetyRegulation regulation = state().findRegulation(regulationId);
        if (regulation == null) {
            throw new IllegalArgumentException("La norma seleccionada ya no existe.");
        }
        return regulation;
    }
}
