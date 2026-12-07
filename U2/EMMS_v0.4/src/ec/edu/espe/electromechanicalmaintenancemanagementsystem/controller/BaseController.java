package ec.edu.espe.electromechanicalmaintenancemanagementsystem.controller;

import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.DataAccessException;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.MongoDataStore;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.Permission;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.SystemState;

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

    protected static String requireText(String value, String field) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException("El campo \"" + field + "\" es obligatorio.");
        }
        return value.trim();
    }
}
