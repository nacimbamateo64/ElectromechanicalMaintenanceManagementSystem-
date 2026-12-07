package ec.edu.espe.electromechanicalmaintenancemanagementsystem.model;

import java.math.BigDecimal;
import org.junit.Assume;
import org.junit.Before;
import org.junit.Test;
import static org.junit.Assert.*;

/**
 * INTEGRATION (MongoDB Atlas): saves identifiable test records, reads them again with a new store
 * (simulating a restart) and deletes them at the end. It only runs when the connection is
 * configured and the JVM option -Demms.integration=true is given, so normal runs never touch Atlas.
 */
public class MongoDataStoreIntegrationTest {
    private static final int TEST_ID = 990001;

    @Before
    public void onlyWithAtlas() {
        Assume.assumeTrue("Prueba de integración desactivada (use -Demms.integration=true y MONGODB_URI)",
                Boolean.getBoolean("emms.integration") && MongoConnection.isConfigured());
    }

    @Test
    public void dataSurvivesARestart() {
        MongoDataStore store = new MongoDataStore();
        Client client = new Client(TEST_ID, "PRUEBA JUnit EMMS", "0990000000", "Registro de prueba");
        Part part = new Part(TEST_ID, "PRUEBA JUnit repuesto", 7, 3.25f, "Proveedor de prueba");
        try {
            store.saveClient(client);
            store.savePart(part);
            SystemState reloaded = new MongoDataStore().load();
            Client readClient = reloaded.findClient(TEST_ID);
            Part readPart = reloaded.findPart(TEST_ID);
            assertNotNull(readClient);
            assertEquals("PRUEBA JUnit EMMS", readClient.getName());
            assertNotNull(readPart);
            assertEquals(7, readPart.getStockQuantity());
            assertEquals(new BigDecimal("3.25"), readPart.getUnitPrice());
        } finally {
            store.deleteClient(TEST_ID);
            store.deletePart(TEST_ID);
        }
        assertNull(new MongoDataStore().load().findClient(TEST_ID));
    }
}
