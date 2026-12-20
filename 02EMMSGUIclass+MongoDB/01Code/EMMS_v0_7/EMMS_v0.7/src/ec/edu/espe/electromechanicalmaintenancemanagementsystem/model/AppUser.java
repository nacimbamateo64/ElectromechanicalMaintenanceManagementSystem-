package ec.edu.espe.electromechanicalmaintenancemanagementsystem.model;

/** Usuario que puede iniciar sesión. Nunca guarda la contraseña: solo su salt y su hash. */
public class AppUser {
    private final String username;
    private final String salt;
    private final String passwordHash;
    private final String role;
    private String fullName = "";
    private boolean active = true;
    private int technicianId;

    public AppUser(String username, String salt, String passwordHash, String role) {
        this.username = username;
        this.salt = salt;
        this.passwordHash = passwordHash;
        this.role = role;
    }

    public AppUser(String username, String salt, String passwordHash, String role,
            String fullName, boolean active, int technicianId) {
        this(username, salt, passwordHash, role);
        this.fullName = fullName == null ? "" : fullName;
        this.active = active;
        this.technicianId = technicianId;
    }

    public String getUsername() {
        return username;
    }

    public String getSalt() {
        return salt;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public String getRole() {
        return role;
    }

    public Role getRoleType() {
        return Role.fromValue(role);
    }

    public boolean hasPermission(Permission permission) {
        return active && getRoleType().allows(permission);
    }

    public String getFullName() {
        return fullName;
    }

    /** Name shown in the interface and printed as "responsible user" in the PDFs. */
    public String getDisplayName() {
        return fullName == null || fullName.isBlank() ? username : fullName;
    }

    public boolean isActive() {
        return active;
    }

    /** ID of the Technician record linked to this user (0 = none). */
    public int getTechnicianId() {
        return technicianId;
    }

    /** Copy of this user with another password hash (used when the password is changed). */
    public AppUser withPassword(String newSalt, String newHash) {
        return new AppUser(username, newSalt, newHash, role, fullName, active, technicianId);
    }
}
