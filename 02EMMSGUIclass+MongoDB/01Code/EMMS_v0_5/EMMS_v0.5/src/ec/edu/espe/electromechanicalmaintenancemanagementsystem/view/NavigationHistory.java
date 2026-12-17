package ec.edu.espe.electromechanicalmaintenancemanagementsystem.view;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * Browser-like history of the modules visited in FrmMain (two stacks, as Back/Forward in
 * Google Chrome):
 * <ul>
 * <li>visit(key): the current module goes to the "back" stack and the "forward" stack is cleared.</li>
 * <li>back(): the current module goes to the "forward" stack and the previous one becomes current.</li>
 * <li>forward(): the opposite of back().</li>
 * </ul>
 * Opening the module that is already visible does not add a new entry. It has no Swing code,
 * so the unit tests can check it directly.
 */
public final class NavigationHistory {
    /** Oldest entries are forgotten after this many modules (like a browser tab). */
    public static final int MAX_ENTRIES = 50;

    private final Deque<String> backStack = new ArrayDeque<>();
    private final Deque<String> forwardStack = new ArrayDeque<>();
    private String current;

    /** Records that the user opened a module from the menu, the dashboard or an indicator. */
    public void visit(String key) {
        if (key == null || key.equals(current)) {
            return;
        }
        if (current != null) {
            backStack.push(current);
            while (backStack.size() > MAX_ENTRIES) {
                backStack.removeLast();
            }
        }
        current = key;
        forwardStack.clear();
    }

    public boolean canGoBack() {
        return !backStack.isEmpty();
    }

    public boolean canGoForward() {
        return !forwardStack.isEmpty();
    }

    /** Moves one step back and returns the module to show, or null when there is nowhere to go. */
    public String back() {
        if (!canGoBack()) {
            return null;
        }
        forwardStack.push(current);
        current = backStack.pop();
        return current;
    }

    /** Moves one step forward and returns the module to show, or null when there is nowhere to go. */
    public String forward() {
        if (!canGoForward()) {
            return null;
        }
        backStack.push(current);
        current = forwardStack.pop();
        return current;
    }

    /** Module currently visible, or null before the first visit. */
    public String current() {
        return current;
    }

    /** Forgets everything (used when the session data is loaded again from scratch). */
    public void clear() {
        backStack.clear();
        forwardStack.clear();
        current = null;
    }

    public int backSize() {
        return backStack.size();
    }

    public int forwardSize() {
        return forwardStack.size();
    }
}
