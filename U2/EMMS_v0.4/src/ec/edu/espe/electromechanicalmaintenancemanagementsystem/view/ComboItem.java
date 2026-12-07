package ec.edu.espe.electromechanicalmaintenancemanagementsystem.view;

import java.util.Objects;
import javax.swing.JComboBox;

/** Item of a JComboBox: numeric ID (or code) of a record plus the text shown to the user. */
public final class ComboItem {
    private final int id;
    private final String code;
    private final String label;

    public ComboItem(int id, String label) {
        this(id, String.valueOf(id), label);
    }

    public ComboItem(int id, String code, String label) {
        this.id = id;
        this.code = code;
        this.label = label;
    }

    public int getId() {
        return id;
    }

    public String getCode() {
        return code;
    }

    @Override
    public String toString() {
        return label;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof ComboItem item && item.id == id && Objects.equals(item.code, code);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, code);
    }

    /** ID of the selected item or 0 when nothing is selected. */
    public static int selectedId(JComboBox<ComboItem> combo) {
        Object selected = combo.getSelectedItem();
        return selected instanceof ComboItem item ? item.getId() : 0;
    }

    public static String selectedCode(JComboBox<ComboItem> combo) {
        Object selected = combo.getSelectedItem();
        return selected instanceof ComboItem item ? item.getCode() : "";
    }

    /** Selects the item with the given ID (if present). */
    public static void select(JComboBox<ComboItem> combo, int id) {
        for (int i = 0; i < combo.getItemCount(); i++) {
            if (combo.getItemAt(i).getId() == id) {
                combo.setSelectedIndex(i);
                return;
            }
        }
        combo.setSelectedIndex(combo.getItemCount() > 0 ? 0 : -1);
    }

    public static void selectCode(JComboBox<ComboItem> combo, String code) {
        for (int i = 0; i < combo.getItemCount(); i++) {
            if (combo.getItemAt(i).getCode().equalsIgnoreCase(code)) {
                combo.setSelectedIndex(i);
                return;
            }
        }
    }
}
