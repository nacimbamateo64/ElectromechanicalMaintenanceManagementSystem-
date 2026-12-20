package ec.edu.espe.electromechanicalmaintenancemanagementsystem.model;

import ec.edu.espe.electromechanicalmaintenancemanagementsystem.controller.BillingCalculator;
import java.math.BigDecimal;
import org.junit.Before;
import org.junit.Test;
import static org.junit.Assert.*;

/** Business rules of the complete maintenance order process (Thursday requirement). */
public class WorkOrderServiceTest {
    private SystemState state;
    private WorkOrderService service;
    private Client client;
    private Client otherClient;
    private Equipment motor;
    private Equipment pump;
    private Technician technician;
    private Part bearing;

    @Before
    public void setUp() {
        MaintenancePriceCatalog.replaceServices(MaintenancePriceCatalog.createDefaultServices());
        state = new SystemState();
        client = new Client(1, "Ana Torres", "0991111111", "Quito");
        otherClient = new Client(2, "Luis Vega", "0992222222", "Cuenca");
        motor = new Equipment(1, "Motor", "M-1", "Planta", "Operativo");
        pump = new Equipment(2, "Bomba", "B-1", "Reservorio", "Operativo");
        client.addEquipment(motor);
        otherClient.addEquipment(pump);
        technician = new Technician(1, "Marco", "Electromecánica", true);
        bearing = new Part(1, "Rodamiento 6205", 5, 8.50f, "Proveedor");
        bearing.setMinimumStock(3);
        state.clients.add(client);
        state.clients.add(otherClient);
        state.equipments.add(motor);
        state.equipments.add(pump);
        state.technicians.add(technician);
        state.parts.add(bearing);
        service = new WorkOrderService(state, new java.math.BigDecimal("15.00"));
    }

    private WorkOrder createOrder() {
        return service.createOrder(1, 1, 4, 1, "High", "");
    }

    private void completeAllTasks(WorkOrder order) {
        for (MaintenanceTask task : order.getTasks()) {
            service.setTaskCompleted(order, task.getTaskId(), true);
        }
    }

    @Test
    public void createsPendingOrderWithCataloguePriceAndBusyTechnician() {
        WorkOrder order = createOrder();
        assertEquals(WorkOrderStatus.PENDING, order.getStatusType());
        assertEquals(new BigDecimal("55.00"), order.calculatePrice());
        assertFalse(technician.isAvailable());
        assertEquals(1, order.countTasks());
        assertTrue(motor.getWorkOrders().contains(order));
    }

    @Test(expected = IllegalArgumentException.class)
    public void equipmentMustBelongToTheClient() {
        service.createOrder(1, 2, 4, 1, "High", "");
    }

    @Test(expected = IllegalArgumentException.class)
    public void unknownClientIsRejected() {
        service.createOrder(99, 1, 4, 1, "High", "");
    }

    @Test(expected = IllegalArgumentException.class)
    public void unavailableTechnicianCannotBeAssigned() {
        createOrder();
        service.createOrder(1, 1, 3, 1, "Low", "");
    }

    @Test(expected = IllegalArgumentException.class)
    public void inactiveServiceCannotBeUsed() {
        MaintenancePriceCatalog.findById(4).setActive(false);
        try {
            createOrder();
        } finally {
            MaintenancePriceCatalog.findById(4).setActive(true);
        }
    }

    @Test(expected = IllegalArgumentException.class)
    public void cannotUseMorePartsThanAvailable() {
        WorkOrder order = createOrder();
        service.addPart(order, 1, 4);
        service.addPart(order, 1, 2);
    }

    @Test(expected = IllegalStateException.class)
    public void cannotCompleteWithPendingMandatoryTasks() {
        WorkOrder order = createOrder();
        service.completeOrder(order);
    }

    @Test
    public void optionalTasksDoNotBlockCompletion() {
        WorkOrder order = createOrder();
        completeAllTasks(order);
        service.addTask(order, "Pintura", "General", 1f, false);
        service.completeOrder(order);
        assertEquals(WorkOrderStatus.COMPLETED, order.getStatusType());
    }

    @Test
    public void completionDeductsInventoryOnceFreesTechnicianAndWritesHistory() {
        WorkOrder order = createOrder();
        service.addPart(order, 1, 3);
        completeAllTasks(order);
        WorkOrderService.CompletionResult result = service.completeOrder(order);
        assertEquals(2, bearing.getStockQuantity());
        assertTrue(order.isInventoryDeducted());
        assertTrue(technician.isAvailable());
        assertEquals(1, state.histories.size());
        assertEquals(order.getWorkOrderId(), result.getHistory().getWorkOrderId());
        assertEquals(1, result.getNewAlerts().size());
    }

    @Test
    public void completedOrderCannotBeCompletedOrModifiedAgain() {
        WorkOrder order = createOrder();
        service.addPart(order, 1, 1);
        completeAllTasks(order);
        service.completeOrder(order);
        try {
            service.completeOrder(order);
            fail("Una orden completada no debe finalizarse dos veces");
        } catch (IllegalStateException expected) {
            assertEquals(4, bearing.getStockQuantity());
        }
        try {
            service.addPart(order, 1, 1);
            fail("Una orden completada no debe modificarse");
        } catch (IllegalStateException expected) {
            assertEquals(1, order.quantityOfPart(1));
        }
    }

    @Test
    public void catalogueChangesDoNotAlterExistingOrders() {
        WorkOrder order = createOrder();
        MaintenanceService catalogueService = MaintenancePriceCatalog.findById(4);
        BigDecimal original = catalogueService.getBasePrice();
        catalogueService.changePrice(new BigDecimal("99.00"));
        try {
            assertEquals(new BigDecimal("55.00"), order.calculatePrice());
        } finally {
            catalogueService.changePrice(original);
        }
    }

    @Test
    public void partUnitPriceIsCopiedWhenAdded() {
        WorkOrder order = createOrder();
        service.addPart(order, 1, 2);
        bearing.setUnitCost(20f);
        assertEquals(new BigDecimal("17.00"), BillingCalculator.refresh(order).getPartsCost());
    }

    @Test
    public void cancellingFreesTheTechnicianAndKeepsStock() {
        WorkOrder order = createOrder();
        service.addPart(order, 1, 2);
        service.cancelOrder(order);
        assertEquals(WorkOrderStatus.CANCELLED, order.getStatusType());
        assertTrue(technician.isAvailable());
        assertEquals(5, bearing.getStockQuantity());
        assertEquals(BigDecimal.ZERO.setScale(2), order.calculateBillableTotal());
    }

    @Test
    public void firstCompletedTaskStartsTheOrder() {
        WorkOrder order = createOrder();
        completeAllTasks(order);
        assertEquals(WorkOrderStatus.IN_PROGRESS, order.getStatusType());
    }

    @Test
    public void legacyClosedStatusIsReadAsCompleted() {
        assertEquals(WorkOrderStatus.COMPLETED, WorkOrderStatus.fromValue("Closed"));
        assertEquals("En proceso", WorkOrderStatus.labelOf("In Progress"));
    }
}
