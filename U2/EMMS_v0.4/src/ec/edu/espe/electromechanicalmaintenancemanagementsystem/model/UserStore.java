package ec.edu.espe.electromechanicalmaintenancemanagementsystem.model;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.bson.Document;

/**
 * Users of the system. MongoDB Atlas (collection "users") is the main store; data/users.json
 * is kept as a backup copy of the hashes so the existing Login keeps working if Atlas is
 * not reachable. Passwords are NEVER stored: only salt + PBKDF2 hash.
 */
public class UserStore {
    public static final String USERS_FILE = "users.json";
    public static final String USERS_COLLECTION = "users";
    public static final String DEFAULT_USER = "admin";
    public static final String DEFAULT_PASSWORD = "Admin123*";

    private final JsonFileManager file;
    private final boolean useMongo;
    private final MongoRepository repository = new MongoRepository(USERS_COLLECTION);
    private boolean lastLoadFromMongo;

    public UserStore(Path directory) {
        this(directory, MongoConnection.isConfigured());
    }

    /** useMongo = false keeps the original JSON-only behaviour (used by the unit tests). */
    public UserStore(Path directory, boolean useMongo) {
        this.file = new JsonFileManager(directory.resolve(USERS_FILE));
        this.useMongo = useMongo;
    }

    public List<AppUser> loadAll() {
        List<AppUser> users = null;
        if (useMongo) {
            try {
                users = loadFromMongo();
                lastLoadFromMongo = true;
            } catch (DataAccessException exception) {
                lastLoadFromMongo = false;
                System.err.println("Usuarios leídos desde el respaldo local: " + exception.getMessage());
            }
        }
        if (users == null) {
            users = loadFromJson();
        }
        if (users.isEmpty()) {
            users.add(createDefaultAdmin());
            saveAll(users);
        }
        return users;
    }

    /** True when the last loadAll() read the users from MongoDB Atlas. */
    public boolean isUsingMongo() {
        return lastLoadFromMongo;
    }

    private List<AppUser> loadFromMongo() {
        List<AppUser> users = new ArrayList<>();
        for (Document document : repository.findAll()) {
            users.add(fromMap(document));
        }
        if (users.isEmpty()) {
            // First run against Atlas: migrate the users of the JSON file (hashes only).
            List<AppUser> local = loadFromJson();
            for (AppUser user : local) {
                saveToMongo(user, users.size() + 1);
                users.add(user);
            }
        }
        return users;
    }

    private List<AppUser> loadFromJson() {
        List<AppUser> users = new ArrayList<>();
        for (Map<String, Object> row : file.readObjects()) {
            users.add(fromMap(row));
        }
        return users;
    }

    public Optional<AppUser> findByUsername(String username) {
        if (username == null) {
            return Optional.empty();
        }
        for (AppUser user : loadAll()) {
            if (user.getUsername().equalsIgnoreCase(username.trim()) && user.isActive()) {
                return Optional.of(user);
            }
        }
        return Optional.empty();
    }

    /** Inserts or replaces one user (same username = same user). */
    public void saveUser(AppUser user) {
        List<AppUser> users = new ArrayList<>(useMongo ? loadFromMongo() : loadFromJson());
        int position = indexOf(users, user.getUsername());
        if (position >= 0) {
            users.set(position, user);
        } else {
            users.add(user);
        }
        if (useMongo) {
            saveToMongo(user, mongoIdOf(user.getUsername(), users));
        }
        writeJson(users);
    }

    public void deleteUser(String username) {
        List<AppUser> users = new ArrayList<>(useMongo ? loadFromMongo() : loadFromJson());
        int position = indexOf(users, username);
        if (position < 0) {
            throw new IllegalArgumentException("El usuario " + username + " no existe.");
        }
        if (useMongo) {
            Integer id = findMongoId(username);
            if (id != null) {
                repository.delete(id);
            }
        }
        users.remove(position);
        writeJson(users);
    }

    public void saveAll(List<AppUser> users) {
        if (useMongo) {
            try {
                for (int i = 0; i < users.size(); i++) {
                    saveToMongo(users.get(i), mongoIdOf(users.get(i).getUsername(), users));
                }
            } catch (DataAccessException exception) {
                System.err.println("No se pudo guardar usuarios en MongoDB: " + exception.getMessage());
            }
        }
        writeJson(users);
    }

    private void writeJson(List<AppUser> users) {
        List<Map<String, Object>> rows = new ArrayList<>();
        for (AppUser user : users) {
            rows.add(toMap(user));
        }
        file.writeObjects(rows);
    }

    private void saveToMongo(AppUser user, int id) {
        repository.save(id, new Document(toMap(user)));
    }

    /** Keeps the _id already used by this username in Atlas, or the next free number. */
    private int mongoIdOf(String username, List<AppUser> users) {
        Integer existing = findMongoId(username);
        if (existing != null) {
            return existing;
        }
        int max = 0;
        for (Document document : repository.findAll()) {
            max = Math.max(max, MongoValues.integer(document, "_id", 0));
        }
        return Math.max(max + 1, 1);
    }

    private Integer findMongoId(String username) {
        for (Document document : repository.findAll()) {
            if (MongoValues.string(document, "username").equalsIgnoreCase(username)) {
                return MongoValues.integer(document, "_id", 0);
            }
        }
        return null;
    }

    private static int indexOf(List<AppUser> users, String username) {
        for (int i = 0; i < users.size(); i++) {
            if (users.get(i).getUsername().equalsIgnoreCase(username)) {
                return i;
            }
        }
        return -1;
    }

    private static AppUser fromMap(Map<String, Object> row) {
        return new AppUser(MongoValues.string(row, "username"), MongoValues.string(row, "salt"),
                MongoValues.string(row, "passwordHash"), MongoValues.string(row, "role"),
                MongoValues.string(row, "fullName"), MongoValues.bool(row, "active", true),
                MongoValues.integer(row, "technicianId", 0));
    }

    private static Map<String, Object> toMap(AppUser user) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("username", user.getUsername());
        row.put("salt", user.getSalt());
        row.put("passwordHash", user.getPasswordHash());
        row.put("role", user.getRole());
        row.put("fullName", user.getFullName());
        row.put("active", user.isActive());
        row.put("technicianId", user.getTechnicianId());
        return row;
    }

    private AppUser createDefaultAdmin() {
        String salt = PasswordHasher.generateSalt();
        String hash = PasswordHasher.hash(DEFAULT_PASSWORD.toCharArray(), salt);
        return new AppUser(DEFAULT_USER, salt, hash, Role.ADMINISTRATOR.getCode(), "Administrador del sistema", true, 0);
    }
}
