package ec.edu.espe.electromechanicalmaintenancemanagementsystem.model;

/** Usuario que puede iniciar sesión. Nunca guarda la contraseña: solo su salt y su hash. */
public class AppUser {
    private final String username;
    private final String salt;
    private final String passwordHash;
    private final String role;

    public AppUser(String username, String salt, String passwordHash, String role) {
        this.username = username;
        this.salt = salt;
        this.passwordHash = passwordHash;
        this.role = role;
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
}
