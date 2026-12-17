package ec.edu.espe.electromechanicalmaintenancemanagementsystem.view;

import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.border.Border;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableRowSorter;

/**
 * Factory of the Swing components used by every module, so all screens share the same
 * colours, fonts, spacing and button meaning (New = blue, Save = green, Update = orange,
 * Delete = red, Clear/Cancel = gray).
 */
public final class UiKit {

    /** Meaning of a button; decides its colour. */
    public enum Kind {
        NEW(Theme.BLUE), SAVE(Theme.GREEN), SEARCH(Theme.BLUE), UPDATE(Theme.TEAL), DELETE(Theme.RED),
        NEUTRAL(Theme.GRAY), PRIMARY(Theme.NAVY_LIGHT), EXPORT(Theme.NAVY);

        private final Color color;

        Kind(Color color) {
            this.color = color;
        }
    }

    private UiKit() {
    }

    public static JButton button(String text, Kind kind) {
        JButton button = new JButton(text);
        styleButton(button, kind);
        return button;
    }

    /**
     * Gives a button designed in a form (NetBeans GUI builder) the EMMS look: colour of its
     * meaning, hand cursor, darker colour on hover and a soft colour when disabled.
     */
    public static void styleButton(JButton button, Kind kind) {
        Color base = kind.color;
        Color hover = base.darker();
        button.setFont(Theme.FONT_UI_BOLD);
        button.setForeground(Color.WHITE);
        button.setBackground(base);
        button.setFocusPainted(false);
        button.setBorderPainted(false);
        button.setContentAreaFilled(false);
        button.setOpaque(true);
        button.setBorder(BorderFactory.createEmptyBorder(7, 14, 7, 14));
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent event) {
                if (button.isEnabled()) {
                    button.setBackground(hover);
                }
            }

