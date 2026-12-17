package ec.edu.espe.electromechanicalmaintenancemanagementsystem.controller;

import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.AppUser;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.MongoDataStore;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.Permission;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.SystemState;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.UserStore;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Session of the logged user: data loaded from MongoDB Atlas, the store used to save it and
 * the user whose role decides what can be done. Every controller receives this object.
 */
public class AppContext {
    private volatile SystemState state;
    private final MongoDataStore store;
    private final UserStore userStore;
    private final AppUser currentUser;
    private final List<Runnable> dataListeners = new CopyOnWriteArrayList<>();

    public AppContext(SystemState state, MongoDataStore store, UserStore userStore, AppUser currentUser) {
        if (currentUser == null) {
            throw new IllegalArgumentException("Se requiere un usuario autenticado.");
        }
        this.state = state == null ? new SystemState() : state;
        BillingCalculator.refreshAll(this.state);
        this.store = store;
        this.userStore = userStore;
        this.currentUser = currentUser;
    }

    public SystemState getState() {
        return state;
    }

    public MongoDataStore getStore() {
        return store;
    }

    public UserStore getUserStore() {
        return userStore;
    }

    public AppUser getCurrentUser() {
        return currentUser;
    }

    public boolean can(Permission permission) {
        return currentUser.hasPermission(permission);
    }

    /** Throws PermissionDeniedException when the role of the user does not include the permission. */
    public void require(Permission permission) {
        if (!can(permission)) {
            throw new PermissionDeniedException(permission);
        }
    }

    /** Accepts the operation if the user has at least one of the permissions. */
    public void requireAny(Permission... permissions) {
        for (Permission permission : permissions) {
            if (can(permission)) {
                return;
            }
        }
        throw new PermissionDeniedException(permissions[0]);
    }

    /** Reads every collection again from MongoDB Atlas (network call: use it outside the EDT). */
    public synchronized SystemState reload() {
        SystemState fresh = store.load();
        BillingCalculator.refreshAll(fresh);
        state = fresh;
        return state;
    }

    public void addDataListener(Runnable listener) {
        dataListeners.add(listener);
    }

    /** Tells the open screens (dashboard, tables) that the data changed. */
    public void fireDataChanged() {
        for (Runnable listener : dataListeners) {
            listener.run();
        }
    }
}
