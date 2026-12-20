package ec.edu.espe.electromechanicalmaintenancemanagementsystem.controller;

import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.*;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.testutils.InMemoryRepository;
import java.math.BigDecimal;
import java.util.List;
import org.junit.Before;
import org.junit.Test;
import static org.junit.Assert.*;

/**
 * Invoices with VAT (business rules in the controller package): subtotal, discount, VAT 15 %,
 * total, HALF_UP rounding, one line per concept, sequential numbers, orders already invoiced,
 * clients without orders, permissions and what is saved in MongoDB.
 */
public class InvoiceCalculationTest {
    private RecordingStore store;
    private AppContext admin;
    private WorkOrderController orders;
    private BillingController billing;

    private static BigDecimal money(String value) {
        return new BigDecimal(value);
    }

    private static AppUser user(String role) {
        return new AppUser("u-" + role, "s", "h", role, "Usuario " + role, true, 0);
    }

    @Before
    public void setUp() {
        MaintenancePriceCatalog.replaceServices(MaintenancePriceCatalog.createDefaultServices());
        SystemState state = new SystemState();
        Client ana = new Client(1, "Ana Torres", "0991111111", "Quito");
        ana.setIdentification("1710034065");
        ana.setEmail("ana@correo.com");
        Client luis = new Client(2, "Luis Vega", "0992222222", "Cuenca");
        Client eva = new Client(3, "Eva Ruiz", "0993333333", "Loja");
        Equipment motor = new Equipment(1, "Motor", "M-1", "Planta", "Operativo");
        Equipment pump = new Equipment(2, "Bomba", "B-1", "Reservorio", "Operativo");
        Equipment fan = new Equipment(3, "Ventilador", "V-1", "Bodega", "Operativo");
        ana.addEquipment(motor);
        ana.addEquipment(pump);
        luis.addEquipment(fan);
        state.clients.add(ana);
        state.clients.add(luis);
        state.clients.add(eva);
        state.equipments.add(motor);
        state.equipments.add(pump);
        state.equipments.add(fan);
        state.technicians.add(new Technician(1, "Marco", "Electromecánica", true));
        state.parts.add(new Part(1, "Rodamiento", 20, 8.50f, "Proveedor"));
        state.parts.add(new Part(2, "Grasa", 20, 6.75f, "Proveedor"));
        store = new RecordingStore();
        admin = new AppContext(state, store, new UserStore(new InMemoryRepository(UserStore.USERS_COLLECTION)),
                user("Administrator"));
        orders = new WorkOrderController(admin);
        billing = new BillingController(admin);
    }

    /** Creates and completes an order: service + parts + labor - discount. */
    private WorkOrder completedOrder(int clientId, int equipmentId, int serviceId, int partId, int quantity,
            String labor, String discount) {
        WorkOrder order = orders.createOrder(clientId, equipmentId, serviceId, 1, "Medium", "");
        if (partId > 0) {
            orders.addPart(order.getWorkOrderId(), partId, quantity);
        }
        orders.updateAdjustments(order.getWorkOrderId(), money(labor), money(discount), money("15"));
        for (MaintenanceTask task : order.getTasks()) {
            orders.setTaskCompleted(order.getWorkOrderId(), task.getTaskId(), true);
        }
        orders.completeOrder(order.getWorkOrderId());
        return order;
    }

    @Test
    public void invoiceOfOneOrderHasOneLinePerConceptAndFifteenPercentVat() {
        // service 55.00 + labor 5.00 + 2 x 8.50 = 77.00 ; VAT 15 % = 11.55 ; total 88.55
        WorkOrder order = completedOrder(1, 1, 4, 1, 2, "5.00", "0");
        BillingDocument invoice = billing.issueInvoice(1, List.of(order.getWorkOrderId()), "Efectivo");
        assertEquals("FAC-000001", invoice.getNumber());
        assertTrue(invoice.isInvoice());
        assertEquals(3, invoice.getLines().size());
        CostSummary totals = invoice.getTotals();
        assertEquals(money("77.00"), totals.getSubtotal());
        assertEquals(money("0.00"), totals.getDiscount());
        assertEquals(money("77.00"), totals.getTaxedSubtotal());
        assertEquals(money("0.00"), totals.getZeroRateSubtotal());
        assertEquals(money("15.00"), totals.getTaxRate());
        assertEquals(money("11.55"), totals.getTax());
        assertEquals(money("88.55"), totals.getTotal());
        assertEquals("1710034065", invoice.getClientIdentification());
        assertEquals("ana@correo.com", invoice.getClientEmail());
        assertEquals("Usuario Administrator", invoice.getIssuedBy());
    }

