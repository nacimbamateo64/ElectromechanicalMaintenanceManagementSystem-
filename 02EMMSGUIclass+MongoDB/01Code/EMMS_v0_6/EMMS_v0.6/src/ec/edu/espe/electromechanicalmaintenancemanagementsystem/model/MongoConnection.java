package ec.edu.espe.electromechanicalmaintenancemanagementsystem.model;

import com.mongodb.ConnectionString;
import com.mongodb.MongoClientSettings;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoDatabase;
import java.util.concurrent.TimeUnit;
import org.bson.Document;

/**
 * Single shared connection to MongoDB Atlas (one MongoClient for the whole app).
 * The connection string is NEVER written in the source code: ConnectionSettings reads it from
 * the -Demms.mongodb.uri JVM option, the MONGODB_URI environment variable or the user's
 * ~/.emms/config.properties file (created by the first-run dialog).
 */
public final class MongoConnection {
    public static final String DATABASE_NAME = "maintenance_db";
    public static final String ENVIRONMENT_VARIABLE = ConnectionSettings.ENVIRONMENT_VARIABLE;
    public static final String SYSTEM_PROPERTY = ConnectionSettings.SYSTEM_PROPERTY;
    private static final int TIMEOUT_SECONDS = 8;

    private static MongoClient client;
    private static boolean shutdownHookInstalled;

    private MongoConnection() {
    }

    /** Connection string from the configured sources, or null when it was not configured. */
    public static String readConfiguredUri() {
        return ConnectionSettings.resolveUri();
    }

    public static boolean isConfigured() {
        return readConfiguredUri() != null;
    }

    public static synchronized MongoDatabase getDatabase() {
        if (client == null) {
            String uri = readConfiguredUri();
            if (uri == null) {
                throw new DataAccessException("No se encontró la cadena de conexión de MongoDB Atlas. "
                        + "Configure la variable de entorno " + ENVIRONMENT_VARIABLE
                        + " o ingrésela en el diálogo de configuración y reinicie la aplicación.");
            }
            client = createClient(uri);
            if (!shutdownHookInstalled) {
                Runtime.getRuntime().addShutdownHook(new Thread(MongoConnection::close));
                shutdownHookInstalled = true;
            }
        }
        return client.getDatabase(DATABASE_NAME);
    }

    /**
     * Opens a temporary client with the given string and sends a ping. Used by the first-run
     * dialog BEFORE saving the string, so a wrong password is reported immediately.
     */
    public static long testConnection(String uri) {
        ConnectionSettings.validateFormat(uri);
        long start = System.nanoTime();
        try (MongoClient candidate = createClient(uri.trim())) {
            candidate.getDatabase(DATABASE_NAME).runCommand(new Document("ping", 1));
        } catch (DataAccessException exception) {
            throw exception;
        } catch (RuntimeException exception) {
            throw new DataAccessException(explain(exception), exception);
        }
        return TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start);
    }

    /** Closes the current client so the next getDatabase() uses the newly saved string. */
    public static synchronized void reconnect() {
        close();
    }

    private static MongoClient createClient(String uri) {
        try {
            MongoClientSettings settings = MongoClientSettings.builder()
                    .applyConnectionString(new ConnectionString(uri))
                    .applyToClusterSettings(builder -> builder.serverSelectionTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS))
                    .build();
            return MongoClients.create(settings);
        } catch (IllegalArgumentException exception) {
            throw new DataAccessException("La cadena de conexión de MongoDB no tiene un formato válido.", exception);
        }
    }

    /** Spanish explanation of the most common connection failures. */
    static String explain(RuntimeException exception) {
        String detail = String.valueOf(exception.getMessage());
        String lower = detail.toLowerCase();
        if (lower.contains("auth") || lower.contains("credential")) {
            return "MongoDB Atlas rechazó el usuario o la contraseña. Revise la cadena de conexión.";
        }
        if (lower.contains("srv record") || lower.contains("dns") || lower.contains("unknownhost")) {
            return "No se encontró el clúster. Revise el nombre del servidor en la cadena de conexión "
                    + "y su conexión a internet.";
        }
        if (lower.contains("timed out") || lower.contains("timeout")) {
            return "MongoDB Atlas no respondió a tiempo. Revise su conexión a internet y que su IP esté "
                    + "autorizada en Network Access de Atlas.";
        }
        return "MongoDB Atlas no responde: " + detail;
    }

    /** Sends a "ping" command to the cluster and returns the round-trip time in milliseconds. */
    public static long ping() {
        long start = System.nanoTime();
        try {
            getDatabase().runCommand(new Document("ping", 1));
        } catch (DataAccessException exception) {
            throw exception;
        } catch (RuntimeException exception) {
            throw new DataAccessException(explain(exception), exception);
        }
        return TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start);
    }

    /** Opens the connection in the background so the first screen does not wait for it. */
    public static void warmUpAsync() {
        if (!isConfigured()) {
            return;
        }
        Thread thread = new Thread(() -> {
            try {
                ping();
            } catch (DataAccessException exception) {
                System.err.println("MongoDB Atlas no disponible al iniciar: " + exception.getMessage());
            }
        }, "mongodb-warm-up");
        thread.setDaemon(true);
        thread.start();
    }

    /** Host of the cluster without user or password, safe to show on screen. */
    public static String describeCluster() {
        String uri = readConfiguredUri();
        if (uri == null) {
            return "No configurado";
        }
        String withoutScheme = uri.replaceFirst("^mongodb(\\+srv)?://", "");
        int at = withoutScheme.lastIndexOf('@');
        String hostPart = at >= 0 ? withoutScheme.substring(at + 1) : withoutScheme;
        int end = hostPart.indexOf('/');
        if (end < 0) {
            end = hostPart.indexOf('?');
        }
        return end >= 0 ? hostPart.substring(0, end) : hostPart;
    }

    public static synchronized void close() {
        if (client != null) {
            client.close();
            client = null;
        }
    }
}
