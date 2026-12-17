package ec.edu.espe.electromechanicalmaintenancemanagementsystem.controller;

import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.*;
import java.math.BigDecimal;
import org.junit.Before;
import org.junit.Test;
import static org.junit.Assert.*;

/** Quotes and academic vouchers: only completed orders, no duplicates, sequential numbers. */
public class BillingServiceTest {
    private SystemState state;
    private WorkOrderService orders;
    private BillingService billing;
    private WorkOrder order;

    @Before
    public void setUp() {
        MaintenancePriceCatalog.replaceServices(MaintenancePriceCatalog.createDefaultServices());
        state = new SystemState();
        Client client = new Client(1, "Ana Torres", "0991111111", "Quito");
        Equipment motor = new Equipment(1, "Motor", "M-1", "Planta", "Operativo");
        client.addEquipment(motor);
        state.clients.add(client);
        state.equipments.add(motor);
        state.technicians.add(new Technician(1, "Marco", "Electromecánica", true));
        state.parts.add(new Part(1, "Contactor", 10, 22f, "Proveedor"));
        orders = new WorkOrderService(state, BillingCalculator.DEFAULT_VAT_RATE);
        billing = new BillingService(state);
        order = orders.createOrder(1, 1, 9, 1, "Medium", "");
        orders.addPart(order, 1, 1);
        orders.updateAdjustments(order, BigDecimal.ZERO, BigDecimal.ZERO, new BigDecimal("12"));
    }

    private void complete() {
        for (MaintenanceTask task : order.getTasks()) {
            orders.setTaskCompleted(order, task.getTaskId(), true);
        }
        orders.completeOrder(order);
    }

    @Test(expected = IllegalStateException.class)
    public void voucherRequiresCompletedOrder() {
        billing.issueVoucher(order, "Efectivo", "Admin");
    }

    @Test
    public void quoteCanBeCreatedForAnOpenOrder() {
        BillingDocument quote = billing.createQuote(order, "Admin");
        assertEquals("COT-000001", quote.getNumber());
        assertFalse(quote.isVoucher());
        assertFalse(order.hasVoucher());
    }

    @Test
    public void voucherCopiesLinesAndTotals() {
        complete();
        BillingDocument voucher = billing.issueVoucher(order, "Transferencia", "Admin");
        assertEquals("CMP-000001", voucher.getNumber());
        assertEquals(2, voucher.getLines().size());
        // 30.00 service + 22.00 part = 52.00 ; 12 % tax = 6.24 ; total 58.24
        assertEquals(new BigDecimal("58.24"), voucher.getTotal());
        assertEquals("CMP-000001", order.getVoucherNumber());
    }

    @Test
    public void secondVoucherForTheSameOrderIsRejected() {
        complete();
        billing.issueVoucher(order, "Efectivo", "Admin");
        try {
            billing.issueVoucher(order, "Efectivo", "Admin");
            fail("No deben generarse comprobantes duplicados");
        } catch (IllegalStateException expected) {
            assertEquals(1, state.billingDocuments.size());
        }
    }

    @Test
    public void numbersAreSequentialPerType() {
        billing.createQuote(order, "Admin");
        billing.createQuote(order, "Admin");
        assertEquals("COT-000003", billing.nextNumber(BillingDocument.TYPE_QUOTE));
        assertEquals("CMP-000001", billing.nextNumber(BillingDocument.TYPE_VOUCHER));
    }

    @Test
    public void printableVoucherSaysItIsNotAnSriInvoice() {
        complete();
        ReportDocument printable = ReportGenerator.billingDocument(billing.issueVoucher(order, "Efectivo", "Admin"));
        assertTrue(printable.getFooterNote().contains("SRI"));
        assertEquals("TOTAL", printable.getTotals().get(printable.getTotals().size() - 1)[0]);
    }
}