    @Test
    public void invoiceOfSeveralOrdersAddsLinesAndDiscounts() {
        WorkOrder first = completedOrder(1, 1, 4, 1, 2, "5.00", "0");   // 77.00
        WorkOrder second = completedOrder(1, 2, 13, 2, 1, "0", "2.00"); // 20.00 + 6.75 = 26.75, discount 2.00
        BillingDocument invoice = billing.issueInvoice(1, List.of(first.getWorkOrderId(), second.getWorkOrderId()),
                "Transferencia");
        CostSummary totals = invoice.getTotals();
        // subtotal 103.75 ; discount 2.00 ; base 101.75 ; VAT 15.2625 -> 15.26 ; total 117.01
        assertEquals(money("103.75"), totals.getSubtotal());
        assertEquals(money("2.00"), totals.getDiscount());
        assertEquals(money("101.75"), totals.getSubtotalWithoutTaxes());
        assertEquals(money("15.26"), totals.getTax());
        assertEquals(money("117.01"), totals.getTotal());
        assertEquals(5, invoice.getLines().size());
        assertTrue(invoice.getLines().get(0).getDescription().startsWith("Orden #" + first.getWorkOrderId()));
        assertEquals(List.of(first.getWorkOrderId(), second.getWorkOrderId()), invoice.getWorkOrderIds());
        assertEquals("Motor, Bomba", invoice.getEquipmentName());
    }

    @Test
    public void vatIsRoundedHalfUpNotHalfEven() {
        // 20.00 - 8.50 = 11.50 ; 11.50 x 15 % = 1.725 -> HALF_UP 1.73 (HALF_EVEN would give 1.72)
        WorkOrder order = completedOrder(1, 1, 13, 0, 0, "0", "8.50");
        BillingDocument invoice = billing.issueInvoice(1, List.of(order.getWorkOrderId()), "Efectivo");
        assertEquals(money("11.50"), invoice.getTotals().getTaxableBase());
        assertEquals(money("1.73"), invoice.getTotals().getTax());
        assertEquals(money("13.23"), invoice.getTotals().getTotal());
        assertEquals(2, invoice.getTotal().scale());
    }

    @Test
    public void invoicedOrdersAreMarkedAndCannotBeInvoicedTwice() {
        WorkOrder order = completedOrder(1, 1, 4, 0, 0, "0", "0");
        BillingDocument invoice = billing.issueInvoice(1, List.of(order.getWorkOrderId()), "Efectivo");
        assertTrue(order.isInvoiced());
        assertEquals(invoice.getNumber(), order.getInvoiceNumber());
        assertTrue(billing.getInvoiceableOrders(1).isEmpty());
        try {
            billing.issueInvoice(1, List.of(order.getWorkOrderId()), "Efectivo");
            fail("Una orden no se factura dos veces");
        } catch (IllegalStateException expected) {
            assertTrue(expected.getMessage().contains("ya fue facturada"));
        }
        assertEquals(1, admin.getState().billingDocuments.size());
    }

    @Test
    public void orderWithAnAcademicVoucherIsNotInvoicedAgain() {
        WorkOrder order = completedOrder(1, 1, 4, 0, 0, "0", "0");
        billing.issueVoucher(order.getWorkOrderId(), "Efectivo");
        assertTrue(billing.getInvoiceableOrders(1).isEmpty());
        try {
            billing.issueInvoice(1, List.of(order.getWorkOrderId()), "Efectivo");
            fail("Una orden se cobra una sola vez");
        } catch (IllegalStateException expected) {
            assertTrue(expected.getMessage().contains("comprobante"));
        }
    }

    @Test
    public void clientWithoutOrdersCannotBeInvoiced() {
        try {
            billing.issueInvoice(3, List.of(), "Efectivo");
            fail("Eva no tiene órdenes");
        } catch (IllegalStateException expected) {
            assertTrue(expected.getMessage().contains("no tiene órdenes completadas pendientes de facturar"));
        }
        assertFalse(billing.getClientsToInvoice().stream().anyMatch(client -> client.getClientId() == 3));
    }

    @Test(expected = IllegalStateException.class)
    public void pendingOrdersAreNotInvoiced() {
        WorkOrder pending = orders.createOrder(1, 1, 4, 1, "Medium", "");
        billing.issueInvoice(1, List.of(pending.getWorkOrderId()), "Efectivo");
    }

    @Test(expected = IllegalArgumentException.class)
    public void ordersOfAnotherClientAreRejected() {
        WorkOrder luisOrder = completedOrder(2, 3, 7, 0, 0, "0", "0");
        billing.issueInvoice(1, List.of(luisOrder.getWorkOrderId()), "Efectivo");
    }

    @Test(expected = IllegalArgumentException.class)
    public void paymentMethodIsRequired() {
        WorkOrder order = completedOrder(1, 1, 4, 0, 0, "0", "0");
        billing.issueInvoice(1, List.of(order.getWorkOrderId()), " ");
    }

