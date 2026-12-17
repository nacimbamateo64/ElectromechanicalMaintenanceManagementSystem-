package ec.edu.espe.electromechanicalmaintenancemanagementsystem.view;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Rectangle;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.Scrollable;

/**
 * Panel that always uses the width of its scroll pane (only vertical scrolling), so forms
 * adapt to 1366 x 768 screens without a horizontal scroll bar.
 */
public class ScrollablePanel extends JPanel implements Scrollable {

    /** Used by the forms of the GUI builder (custom creation code of the side form panel). */
    public ScrollablePanel() {
        super(new BorderLayout());
        setOpaque(false);
    }

    public ScrollablePanel(Component content) {
        super(new BorderLayout());
        setOpaque(false);
        add(content, BorderLayout.CENTER);
    }

    /** Wraps the content in a vertical-only scroll pane without border. */
    public static JScrollPane wrap(Component content) {
        JScrollPane scroll = new JScrollPane(new ScrollablePanel(content), JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setBorder(javax.swing.BorderFactory.createEmptyBorder());
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        scroll.getViewport().setOpaque(false);
        scroll.setOpaque(false);
        return scroll;
    }

    @Override
    public Dimension getPreferredScrollableViewportSize() {
        return getPreferredSize();
    }

    @Override
    public int getScrollableUnitIncrement(Rectangle visibleRect, int orientation, int direction) {
        return 16;
    }

    @Override
    public int getScrollableBlockIncrement(Rectangle visibleRect, int orientation, int direction) {
        return visibleRect.height - 32;
    }

    @Override
    public boolean getScrollableTracksViewportWidth() {
        return true;
    }

    @Override
    public boolean getScrollableTracksViewportHeight() {
        return getParent() != null && getParent().getHeight() > getPreferredSize().height;
    }
}