            @Override
            public void mouseExited(MouseEvent event) {
                button.setBackground(button.isEnabled() ? base : disabled(base));
            }
        });
        button.addPropertyChangeListener("enabled", event ->
                button.setBackground(button.isEnabled() ? base : disabled(base)));
        button.setBackground(button.isEnabled() ? base : disabled(base));
    }

    private static Color disabled(Color color) {
        return new Color((color.getRed() + 2 * 225) / 3, (color.getGreen() + 2 * 228) / 3, (color.getBlue() + 2 * 233) / 3);
    }

    public static JTextField textField(int columns) {
        JTextField field = new JTextField(columns);
        styleInput(field);
        return field;
    }

    public static void styleInput(JComponent component) {
        component.setFont(Theme.FONT_UI);
        component.setForeground(Theme.TEXT);
        if (component instanceof JTextField) {
            component.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(Theme.BORDER), BorderFactory.createEmptyBorder(5, 8, 5, 8)));
        }
    }

    public static JLabel label(String text) {
        JLabel label = new JLabel(text);
        label.setFont(Theme.FONT_UI);
        label.setForeground(Theme.TEXT_MUTED);
        return label;
    }

    public static JLabel sectionTitle(String text) {
        JLabel label = new JLabel(text);
        label.setFont(Theme.FONT_SECTION);
        label.setForeground(Theme.NAVY);
        label.setBorder(BorderFactory.createEmptyBorder(0, 0, 6, 0));
        return label;
    }

    /** White panel with a thin border used for forms and tables. */
    public static JPanel card() {
        JPanel panel = new JPanel(new java.awt.BorderLayout(0, 8));
        panel.setBackground(Theme.SURFACE);
        panel.setBorder(cardBorder());
        return panel;
    }

    public static Border cardBorder() {
        return BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(Theme.BORDER),
                BorderFactory.createEmptyBorder(12, 14, 12, 14));
    }

    public static JPanel buttonRow(Component... components) {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        row.setOpaque(false);
        for (Component component : components) {
            row.add(component);
        }
        return row;
    }

    /** Table model whose cells cannot be edited (editing is done in the form). */
    public static DefaultTableModel readOnlyModel(String... columns) {
        return new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }

            @Override
            public Class<?> getColumnClass(int column) {
                for (int row = 0; row < getRowCount(); row++) {
                    Object value = getValueAt(row, column);
                    if (value != null) {
                        return value instanceof Number ? value.getClass() : Object.class;
                    }
                }
                return Object.class;
            }
        };
    }

    /** JTable with the EMMS style: striped rows, light header, sorting by clicking the header. */
    public static JTable table(DefaultTableModel model) {
        JTable table = new JTable(model);
        styleTable(table, model);
        return table;
    }

    /**
     * Prepares a JTable designed in a form: keeps the column titles written in the designer,
     * makes the cells read-only, applies the EMMS style and returns the model to fill.
     */
    public static DefaultTableModel prepareTable(JTable table) {
        String[] columns = new String[table.getModel().getColumnCount()];
        for (int i = 0; i < columns.length; i++) {
            columns[i] = table.getModel().getColumnName(i);
        }
        DefaultTableModel model = readOnlyModel(columns);
        table.setModel(model);
        styleTable(table, model);
        if (table.getParent() instanceof javax.swing.JViewport viewport) {
            viewport.setBackground(Theme.SURFACE);
        }
        return model;
    }

    /**
     * Like prepareTable, but the FIRST column is a check box the user can tick (for example
     * "Facturar"); every other cell stays read-only.
     */
    public static DefaultTableModel prepareCheckTable(JTable table) {
        String[] columns = new String[table.getModel().getColumnCount()];
        for (int i = 0; i < columns.length; i++) {
            columns[i] = table.getModel().getColumnName(i);
        }
        DefaultTableModel model = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return column == 0;
            }

            @Override
            public Class<?> getColumnClass(int column) {
                if (column == 0) {
                    return Boolean.class;
                }
                return getRowCount() > 0 && getValueAt(0, column) instanceof Integer ? Integer.class : Object.class;
            }
        };
        table.setModel(model);
        styleTable(table, model);
        if (table.getParent() instanceof javax.swing.JViewport viewport) {
            viewport.setBackground(Theme.SURFACE);
        }
        return model;
    }

    private static void styleTable(JTable table, DefaultTableModel model) {
        table.setFont(Theme.FONT_UI);
        table.setRowHeight(28);
        table.setForeground(Theme.TEXT);
        table.setGridColor(Theme.BORDER);
        table.setShowVerticalLines(false);
        table.setFillsViewportHeight(true);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setSelectionBackground(Theme.SELECTION);
        table.setSelectionForeground(Theme.TEXT);
        table.setIntercellSpacing(new Dimension(0, 1));
        table.setAutoCreateRowSorter(false);
        table.setRowSorter(new TableRowSorter<>(model));
        JTableHeader header = table.getTableHeader();
        header.setReorderingAllowed(false);
        header.setPreferredSize(new Dimension(header.getPreferredSize().width, 32));
        header.setDefaultRenderer(new HeaderRenderer());
        table.setDefaultRenderer(Object.class, new StripedRenderer(SwingConstants.LEFT));
        table.setDefaultRenderer(Integer.class, new StripedRenderer(SwingConstants.RIGHT));
        table.setDefaultRenderer(Long.class, new StripedRenderer(SwingConstants.RIGHT));
    }

    /** Puts a new read-only model with other columns in a table (reports change their columns). */
    public static DefaultTableModel replaceModel(JTable table, String... columns) {
        DefaultTableModel model = readOnlyModel(columns);
        table.setModel(model);
        table.setRowSorter(new TableRowSorter<>(model));
        return model;
    }

    /** Scroll pane of a side form: vertical scrolling only, transparent, smooth wheel. */
    public static void styleFormScroll(JScrollPane scroll) {
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        scroll.getViewport().setOpaque(false);
    }

    /** Line on one side of a panel (header separators and accent of the indicators). */
    public static void addMatteBorder(JComponent component, int top, int left, int bottom, int right, Color color,
            boolean outside) {
        Border matte = BorderFactory.createMatteBorder(top, left, bottom, right, color);
        component.setBorder(outside ? BorderFactory.createCompoundBorder(matte, component.getBorder())
                : BorderFactory.createCompoundBorder(component.getBorder(), matte));
    }

    public static JScrollPane scroll(Component view) {
        JScrollPane scroll = new JScrollPane(view);
        scroll.setBorder(BorderFactory.createLineBorder(Theme.BORDER));
        scroll.getViewport().setBackground(Theme.SURFACE);
        return scroll;
    }

    /** Right aligned cells (money and quantities). */
    public static void alignRight(JTable table, int... columns) {
        for (int column : columns) {
            table.getColumnModel().getColumn(column).setCellRenderer(new StripedRenderer(SwingConstants.RIGHT));
        }
    }

    /** Sorts text such as "$1,234.50" or "3 de 4" by its numeric value. */
    public static void numericSorting(JTable table, int column) {
        @SuppressWarnings("unchecked")
        TableRowSorter<DefaultTableModel> sorter = (TableRowSorter<DefaultTableModel>) table.getRowSorter();
        sorter.setComparator(column, (a, b) -> Double.compare(numberOf(a), numberOf(b)));
    }

    private static double numberOf(Object value) {
        if (value instanceof Number number) {
            return number.doubleValue();
        }
        String text = String.valueOf(value);
        StringBuilder digits = new StringBuilder();
        for (char character : text.toCharArray()) {
            if (Character.isDigit(character) || character == '.' || (character == '-' && digits.length() == 0)) {
                digits.append(character);
            } else if (character == ' ' && digits.length() > 0) {
                break;
            }
        }
        try {
            return digits.length() == 0 ? 0 : Double.parseDouble(digits.toString());
        } catch (NumberFormatException exception) {
            return 0;
        }
    }

    public static void setWidths(JTable table, int... widths) {
        for (int i = 0; i < widths.length && i < table.getColumnCount(); i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }
    }

    /** Status column painted as a coloured label (Pendiente, En proceso, Completada...). */
    public static void statusColumn(JTable table, int column) {
        table.getColumnModel().getColumn(column).setCellRenderer(new StatusRenderer());
    }

    // ------------------------------------------------------------------ form layout helper

    /** Builds label + field rows with GridBagLayout so forms are always aligned. */
    public static final class FormBuilder {
        private final JPanel panel = new JPanel(new GridBagLayout());
        private int row;

        public FormBuilder() {
            panel.setOpaque(false);
        }

        public FormBuilder add(String label, Component field) {
            GridBagConstraints left = new GridBagConstraints();
            left.gridx = 0;
            left.gridy = row;
            left.anchor = GridBagConstraints.WEST;
            left.insets = new Insets(4, 0, 4, 10);
            panel.add(label(label), left);
            GridBagConstraints right = new GridBagConstraints();
            right.gridx = 1;
            right.gridy = row++;
            right.weightx = 1;
            right.fill = GridBagConstraints.HORIZONTAL;
            right.insets = new Insets(4, 0, 4, 0);
            panel.add(field, right);
            return this;
        }

        /** Component that uses the whole width (titles, notes, button rows). */
        public FormBuilder addFull(Component component) {
            GridBagConstraints constraints = new GridBagConstraints();
            constraints.gridx = 0;
            constraints.gridy = row++;
            constraints.gridwidth = 2;
            constraints.weightx = 1;
            constraints.fill = GridBagConstraints.HORIZONTAL;
            constraints.insets = new Insets(6, 0, 4, 0);
            panel.add(component, constraints);
            return this;
        }

        public JPanel build() {
            GridBagConstraints filler = new GridBagConstraints();
            filler.gridx = 0;
            filler.gridy = row;
            filler.weighty = 1;
            panel.add(new JLabel(), filler);
            return panel;
        }
    }

    // ------------------------------------------------------------------ renderers

    static final class HeaderRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean selected, boolean focus,
                int row, int column) {
            super.getTableCellRendererComponent(table, value, false, false, row, column);
            setFont(Theme.FONT_UI_BOLD);
            setBackground(Theme.TABLE_HEADER);
            setForeground(Theme.NAVY);
            setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(0, 0, 1, 1, Theme.BORDER),
                    BorderFactory.createEmptyBorder(0, 8, 0, 8)));
            return this;
        }
    }

    static class StripedRenderer extends DefaultTableCellRenderer {
        private final int alignment;

        StripedRenderer(int alignment) {
            this.alignment = alignment;
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean selected, boolean focus,
                int row, int column) {
            super.getTableCellRendererComponent(table, value, selected, false, row, column);
            setHorizontalAlignment(alignment);
            setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 8));
            if (!selected) {
                setBackground(row % 2 == 0 ? Theme.SURFACE : Theme.TABLE_STRIPE);
                setForeground(Theme.TEXT);
            }
            return this;
        }
    }

    static final class StatusRenderer extends StripedRenderer {
        StatusRenderer() {
            super(SwingConstants.CENTER);
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean selected, boolean focus,
                int row, int column) {
            super.getTableCellRendererComponent(table, value, selected, false, row, column);
            Color[] colors = statusColors(String.valueOf(value));
            if (colors != null) {
                setForeground(colors[1]);
                if (!selected) {
                    setBackground(colors[0]);
                }
                setFont(Theme.FONT_UI_BOLD);
            }
            return this;
        }
    }

    /** Background and text colour of a status label, or null for neutral values. */
    public static Color[] statusColors(String status) {
        switch (status) {
            case "Pendiente":
            case "Stock bajo":
            case "Media":
            case "Medio":
            case "Ocupado":
                return new Color[]{Theme.STATUS_PENDING_BG, Theme.STATUS_PENDING_FG};
            case "En proceso":
            case "Cotización (proforma)":
                return new Color[]{Theme.STATUS_PROGRESS_BG, Theme.STATUS_PROGRESS_FG};
            case "Completada":
            case "Disponible":
            case "Atendida":
            case "Activo":
            case "Operativo":
            case "Comprobante académico":
            case "Sí":
            case "Baja":
            case "Bajo":
                return new Color[]{Theme.STATUS_DONE_BG, Theme.STATUS_DONE_FG};
            case "Cancelada":
            case "Inactivo":
            case "No":
                return new Color[]{Theme.STATUS_CANCEL_BG, Theme.STATUS_CANCEL_FG};
            case "Agotado":
            case "Alta":
            case "Alto":
            case "Fuera de servicio":
                return new Color[]{Theme.STATUS_ALERT_BG, Theme.STATUS_ALERT_FG};
            default:
                return null;
        }
    }
}