    @Test
    public void numbersAreSequentialAndIndependentFromVouchers() {
        WorkOrder first = completedOrder(1, 1, 4, 0, 0, "0", "0");
        WorkOrder second = completedOrder(1, 2, 13, 0, 0, "0", "0");
        WorkOrder third = completedOrder(2, 3, 7, 0, 0, "0", "0");
        billing.issueVoucher(third.getWorkOrderId(), "Efectivo");
        assertEquals("FAC-000001", billing.issueInvoice(1, List.of(first.getWorkOrderId()), "Efectivo").getNumber());
        assertEquals("FAC-000002", billing.issueInvoice(1, List.of(second.getWorkOrderId()), "Efectivo").getNumber());
        assertEquals("FAC-000003", billing.nextNumber(BillingDocument.TYPE_INVOICE));
        assertEquals("CMP-000002", billing.nextNumber(BillingDocument.TYPE_VOUCHER));
    }

    @Test
    public void configuredVatRateOfTheSettingsCollectionIsUsed() {
        admin.getState().setConfiguredVatRate(money("12.00"));
        WorkOrder order = completedOrder(1, 1, 4, 0, 0, "0", "0"); // 55.00
        BillingDocument invoice = billing.issueInvoice(1, List.of(order.getWorkOrderId()), "Efectivo");
        assertEquals(money("12.00"), invoice.getTotals().getTaxRate());
        assertEquals(money("6.60"), invoice.getTotals().getTax());
        assertEquals(money("61.60"), invoice.getTotal());
    }

    @Test
    public void previewDoesNotSaveNorMarkAnything() {
        WorkOrder order = completedOrder(1, 1, 4, 1, 2, "5.00", "0");
        store.writes.clear();
        BillingService.InvoicePreview preview = billing.previewInvoice(1, List.of(order.getWorkOrderId()));
        assertEquals(money("88.55"), preview.getTotals().getTotal());
        assertTrue(store.writes.isEmpty());
        assertFalse(order.isInvoiced());
    }

    @Test
    public void issuingSavesTheInvoiceAndEveryOrder() {
        WorkOrder first = completedOrder(1, 1, 4, 0, 0, "0", "0");
        WorkOrder second = completedOrder(1, 2, 13, 0, 0, "0", "0");
        store.writes.clear();
        BillingDocument invoice = billing.issueInvoice(1, List.of(first.getWorkOrderId(), second.getWorkOrderId()), "Cheque");
        assertEquals(List.of("saveBilling " + invoice.getNumber(), "saveWorkOrder " + first.getWorkOrderId(),
                "saveWorkOrder " + second.getWorkOrderId()), store.writes);
    }

    @Test
    public void failedSaveLeavesNoInvoiceInMemory() {
        WorkOrder order = completedOrder(1, 1, 4, 0, 0, "0", "0");
        store.stateToLoad = admin.getState(); // reloading returns the data as it was before the invoice
        store.failNextWrite = true;
        try {
            billing.issueInvoice(1, List.of(order.getWorkOrderId()), "Efectivo");
            fail("La escritura simulada falla");
        } catch (DataAccessException expected) {
            assertTrue(admin.getState().billingDocuments.stream().noneMatch(BillingDocument::isInvoice));
        }
    }

    @Test
    public void onlyAuthorisedRolesCanInvoice() {
        WorkOrder order = completedOrder(1, 1, 4, 0, 0, "0", "0");
        AppContext technician = new AppContext(admin.getState(), store, admin.getUserStore(), user("Technician"));
        try {
            new BillingController(technician).issueInvoice(1, List.of(order.getWorkOrderId()), "Efectivo");
            fail("El técnico no factura");
        } catch (PermissionDeniedException expected) {
            assertFalse(order.isInvoiced());
        }
        AppContext receptionist = new AppContext(admin.getState(), store, admin.getUserStore(), user("Receptionist"));
        assertEquals("FAC-000001", new BillingController(receptionist)
                .issueInvoice(1, List.of(order.getWorkOrderId()), "Efectivo").getNumber());
    }

    @Test
    public void printableInvoiceShowsVatBreakdownAndIdentification() {
        WorkOrder order = completedOrder(1, 1, 4, 0, 0, "0", "5.00");
        ReportDocument printable = billing.toPrintable(billing.issueInvoice(1, List.of(order.getWorkOrderId()), "Efectivo"));
        assertEquals("Factura", printable.getTitle());
        List<String[]> totals = printable.getTotals();
        assertEquals("Subtotal sin IVA", totals.get(0)[0]);
        assertEquals("Descuento", totals.get(1)[0]);
        assertEquals("IVA 15 %", totals.get(totals.size() - 2)[0]);
        assertEquals("TOTAL", totals.get(totals.size() - 1)[0]);
        assertTrue(printable.getSections().get(0).getLines().stream().anyMatch(line -> line.contains("1710034065")));
        assertTrue(printable.getFooterNote().contains("SRI"));
    }
}
