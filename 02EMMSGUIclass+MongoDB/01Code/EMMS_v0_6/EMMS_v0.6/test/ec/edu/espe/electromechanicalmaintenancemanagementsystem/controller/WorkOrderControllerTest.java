package ec.edu.espe.electromechanicalmaintenancemanagementsystem.controller;

import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.*;
import java.math.BigDecimal;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.testutils.InMemoryRepository;
import org.junit.Before;
import org.junit.Test;
import static org.junit.Assert.*;

/** Business process through the controller: permissions + every changed document is saved. */
public class WorkOrderControllerTest {
    private RecordingStore store;
    private AppContext admin;
    private WorkOrderController controller;

    @Before
    public void setUp() {
        MaintenancePriceCatalog.replaceServices(MaintenancePriceCatalog.createDefaultServices());
        SystemState state = new SystemState();
        Client client = new Client(1, "Ana Torres", "0991111111", "Quito");
        Equipment motor = new Equipment(1, "Motor", "M-1", "Planta", "Operativo");
        client.addEquipment(motor);
        state.clients.add(client);
        state.equipments.add(motor);
        state.technicians.add(new Technician(1, "Marco", "Electromecánica", true));
        state.parts.add(new Part(1, "Rodamiento", 4, 8.5f, "Proveedor"));
        store = new RecordingStore();
        admin = new AppContext(state, store, new UserStore(new InMemoryRepository(UserStore.USERS_COLLECTION)),
                new AppUser("admin", "s", "h", "Administrator", "Admin", true, 0));
        controller = new WorkOrderController(admin);
    }

    @Test
    public void completeProcessSavesOrderPartsHistoryAndTechnician() {
        WorkOrder order = controller.createOrder(1, 1, 4, 1, "High", "");
        controller.addPart(order.getWorkOrderId(), 1, 2);
        controller.updateAdjustments(order.getWorkOrderId(), new BigDecimal("5"), BigDecimal.ZERO, new BigDecimal("15"));
        for (MaintenanceTask task : order.getTasks()) {
            controller.setTaskCompleted(order.getWorkOrderId(), task.getTaskId(), true);
        }
        store.writes.clear();
        controller.completeOrder(order.getWorkOrderId());
        assertTrue(store.writes.contains("saveWorkOrder " + order.getWorkOrderId()));
        assertTrue(store.writes.contains("savePart 1"));
        assertTrue(store.writes.contains("saveTechnician 1"));
        assertTrue(store.writes.stream().anyMatch(write -> write.startsWith("saveHistory")));
        assertEquals(2, admin.getState().findPart(1).getStockQuantity());
        // 55 + 5 + 17 = 77 ; 15 % = 11.55 ; total 88.55
        assertEquals(new BigDecimal("88.55"), order.getCostSummary().getTotal());
    }

    @Test
    public void previewDoesNotSaveAnything() {
        WorkOrder order = controller.createOrder(1, 1, 4, 1, "High", "");
        store.writes.clear();
        CostSummary preview = controller.previewCost(order.getWorkOrderId(), new BigDecimal("10"), new BigDecimal("5"),
                new BigDecimal("0"));
        assertEquals(new BigDecimal("60.00"), preview.getTotal());
        assertTrue(store.writes.isEmpty());
        assertEquals(new BigDecimal("15.00"), order.getTaxRate());
    }

    @Test(expected = PermissionDeniedException.class)
    public void technicianCannotCancelOrders() {
        WorkOrder order = controller.createOrder(1, 1, 4, 1, "High", "");
        AppContext technician = new AppContext(admin.getState(), store, admin.getUserStore(),
                new AppUser("marco", "s", "h", "Technician", "Marco", true, 1));
        new WorkOrderController(technician).cancelOrder(order.getWorkOrderId());
    }

    @Test
    public void technicianOnlySeesAssignedOrders() {
        controller.createOrder(1, 1, 4, 1, "High", "");
        controller.createOrder(1, 1, 3, 0, "Low", "");
        AppContext technician = new AppContext(admin.getState(), store, admin.getUserStore(),
                new AppUser("marco", "s", "h", "Technician", "Marco", true, 1));
        assertEquals(1, new WorkOrderController(technician).getVisibleOrders().size());
        try {
            new WorkOrderController(technician).findOrder(2);
            fail("La orden 2 no está asignada al técnico");
        } catch (PermissionDeniedException expected) {
            assertEquals(2, admin.getState().orders.size());
        }
    }
}
