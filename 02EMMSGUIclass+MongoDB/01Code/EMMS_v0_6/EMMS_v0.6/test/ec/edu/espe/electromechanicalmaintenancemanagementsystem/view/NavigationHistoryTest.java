package ec.edu.espe.electromechanicalmaintenancemanagementsystem.view;

import org.junit.Test;
import static org.junit.Assert.*;

/** Back / Forward history of FrmMain: behaves like the history of a web browser. */
public class NavigationHistoryTest {

    @Test
    public void startsWithNothingToGoBackOrForward() {
        NavigationHistory history = new NavigationHistory();
        assertFalse(history.canGoBack());
        assertFalse(history.canGoForward());
        assertNull(history.back());
        assertNull(history.forward());
        history.visit("dashboard");
        assertFalse(history.canGoBack());
        assertEquals("dashboard", history.current());
    }

    @Test
    public void backAndForwardWalkThroughTheVisitedModules() {
        NavigationHistory history = new NavigationHistory();
        history.visit("dashboard");
        history.visit("clients");
        history.visit("workOrders");
        assertEquals("clients", history.back());
        assertEquals("dashboard", history.back());
        assertFalse(history.canGoBack());
        assertTrue(history.canGoForward());
        assertEquals("clients", history.forward());
        assertEquals("workOrders", history.forward());
        assertFalse(history.canGoForward());
    }

    @Test
    public void openingANewModuleClearsTheForwardHistory() {
        NavigationHistory history = new NavigationHistory();
        history.visit("dashboard");
        history.visit("clients");
        history.visit("parts");
        history.back();
        assertTrue(history.canGoForward());
        history.visit("invoices");
        assertFalse(history.canGoForward());
        assertEquals("clients", history.back());
    }

    @Test
    public void openingTheVisibleModuleAgainDoesNotDuplicateIt() {
        NavigationHistory history = new NavigationHistory();
        history.visit("dashboard");
        history.visit("clients");
        history.visit("clients");
        assertEquals(1, history.backSize());
        assertEquals("dashboard", history.back());
    }

    @Test
    public void keepsOnlyTheLastEntries() {
        NavigationHistory history = new NavigationHistory();
        for (int i = 0; i <= NavigationHistory.MAX_ENTRIES + 10; i++) {
            history.visit("module" + i);
        }
        assertEquals(NavigationHistory.MAX_ENTRIES, history.backSize());
    }

    @Test
    public void clearForgetsEverything() {
        NavigationHistory history = new NavigationHistory();
        history.visit("a");
        history.visit("b");
        history.back();
        history.clear();
        assertNull(history.current());
        assertFalse(history.canGoBack());
        assertFalse(history.canGoForward());
    }
}
