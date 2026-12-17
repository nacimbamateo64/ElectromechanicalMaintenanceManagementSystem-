package ec.edu.espe.electromechanicalmaintenancemanagementsystem.controller;

import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.Permission;

/** Thrown by a controller when the logged user's role does not allow the operation. */
public class PermissionDeniedException extends RuntimeException {

    public PermissionDeniedException(Permission permission) {
        super("Permisos insuficientes: su rol no permite \"" + permission.getDescription().toLowerCase() + "\".");
    }

    public PermissionDeniedException(String message) {
        super(message);
    }
}
