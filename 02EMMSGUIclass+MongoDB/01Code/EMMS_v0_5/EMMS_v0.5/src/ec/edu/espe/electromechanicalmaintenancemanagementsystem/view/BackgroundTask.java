package ec.edu.espe.electromechanicalmaintenancemanagementsystem.view;

import ec.edu.espe.electromechanicalmaintenancemanagementsystem.controller.PermissionDeniedException;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.DataAccessException;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Window;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;

/**
 * Runs an operation that may use the network (MongoDB Atlas) in a SwingWorker, so the window
 * does not freeze, and shows a clear message if it fails. The success callback runs on the EDT.
 */
public final class BackgroundTask {
    private static final Logger LOGGER = Logger.getLogger(BackgroundTask.class.getName());
    private static volatile Consumer<String> statusListener = text -> { };

    private BackgroundTask() {
    }

    /** FrmMain registers its status bar here. */
    public static void setStatusListener(Consumer<String> listener) {
        statusListener = listener == null ? text -> { } : listener;
    }

    public static <T> void run(Component parent, String busyMessage, Callable<T> work, Consumer<T> onSuccess) {
        run(parent, busyMessage, work, onSuccess, null);
    }

    public static <T> void run(Component parent, String busyMessage, Callable<T> work, Consumer<T> onSuccess,
            Runnable onFailure) {
        Window window = parent == null ? null : SwingUtilities.getWindowAncestor(parent);
        setBusy(window, true);
        statusListener.accept(busyMessage);
        new SwingWorker<T, Void>() {
            @Override
            protected T doInBackground() throws Exception {
                return work.call();
            }

            @Override
            protected void done() {
                setBusy(window, false);
                try {
                    T result = get();
                    statusListener.accept("Listo");
                    if (onSuccess != null) {
                        onSuccess.accept(result);
                    }
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    statusListener.accept("Operación interrumpida");
                } catch (ExecutionException exception) {
                    statusListener.accept("La operación no se completó");
                    showError(parent, exception.getCause());
                    if (onFailure != null) {
                        onFailure.run();
                    }
                }
            }
        }.execute();
    }

    /** Shows a message adapted to the kind of error. */
    public static void showError(Component parent, Throwable error) {
        if (error instanceof PermissionDeniedException) {
            JOptionPane.showMessageDialog(parent, error.getMessage(), "Permisos insuficientes", JOptionPane.WARNING_MESSAGE);
        } else if (error instanceof DataAccessException) {
            JOptionPane.showMessageDialog(parent, error.getMessage() + "\n\nLos cambios NO se guardaron. "
                    + "Revise su conexión e intente nuevamente.", "Error de conexión con MongoDB Atlas",
                    JOptionPane.ERROR_MESSAGE);
        } else if (error instanceof IllegalArgumentException) {
            JOptionPane.showMessageDialog(parent, error.getMessage(), "Datos no válidos", JOptionPane.WARNING_MESSAGE);
        } else if (error instanceof IllegalStateException) {
            JOptionPane.showMessageDialog(parent, error.getMessage(), "Operación no permitida", JOptionPane.WARNING_MESSAGE);
        } else {
            LOGGER.log(Level.SEVERE, "Error inesperado", error);
            JOptionPane.showMessageDialog(parent, "Ocurrió un error inesperado: " + error,
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private static void setBusy(Window window, boolean busy) {
        if (window != null) {
            window.setCursor(busy ? Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR) : Cursor.getDefaultCursor());
        }
    }
}
