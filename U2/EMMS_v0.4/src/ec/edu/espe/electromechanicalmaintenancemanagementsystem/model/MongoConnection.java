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
 * The connection string is NEVER written in the source code: it is read from the
 * MONGODB_URI environment variable (or the -Demms.mongodb.uri JVM option, useful in
 * NetBeans: Project Properties > Run > VM Options).
 */
public final class MongoConnection {
    public static final String DATABASE_NAME = "maintenance_db";
    public static final String ENVIRONMENT_VARIABLE = "MONGODB_URI";
    public static final String SYSTEM_PROPERTY = "emms.mongodb.uri";
    private static final int TIMEOUT_SECONDS = 8;

    private static MongoClient client;

    private MongoConnection() {
    }

    /** Connection string from the environment, or null when it was not configured. */
    public static String readConfiguredUri() {
        String uri = System.getProperty(SYSTEM_PROPERTY);
        if (uri == null || uri.isBlank()) {
            uri = System.getenv(ENVIRONMENT_VARIABLE);
        }
        return uri == null || uri.isBlank() ? null : uri.trim();
    }

    public static boolean isConfigured() {
        return readConfiguredUri() != null;
    }

    public static synchronized MongoDatabase getDatabase() {
        if (client == null) {
            String uri = readConfiguredUri();
            if (uri == null) {
                throw new DataAccessException("No se encontró la cadena de conexión de MongoDB Atlas. "
                        + "Configure la variable de entorno " + ENVIRONMENT_VARIABLE + " y reinicie la aplicación.");
            }
            try {
                MongoClientSettings settings = MongoClientSettings.builder()
                        .applyConnectionString(new ConnectionString(uri))
                        .applyToClusterSettings(builder -> builder.serverSelectionTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS))
                        .build();
                client = MongoClients.create(settings);
            } catch (IllegalArgumentException exception) {
                throw new DataAccessException("La cadena de conexión de " + ENVIRONMENT_VARIABLE
                        + " no tiene un formato válido.", exception);
            }
            Runtime.getRuntime().addShutdownHook(new Thread(MongoConnection::close));
        }
        return client.getDatabase(DATABASE_NAME);
    }

    /** Sends a "ping" command to the cluster and returns the round-trip time in milliseconds. */
    public static long ping() {
        long start = System.nanoTime();
        try {
            getDatabase().runCommand(new Document("ping", 1));
        } catch (DataAccessException exception) {
            throw exception;
        } catch (RuntimeException exception) {
            throw new DataAccessException("MongoDB Atlas no responde: " + exception.getMessage(), exception);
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
