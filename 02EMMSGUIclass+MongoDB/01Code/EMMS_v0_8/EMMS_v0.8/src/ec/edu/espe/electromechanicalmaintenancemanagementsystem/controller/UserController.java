package ec.edu.espe.electromechanicalmaintenancemanagementsystem.controller;

import ec.edu.espe.electromechanicalmaintenancemanagementsystem.utils.InputValidator;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.*;
import java.util.List;


/** Users, roles and passwords (only for administrators). Passwords are stored as PBKDF2 hashes. */
public class UserController extends BaseController {

    public UserController(AppContext context) {
        super(context);
    }

    public List<AppUser> getAll() {
        require(Permission.MANAGE_USERS);
        return context.getUserStore().loadAll();
    }

    public AppUser create(String username, String fullName, Role role, char[] password, int technicianId) {
        require(Permission.MANAGE_USERS);
        String name = InputValidator.validateUsername(username);
        if (findUser(name) != null) {
            throw new IllegalArgumentException("El usuario " + name + " ya existe.");
        }
        validateTechnicianLink(role, technicianId);
        String salt = PasswordHasher.generateSalt();
        String hash = PasswordHasher.hash(validatePassword(password), salt);
        java.util.Arrays.fill(password, '\0');
        AppUser user = new AppUser(name, salt, hash, role.getCode(), requireText(fullName, "Nombre completo"), true,
                role == Role.TECHNICIAN ? technicianId : 0);
        context.getUserStore().saveUser(user);
        return user;
    }

    public AppUser update(String username, String fullName, Role role, boolean active, int technicianId) {
        require(Permission.MANAGE_USERS);
        AppUser current = requireUser(username);
        validateTechnicianLink(role, technicianId);
        if (isSelf(username) && (!active || role != Role.ADMINISTRATOR)) {
            throw new IllegalArgumentException("No puede desactivar ni quitar el rol de administrador a su propio usuario.");
        }
        if (current.getRoleType() == Role.ADMINISTRATOR && (role != Role.ADMINISTRATOR || !active)) {
            requireAnotherActiveAdmin(username);
        }
        AppUser updated = new AppUser(current.getUsername(), current.getSalt(), current.getPasswordHash(), role.getCode(),
                requireText(fullName, "Nombre completo"), active, role == Role.TECHNICIAN ? technicianId : 0);
        context.getUserStore().saveUser(updated);
        return updated;
    }

    public void resetPassword(String username, char[] newPassword) {
        require(Permission.MANAGE_USERS);
        AppUser current = requireUser(username);
        String salt = PasswordHasher.generateSalt();
        String hash = PasswordHasher.hash(validatePassword(newPassword), salt);
        java.util.Arrays.fill(newPassword, '\0');
        context.getUserStore().saveUser(current.withPassword(salt, hash));
    }

    public void delete(String username) {
        require(Permission.MANAGE_USERS);
        AppUser user = requireUser(username);
        if (isSelf(username)) {
            throw new IllegalArgumentException("No puede eliminar su propio usuario.");
        }
        if (user.getRoleType() == Role.ADMINISTRATOR) {
            requireAnotherActiveAdmin(username);
        }
        context.getUserStore().deleteUser(user.getUsername());
    }

    /** Minimum: 8 characters with letters and numbers. */
    public static char[] validatePassword(char[] password) {
        return InputValidator.validatePasswordStrength(password);
    }

    private void validateTechnicianLink(Role role, int technicianId) {
        if (role == Role.TECHNICIAN && state().findTechnician(technicianId) == null) {
            throw new IllegalArgumentException("Un usuario con rol Técnico debe vincularse a un técnico registrado.");
        }
    }

    private void requireAnotherActiveAdmin(String username) {
        for (AppUser user : context.getUserStore().loadAll()) {
            if (!user.getUsername().equalsIgnoreCase(username) && user.isActive()
                    && user.getRoleType() == Role.ADMINISTRATOR) {
                return;
            }
        }
        throw new IllegalArgumentException("Debe existir al menos otro administrador activo.");
    }

    private boolean isSelf(String username) {
        AppUser current = context.getCurrentUser();
        return current != null && current.getUsername().equalsIgnoreCase(username);
    }

    private AppUser requireUser(String username) {
        return requireFound(findUser(username), "El usuario " + username + " no existe.");
    }

    private AppUser findUser(String username) {
        for (AppUser user : context.getUserStore().loadAll()) {
            if (user.getUsername().equalsIgnoreCase(username)) {
                return user;
            }
        }
        return null;
    }
}
