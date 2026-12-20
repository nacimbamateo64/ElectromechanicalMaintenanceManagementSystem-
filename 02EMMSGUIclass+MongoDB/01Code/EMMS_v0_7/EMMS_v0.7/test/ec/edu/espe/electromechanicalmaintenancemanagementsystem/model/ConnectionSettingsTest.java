package ec.edu.espe.electromechanicalmaintenancemanagementsystem.model;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.After;
import org.junit.Assume;
import org.junit.Before;
import org.junit.Test;
import static org.junit.Assert.*;

/** First-run configuration: the connection string is read from the user's file, never from the code. */
public class ConnectionSettingsTest {
    private Path folder;
    private String previousDirectory;
    private String previousUri;

    @Before
    public void setUp() throws Exception {
        Assume.assumeTrue("MONGODB_URI is defined in this computer", System.getenv(ConnectionSettings.ENVIRONMENT_VARIABLE) == null);
        folder = Files.createTempDirectory("emms-config");
        previousDirectory = System.getProperty(ConnectionSettings.CONFIG_DIRECTORY_PROPERTY);
        previousUri = System.getProperty(ConnectionSettings.SYSTEM_PROPERTY);
        System.setProperty(ConnectionSettings.CONFIG_DIRECTORY_PROPERTY, folder.toString());
        System.clearProperty(ConnectionSettings.SYSTEM_PROPERTY);
    }

    @After
    public void tearDown() throws Exception {
        if (folder == null) {
            return;
        }
        restore(ConnectionSettings.CONFIG_DIRECTORY_PROPERTY, previousDirectory);
        restore(ConnectionSettings.SYSTEM_PROPERTY, previousUri);
        Files.deleteIfExists(folder.resolve("config.properties"));
        Files.deleteIfExists(folder);
    }

    private static void restore(String key, String value) {
        if (value == null) {
            System.clearProperty(key);
        } else {
            System.setProperty(key, value);
        }
    }

    @Test
    public void withoutAnySourceTheConnectionIsNotConfigured() {
        assertNull(ConnectionSettings.resolveUri());
        assertEquals(ConnectionSettings.Source.NONE, ConnectionSettings.resolveSource());
    }

    @Test
    public void savedStringIsReadFromTheUserFile() {
        ConnectionSettings.saveToUserFile("mongodb+srv://user:secret@cluster0.example.mongodb.net/");
        assertEquals("mongodb+srv://user:secret@cluster0.example.mongodb.net/", ConnectionSettings.resolveUri());
        assertEquals(ConnectionSettings.Source.USER_FILE, ConnectionSettings.resolveSource());
        ConnectionSettings.deleteUserFile();
        assertNull(ConnectionSettings.resolveUri());
    }

    @Test
    public void jvmOptionHasPriorityOverTheUserFile() {
        ConnectionSettings.saveToUserFile("mongodb+srv://file@cluster0.example.mongodb.net/");
        System.setProperty(ConnectionSettings.SYSTEM_PROPERTY, "mongodb://localhost:27017");
        assertEquals("mongodb://localhost:27017", ConnectionSettings.resolveUri());
        assertEquals(ConnectionSettings.Source.SYSTEM_PROPERTY, ConnectionSettings.resolveSource());
    }

    @Test
    public void malformedStringsAreNotSaved() {
        for (String uri : new String[]{"", "http://cluster0.mongodb.net", "mongodb+srv://user:pass word@cluster"}) {
            try {
                ConnectionSettings.saveToUserFile(uri);
                fail("Debió rechazar " + uri);
            } catch (IllegalArgumentException expected) {
                assertFalse(Files.exists(folder.resolve("config.properties")));
            }
        }
    }
}
