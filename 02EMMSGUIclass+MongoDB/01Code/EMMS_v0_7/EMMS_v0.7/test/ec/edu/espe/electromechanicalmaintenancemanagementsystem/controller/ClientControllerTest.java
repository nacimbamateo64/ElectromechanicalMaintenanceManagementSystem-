package ec.edu.espe.electromechanicalmaintenancemanagementsystem.controller;

import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.*;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.testutils.InMemoryRepository;
import java.util.List;
import org.junit.Before;
import org.junit.Test;
import static org.junit.Assert.*;

/** Wednesday CRUD of clients: Create, Read All, Find, Update, Delete, validations and permissions. */
public class ClientControllerTest {
    private RecordingStore store;
    private AppContext admin;
    private ClientController controller;

    private static AppUser user(String role) {
        return new AppUser("u-" + role, "s", "h", role, "Usuario " + role, true, 0);
    }

    @Before
    public void setUp() {
        store = new RecordingStore();
        admin = new AppContext(new SystemState(), store, new UserStore(new InMemoryRepository(UserStore.USERS_COLLECTION)), user("Administrator"));
        controller = new ClientController(admin);
    }

    @Test
    public void createAssignsConsecutiveIdsAndSavesInTheDatabase() {
        Client first = controller.createClient("Ana Torres", "0991111111", "Quito");
        Client second = controller.createClient("Luis Vega", "0992222222", "Cuenca");
        assertEquals(1, first.getClientId());
        assertEquals(2, second.getClientId());
        assertEquals(List.of("saveClient 1", "saveClient 2"), store.writes);
    }

    @Test
    public void readAllAndFind() {
        controller.createClient("Ana Torres", "0991111111", "Quito");
        controller.createClient("Luis Vega", "0992222222", "Cuenca");
        assertEquals(2, controller.getAllClients().size());
        assertEquals("Luis Vega", controller.findClients("vega").get(0).getName());
        assertEquals("Ana Torres", controller.findClients("1").get(0).getName());
        assertEquals(2, controller.findClients("  ").size());
    }

    @Test
    public void updateChangesTheData() {
        Client client = controller.createClient("Ana Torres", "0991111111", "Quito");
        controller.updateClient(client.getClientId(), "Ana María Torres", "0993333333", "Sangolquí");
        assertEquals("Ana María Torres", admin.getState().findClient(1).getName());
        assertEquals("saveClient 1", store.writes.get(store.writes.size() - 1));
    }

    @Test
    public void deleteRemovesTheClient() {
        Client client = controller.createClient("Ana Torres", "0991111111", "Quito");
        controller.deleteClient(client.getClientId());
        assertTrue(controller.getAllClients().isEmpty());
        assertTrue(store.writes.contains("deleteClient 1"));
    }

    @Test(expected = IllegalArgumentException.class)
    public void invalidPhoneIsRejected() {
        controller.createClient("Ana Torres", "12345", "Quito");
    }

    @Test(expected = IllegalArgumentException.class)
    public void duplicatedPhoneIsRejected() {
        controller.createClient("Ana Torres", "0991111111", "Quito");
        controller.createClient("Otra Persona", "0991111111", "Quito");
    }

    @Test(expected = IllegalArgumentException.class)
    public void clientWithEquipmentCannotBeDeleted() {
        Client client = controller.createClient("Ana Torres", "0991111111", "Quito");
        client.addEquipment(new Equipment(1, "Motor", "M-1", "Planta", "Operativo"));
        controller.deleteClient(client.getClientId());
    }

    @Test(expected = PermissionDeniedException.class)
    public void receptionistCannotDelete() {
        controller.createClient("Ana Torres", "0991111111", "Quito");
        AppContext receptionist = new AppContext(admin.getState(), store, admin.getUserStore(), user("Receptionist"));
        new ClientController(receptionist).deleteClient(1);
    }

    @Test(expected = PermissionDeniedException.class)
    public void technicianCannotCreateClients() {
        AppContext technician = new AppContext(admin.getState(), store, admin.getUserStore(), user("Technician"));
        new ClientController(technician).createClient("Ana Torres", "0991111111", "Quito");
    }

    @Test
    public void failedWriteIsNotShownAsSaved() {
        store.failNextWrite = true;
        try {
            controller.createClient("Ana Torres", "0991111111", "Quito");
            fail("Debe informarse el error de MongoDB");
        } catch (DataAccessException expected) {
            assertTrue(controller.getAllClients().isEmpty());
        }
    }
}
