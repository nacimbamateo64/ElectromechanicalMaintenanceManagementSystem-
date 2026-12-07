package ec.edu.espe.electromechanicalmaintenancemanagementsystem.view;

import ec.edu.espe.electromechanicalmaintenancemanagementsystem.controller.*;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.*;
import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.util.List;
import java.util.regex.Pattern;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;

/** Matrix of permissions of each role (the same rules the controllers check). */
public class PnlRolesPermissions extends ModulePanel {

    public PnlRolesPermissions(AppContext context) {
        super(context, "Roles y permisos", "Cada rol habilita menús y operaciones. Los controladores verifican estos permisos antes de cada acción.");
        String[] columns = new String[Role.values().length + 1];
        columns[0] = "Permiso";
        for (int i = 0; i < Role.values().length; i++) {
            columns[i + 1] = Role.values()[i].getLabel();
        }
        DefaultTableModel model = UiKit.readOnlyModel(columns);
        for (Permission permission : Permission.values()) {
            Object[] row = new Object[columns.length];
            row[0] = permission.getDescription();
            for (int i = 0; i < Role.values().length; i++) {
                row[i + 1] = Role.values()[i].allows(permission) ? "Sí" : "No";
            }
            model.addRow(row);
        }
        JTable table = UiKit.table(model);
        UiKit.setWidths(table, 300, 140, 140, 180);
        for (int i = 1; i < columns.length; i++) {
            UiKit.statusColumn(table, i);
        }
        JPanel card = UiKit.card();
        JLabel note = UiKit.label("<html>Usuario actual: <b>" + context.getCurrentUser().getDisplayName() + "</b> - Rol: <b>"
                + context.getCurrentUser().getRoleType().getLabel() + "</b>. Para cambiar el rol de una cuenta use "
                + "Administración &gt; Gestión de usuarios.</html>");
        card.add(note, BorderLayout.NORTH);
        card.add(UiKit.scroll(table), BorderLayout.CENTER);
        setContent(card);
        setRecordCount(model.getRowCount());
    }

    @Override
    public void refreshData() {
        // the matrix is fixed by the Role enum; nothing to reload
    }
}
