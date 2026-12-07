package ec.edu.espe.electromechanicalmaintenancemanagementsystem.model;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Lee y escribe data/users.json. Si el archivo no existe, crea el usuario administrador inicial. */
public class UserStore {
    public static final String USERS_FILE = "users.json";
    public static final String DEFAULT_USER = "admin";
    public static final String DEFAULT_PASSWORD = "Admin123*";

    private final JsonFileManager file;

    public UserStore(Path directory) {
        this.file = new JsonFileManager(directory.resolve(USERS_FILE));
    }

    public List<AppUser> loadAll() {
        List<AppUser> users = new ArrayList<>();
        for (Map<String, Object> row : file.readObjects()) {
            users.add(new AppUser(Json.string(row, "username"), Json.string(row, "salt"),
                    Json.string(row, "passwordHash"), Json.string(row, "role")));
        }
        if (users.isEmpty()) {
            users.add(createDefaultAdmin());
            saveAll(users);
        }
        return users;
    }

    public Optional<AppUser> findByUsername(String username) {
        if (username == null) {
            return Optional.empty();
        }
        for (AppUser user : loadAll()) {
            if (user.getUsername().equalsIgnoreCase(username.trim())) {
                return Optional.of(user);
            }
        }
        return Optional.empty();
    }

    public void saveAll(List<AppUser> users) {
        List<Map<String, Object>> rows = new ArrayList<>();
        for (AppUser user : users) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("username", user.getUsername());
            row.put("salt", user.getSalt());
            row.put("passwordHash", user.getPasswordHash());
            row.put("role", user.getRole());
            rows.add(row);
        }
        file.writeObjects(rows);
    }

    private AppUser createDefaultAdmin() {
        String salt = PasswordHasher.generateSalt();
        String hash = PasswordHasher.hash(DEFAULT_PASSWORD.toCharArray(), salt);
        return new AppUser(DEFAULT_USER, salt, hash, "Administrator");
    }
}
