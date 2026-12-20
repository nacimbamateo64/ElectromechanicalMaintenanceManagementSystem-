package ec.edu.espe.electromechanicalmaintenancemanagementsystem.view;

/**
 * Navigation between the modules of FrmMain, as in a web browser. Any module (menu, dashboard,
 * indicators, buttons inside a module) opens another one with open(), and every call is
 * recorded in the history used by the Back / Forward buttons of the top bar.
 */
public interface Navigator {

    /** Opens a module and records it in the history (clears the "forward" history). */
    void open(String moduleKey);

    /** Goes back to the previous module (Alt + Left). Does nothing when there is none. */
    void back();

    /** Goes forward to the next module (Alt + Right). Does nothing when there is none. */
    void forward();

    /** Reads the data again from MongoDB and refreshes the visible module without leaving it (F5). */
    void refresh();

    boolean canGoBack();

    boolean canGoForward();
}
