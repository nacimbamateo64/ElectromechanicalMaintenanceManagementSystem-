package ec.edu.espe.electromechanicalmaintenancemanagementsystem.model;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.bson.Document;

/**
 * Users of the system, stored ONLY in the MongoDB Atlas collection "users".
 * When the collection is empty (first run against a new database) the initial administrator
 * is created directly in MongoDB. Passwords are NEVER stored: only salt + PBKDF2 hash.
 */
public class UserStore {
    public static final String USERS_COLLECTION = "users";
    public static final String DEFAULT_USER = "admin";
    public static final String DEFAULT_PASSWORD = "Admin123*";

    private final MongoRepository repository;

    /** Store backed by the "users" collection of maintenance_db. */
    public UserStore() {
        this(new MongoRepository(USERS_COLLECTION));
    }

    /** Store backed by the given repository (the unit tests pass an in-memory repository). */
    public UserStore(MongoRepository repository) {
        this.repository = repository;
    }

    /**
     * Every user of the collection. If the collection is empty, the initial administrator
     * (admin / Admin123*) is inserted in MongoDB first, so the system can always be opened.
     */
    public List<AppUser> loadAll() {
        List<AppUser> users = new ArrayList<>();
        for (Document document : repository.findAll()) {
            users.add(fromMap(document));
        }
        if (users.isEmpty()) {
            AppUser admin = createDefaultAdmin();
            saveToMongo(admin, 1);
            users.add(admin);
        }
        return users;
    }

    /** Creates the initial administrator if the collection is empty. Returns true if it was created. */
    public boolean ensureInitialAdministrator() {
        if (repository.count() > 0) {
            return false;
        }
        loadAll();
        return true;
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
        saveToMongo(user, mongoIdOf(user.getUsername()));
    }

    public void deleteUser(String username) {
        Integer id = findMongoId(username);
        if (id == null) {
            throw new IllegalArgumentException("El usuario " + username + " no existe.");
        }
        repository.delete(id);
    }

    private void saveToMongo(AppUser user, int id) {
        repository.save(id, new Document(toMap(user)));
    }

    /** Keeps the _id already used by this username, or the next free number. */
    private int mongoIdOf(String username) {
        Integer existing = findMongoId(username);
        if (existing != null) {
            return existing;
        }
        int max = 0;
        for (Document document : repository.findAll()) {
            max = Math.max(max, MongoValues.integer(document, "_id", 0));
        }
        return max + 1;
    }

    private Integer findMongoId(String username) {
        if (username == null) {
            return null;
        }
        for (Document document : repository.findAll()) {
            if (MongoValues.string(document, "username").equalsIgnoreCase(username.trim())) {
                return MongoValues.integer(document, "_id", 0);
            }
        }
        return null;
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

    private static AppUser createDefaultAdmin() {
        String salt = PasswordHasher.generateSalt();
        String hash = PasswordHasher.hash(DEFAULT_PASSWORD.toCharArray(), salt);
        return new AppUser(DEFAULT_USER, salt, hash, Role.ADMINISTRATOR.getCode(), "Administrador del sistema", true, 0);
    }
}
