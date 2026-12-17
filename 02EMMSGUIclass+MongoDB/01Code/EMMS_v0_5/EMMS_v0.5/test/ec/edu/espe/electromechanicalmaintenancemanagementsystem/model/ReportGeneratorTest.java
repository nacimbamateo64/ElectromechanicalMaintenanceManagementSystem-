package ec.edu.espe.electromechanicalmaintenancemanagementsystem.model;

import ec.edu.espe.electromechanicalmaintenancemanagementsystem.controller.BillingCalculator;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.Before;
import org.junit.Test;
import static org.junit.Assert.*;

/** Reports with real data and filters (status, dates, text) and calculated totals. */
public class ReportGeneratorTest {
    private SystemState state;
    private ReportGenerator generator;

    @Before
    public void setUp() {
        MaintenancePriceCatalog.replaceServices(MaintenancePriceCatalog.createDefaultServices());
        state = new SystemState();
        Client ana = new Client(1, "Ana Torres", "0991111111", "Quito");
        Client luis = new Client(2, "Luis Vega", "0992222222", "Cuenca");
        Equipment motor = new Equipment(1, "Motor", "M-1", "Planta", "Operativo");
        Equipment pump = new Equipment(2, "Bomba", "B-1", "Reservorio", "Operativo");
        ana.addEquipment(motor);
        luis.addEquipment(pump);
        state.clients.add(ana);
        state.clients.add(luis);
        state.equipments.add(motor);
        state.equipments.add(pump);
        state.technicians.add(new Technician(1, "Marco", "Electromecánica", true));
        state.technicians.add(new Technician(2, "Lucía", "Electricidad", true));
        Part low = new Part(1, "Capacitor", 2, 9.80f, "ElectroAndina");
        low.setMinimumStock(5);
        state.parts.add(low);
        state.parts.add(new Part(2, "Rodamiento", 20, 8.50f, "Rodamientos Quito"));
        WorkOrderService service = new WorkOrderService(state, new java.math.BigDecimal("15.00"));
        WorkOrder first = service.createOrder(1, 1, 3, 1, "Low", "");
        for (MaintenanceTask task : first.getTasks()) {
            service.setTaskCompleted(first, task.getTaskId(), true);
        }
        service.completeOrder(first);
        service.createOrder(2, 2, 6, 2, "High", "");
        BillingCalculator.refreshAll(state); // the controller calculates the totals after loading
        generator = new ReportGenerator(state);
    }

    @Test
    public void workOrdersReportFiltersByStatus() {
        ReportDocument all = generator.generate(ReportType.WORK_ORDERS, ReportFilter.none());
        ReportDocument completed = generator.generate(ReportType.WORK_ORDERS,
                new ReportFilter(null, null, "Completada", ""));
        assertEquals(2, all.getRows().size());
        assertEquals(1, completed.getRows().size());
        assertEquals("Completada", completed.getRows().get(0)[6]);
    }

    @Test
    public void dateRangeExcludesOrdersOutsideTheRange() {
        LocalDate tomorrow = LocalDate.now().plusDays(1);
        ReportDocument future = generator.generate(ReportType.WORK_ORDERS, new ReportFilter(tomorrow, tomorrow.plusDays(5), null, ""));
        assertEquals(0, future.getRows().size());
    }

    @Test(expected = IllegalArgumentException.class)
    public void invalidRangeIsRejected() {
        new ReportFilter(LocalDate.now(), LocalDate.now().minusDays(1), null, "");
    }

    @Test
    public void textSearchFiltersClients() {
        ReportDocument report = generator.generate(ReportType.CLIENTS, new ReportFilter(null, null, null, "luis"));
        assertEquals(1, report.getRows().size());
        assertEquals("Luis Vega", report.getRows().get(0)[1]);
    }

    @Test
    public void inventoryReportShowsStockStatusAndTotalValue() {
        ReportDocument report = generator.generate(ReportType.INVENTORY, new ReportFilter(null, null, "Stock bajo", ""));
        assertEquals(1, report.getRows().size());
        assertEquals("REP-001", report.getRows().get(0)[0]);
        ReportDocument all = generator.generate(ReportType.INVENTORY, ReportFilter.none());
        String[] totalValue = all.getTotals().get(2);
        assertEquals("$189.60", totalValue[1]);
    }

    @Test
    public void clientAnalysisUsesTheSpendingAnalyzer() {
        ReportDocument report = generator.generate(ReportType.CLIENT_ANALYSIS, ReportFilter.none());
        assertEquals(2, report.getRows().size());
        String biggest = report.getTotals().get(3)[1];
        assertTrue(biggest.startsWith("Luis Vega"));
    }

    @Test
    public void totalsOfWorkOrdersExcludeCancelledOrders() {
        WorkOrder pending = state.findOrder(2);
        new WorkOrderService(state, new java.math.BigDecimal("15.00")).cancelOrder(pending);
        ReportDocument report = generator.generate(ReportType.WORK_ORDERS, ReportFilter.none());
        BigDecimal expected = state.findOrder(1).calculateBillableTotal();
        assertEquals(ReportGenerator.money(expected), report.getTotals().get(2)[1]);
    }
}
