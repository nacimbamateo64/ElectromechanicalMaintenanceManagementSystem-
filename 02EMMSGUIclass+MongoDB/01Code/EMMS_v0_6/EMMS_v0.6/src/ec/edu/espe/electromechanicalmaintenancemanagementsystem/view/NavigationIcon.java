package ec.edu.espe.electromechanicalmaintenancemanagementsystem.view;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import javax.swing.AbstractButton;
import javax.swing.Icon;

/**
 * Back, forward and refresh icons drawn with Java2D (no image files), so they are sharp at any
 * screen scale and use the colours of Theme. They imitate the buttons of Google Chrome: a thin
 * arrow, and a circular arrow for refresh; a soft circle appears behind them on mouse hover.
 */
public final class NavigationIcon implements Icon {

    /** Which symbol is drawn. */
    public enum Symbol {
        BACK, FORWARD, REFRESH
    }

    private static final int SIZE = 32;
    private static final float STROKE = 2.0f;

    private final Symbol symbol;
    private final Color color;
    private final Color circle;

    /**
     * @param symbol arrow or refresh symbol
     * @param color  colour of the lines
     * @param circle colour of the hover circle, or null for none
     */
    public NavigationIcon(Symbol symbol, Color color, Color circle) {
        this.symbol = symbol;
        this.color = color;
        this.circle = circle;
    }

    /**
     * Gives the button its four states: normal, hover (soft circle), pressed (stronger circle)
     * and disabled (grey, as the forward arrow of Chrome when there is no page ahead).
     */
    public static void install(AbstractButton button, Symbol symbol) {
        button.setText(null);
        button.setIcon(new NavigationIcon(symbol, Theme.WHITE, null));
        button.setRolloverIcon(new NavigationIcon(symbol, Theme.WHITE, Theme.NAVY_LIGHT));
        button.setPressedIcon(new NavigationIcon(symbol, Theme.WHITE, Theme.ACCENT.darker()));
        button.setDisabledIcon(new NavigationIcon(symbol, new Color(0x5E, 0x6B, 0x7D), null));
        button.setRolloverEnabled(true);
        button.setBorderPainted(false);
        button.setContentAreaFilled(false);
        button.setFocusPainted(false);
        button.setOpaque(false);
        button.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
    }

    @Override
    public void paintIcon(Component component, Graphics graphics, int x, int y) {
        Graphics2D g = (Graphics2D) graphics.create();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
            g.translate(x, y);
            if (circle != null) {
                g.setColor(circle);
                g.fill(new Ellipse2D.Double(0, 0, SIZE, SIZE));
            }
            g.setColor(color);
            g.setStroke(new BasicStroke(STROKE, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            double c = SIZE / 2.0;
            switch (symbol) {
                case BACK:
                    drawArrow(g, c, true);
                    break;
                case FORWARD:
                    drawArrow(g, c, false);
                    break;
                default:
                    drawRefresh(g, c);
                    break;
            }
        } finally {
            g.dispose();
        }
    }

    /** Horizontal line with an arrow head of two short strokes (like "←" / "→"). */
    private static void drawArrow(Graphics2D g, double c, boolean left) {
        double half = 7;
        double head = 5;
        double tip = left ? c - half : c + half;
        double tail = left ? c + half : c - half;
        double back = left ? tip + head : tip - head;
        g.draw(new Line2D.Double(tail, c, tip, c));
        Path2D.Double arrowHead = new Path2D.Double();
        arrowHead.moveTo(back, c - head);
        arrowHead.lineTo(tip, c);
        arrowHead.lineTo(back, c + head);
        g.draw(arrowHead);
    }

    /**
     * Circular arrow (clockwise) as in the browser: an arc open at the upper right and a small
     * filled triangle at its end. Drawn on a 24 x 24 grid scaled to the icon.
     */
    private static void drawRefresh(Graphics2D g, double c) {
        double scale = 0.8;
        Graphics2D grid = (Graphics2D) g.create();
        try {
            grid.translate(c - 12 * scale, c - 12 * scale);
            grid.scale(scale, scale);
            grid.setStroke(new BasicStroke(STROKE / (float) scale, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            grid.draw(new Arc2D.Double(5, 5, 14, 14, 45, 300, Arc2D.OPEN));
            Path2D.Double arrowHead = new Path2D.Double();
            arrowHead.moveTo(13.2, 10.2);
            arrowHead.lineTo(19.6, 10.2);
            arrowHead.lineTo(19.6, 3.8);
            arrowHead.closePath();
            grid.fill(arrowHead);
        } finally {
            grid.dispose();
        }
    }

    @Override
    public int getIconWidth() {
        return SIZE;
    }

    @Override
    public int getIconHeight() {
        return SIZE;
    }
}
