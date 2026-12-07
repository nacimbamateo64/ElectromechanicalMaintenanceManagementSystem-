package ec.edu.espe.electromechanicalmaintenancemanagementsystem.view;

import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

/** Runs the same action for any change of a text field (used for live search and live totals). */
public final class SimpleDocumentListener implements DocumentListener {
    private final Runnable action;

    private SimpleDocumentListener(Runnable action) {
        this.action = action;
    }

    public static SimpleDocumentListener of(Runnable action) {
        return new SimpleDocumentListener(action);
    }

    @Override
    public void insertUpdate(DocumentEvent event) {
        action.run();
    }

    @Override
    public void removeUpdate(DocumentEvent event) {
        action.run();
    }

    @Override
    public void changedUpdate(DocumentEvent event) {
        action.run();
    }
}
