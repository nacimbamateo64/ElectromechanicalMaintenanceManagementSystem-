package ec.edu.espe.electromechanicalmaintenancemanagementsystem.controller;

import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.*;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import java.time.LocalDate;

/** Alerts of the system (orders, emergencies, low stock) and their attention. */
public class AlertController extends BaseController {

    public AlertController(AppContext context) {
        super(context);
    }

    public List<Alert> getAll() {
        List<Alert> alerts = new ArrayList<>(state().alerts);
        alerts.sort((a, b) -> Integer.compare(b.getAlertId(), a.getAlertId()));
        return alerts;
    }

    public List<Alert> getPending() {
        List<Alert> pending = new ArrayList<>();
        for (Alert alert : getAll()) {
            if (alert.isPending()) {
                pending.add(alert);
            }
        }
        return pending;
    }

    public void resolve(int alertId) {
        require(Permission.MANAGE_ALERTS);
        Alert alert = state().findAlert(alertId);
        if (alert == null) {
            throw new IllegalArgumentException("La alerta seleccionada no existe.");
        }
        if (!alert.isPending()) {
            throw new IllegalArgumentException("La alerta ya fue atendida.");
        }
        alert.resolve();
        alert.setResolvedBy(context.getCurrentUser().getDisplayName());
        persist(() -> store().saveAlert(alert, orderIdOf(alert)));
    }

    public Alert create(String message, String severity) {
        require(Permission.MANAGE_ALERTS);
        Alert alert = new Alert(state().nextAlertId(), requireText(message, "Mensaje"), severity, false);
        alert.setCreatedDate(LocalDate.now().toString());
        alert.setSource("Manual - " + context.getCurrentUser().getDisplayName());
        state().alerts.add(alert);
        persist(() -> store().saveAlert(alert, 0));
        return alert;
    }

    private int orderIdOf(Alert alert) {
        for (WorkOrder order : state().orders) {
            if (order.getAlerts().contains(alert)) {
                return order.getWorkOrderId();
            }
        }
        return 0;
    }
}
