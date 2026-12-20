package ec.edu.espe.electromechanicalmaintenancemanagementsystem.model;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermission;
import java.util.EnumSet;
import java.util.Properties;

/**
 * Where the MongoDB connection string comes from. It is NEVER written in the source code,
 * in nbproject/project.properties or inside the installer. Order of precedence:
 * <ol>
 * <li>JVM option -Demms.mongodb.uri (useful in NetBeans, nbproject/private/private.properties).</li>
 * <li>Environment variable MONGODB_URI.</li>
 * <li>File ~/.emms/config.properties of the current user (written by the first-run dialog).</li>
 * </ol>
 */
public final class ConnectionSettings {
    public static final String ENVIRONMENT_VARIABLE = "MONGODB_URI";
    public static final String SYSTEM_PROPERTY = "emms.mongodb.uri";
    public static final String FILE_PROPERTY = "mongodb.uri";
    public static final String CONFIG_DIRECTORY_PROPERTY = "emms.config.dir";

    /** Origin of the connection string in use, shown on the connection status screen. */
    public enum Source {
        SYSTEM_PROPERTY("Opción de la JVM -D" + ConnectionSettings.SYSTEM_PROPERTY),
        ENVIRONMENT_VARIABLE("Variable de entorno " + ConnectionSettings.ENVIRONMENT_VARIABLE),
        USER_FILE("Archivo de configuración del usuario"),
        NONE("No configurada");

        private final String label;

        Source(String label) {
            this.label = label;
        }

        public String getLabel() {
            return label;
        }
    }

    private ConnectionSettings() {
    }

    /** Connection string to use, or null when none of the three sources has one. */
    public static String resolveUri() {
        String uri = clean(System.getProperty(SYSTEM_PROPERTY));
        if (uri == null) {
            uri = clean(System.getenv(ENVIRONMENT_VARIABLE));
        }
        if (uri == null) {
            uri = readFromUserFile();
        }
        return uri;
    }

    public static Source resolveSource() {
        if (clean(System.getProperty(SYSTEM_PROPERTY)) != null) {
            return Source.SYSTEM_PROPERTY;
        }
        if (clean(System.getenv(ENVIRONMENT_VARIABLE)) != null) {
            return Source.ENVIRONMENT_VARIABLE;
        }
        return readFromUserFile() != null ? Source.USER_FILE : Source.NONE;
    }

    /** ~/.emms/config.properties (the folder can be changed with -Demms.config.dir, used by the tests). */
    public static Path configFile() {
        String directory = clean(System.getProperty(CONFIG_DIRECTORY_PROPERTY));
        Path folder = directory != null ? Path.of(directory) : Path.of(System.getProperty("user.home"), ".emms");
        return folder.resolve("config.properties");
    }

    /** Saves the connection string in the user's configuration file, readable only by that user. */
    public static void saveToUserFile(String uri) {
        String value = clean(uri);
        if (value == null) {
            throw new IllegalArgumentException("Ingrese la cadena de conexión de MongoDB.");
        }
        validateFormat(value);
        Path file = configFile();
        Properties properties = new Properties();
        properties.setProperty(FILE_PROPERTY, value);
        try {
            Files.createDirectories(file.getParent());
            try (OutputStream output = Files.newOutputStream(file)) {
                properties.store(output, "EMMS - configuracion local del usuario. No comparta este archivo.");
            }
            restrictToOwner(file);
        } catch (IOException exception) {
            throw new DataAccessException("No se pudo guardar la configuración en " + file + ": "
                    + exception.getMessage(), exception);
        }
    }

    /** Deletes the saved connection string (used to change the cluster). */
    public static void deleteUserFile() {
        try {
            Files.deleteIfExists(configFile());
        } catch (IOException exception) {
            throw new DataAccessException("No se pudo eliminar " + configFile() + ": " + exception.getMessage(), exception);
        }
    }

    /** Only checks the shape of the string; the real test is a ping to the cluster. */
    public static void validateFormat(String uri) {
        String value = clean(uri);
        if (value == null || !(value.startsWith("mongodb://") || value.startsWith("mongodb+srv://"))) {
            throw new IllegalArgumentException("La cadena de conexión debe empezar con mongodb+srv:// o mongodb://");
        }
        if (value.contains(" ")) {
            throw new IllegalArgumentException("La cadena de conexión no puede contener espacios.");
        }
    }

    private static String readFromUserFile() {
        Path file = configFile();
        if (!Files.isRegularFile(file)) {
            return null;
        }
        Properties properties = new Properties();
        try (InputStream input = Files.newInputStream(file)) {
            properties.load(input);
        } catch (IOException exception) {
            System.err.println("No se pudo leer " + file + ": " + exception.getMessage());
            return null;
        }
        return clean(properties.getProperty(FILE_PROPERTY));
    }

    private static void restrictToOwner(Path file) {
        try {
            Files.setPosixFilePermissions(file, EnumSet.of(PosixFilePermission.OWNER_READ, PosixFilePermission.OWNER_WRITE));
        } catch (UnsupportedOperationException | IOException exception) {
            // Windows: the file is already inside the user's private profile folder.
        }
    }

    private static String clean(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
