package ec.edu.espe.electromechanicalmaintenancemanagementsystem.controller;

import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.DataAccessException;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.MongoDataStore;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.Permission;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.SystemState;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.WorkOrder;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.utils.InputValidator;

/** Common code of the controllers: access to the session, permissions and safe persistence. */
public abstract class BaseController {
    protected final AppContext context;

    protected BaseController(AppContext context) {
        this.context = context;
    }

    protected SystemState state() {
        return context.getState();
    }

    protected MongoDataStore store() {
        return context.getStore();
    }

    protected void require(Permission permission) {
        context.require(permission);
    }

    /**
     * Runs the MongoDB writes of an operation. If Atlas fails, the data in memory is read again
     * from the database so the screen never shows something that was not really saved,
     * and the error is passed to the view.
     */
    protected void persist(Runnable writes) {
        try {
            writes.run();
        } catch (DataAccessException exception) {
            try {
                context.reload();
            } catch (DataAccessException reloadFailure) {
                exception.addSuppressed(reloadFailure);
            }
            throw exception;
        }
    }

    /**
     * Recalculates the totals of the order with BillingCalculator and saves it. Every controller
     * uses this method, so the totals stored in MongoDB always follow the business rules.
     */
    protected void saveOrder(WorkOrder order) {
        BillingCalculator.refresh(order);
        store().saveWorkOrder(order);
    }

    /** Same as saveOrder, including the tasks and alerts of the order. */
    protected void saveOrderWithChildren(WorkOrder order) {
        BillingCalculator.refresh(order);
        store().saveWorkOrderWithChildren(order);
    }

    /** Returns the record or throws the "no longer exists" message (avoids repeating the null check). */
    protected static <T> T requireFound(T record, String message) {
        if (record == null) {
            throw new IllegalArgumentException(message);
        }
        return record;
    }

    protected static String requireText(String value, String field) {
        return InputValidator.requireText(value, "El campo \"" + field + "\"");
    }
}
