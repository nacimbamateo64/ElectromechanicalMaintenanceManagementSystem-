package ec.edu.espe.electromechanicalmaintenancemanagementsystem.view;

import ec.edu.espe.electromechanicalmaintenancemanagementsystem.controller.*;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.*;
import javax.swing.table.DefaultTableModel;

/**
 * Matrix of permissions of each role (the same rules the controllers check).
 * <p>
 * Screen designed with the NetBeans GUI builder (FrmRolesPermissions.form). Every button only calls its
 * method; the logic of the module is in the methods of this class and in the controller.
 *
 * @author Nacimba Mateo, Group5, @ESPE
 */
public class FrmRolesPermissions extends ModuleForm {

    private DefaultTableModel model;

    public FrmRolesPermissions(AppContext context) {
        super(context);
        initComponents();
        configureComponents();
        loadPermissionMatrix();
    }

    /** Style that the designer cannot express (renderers of the Yes/No columns). */
    private void configureComponents() {

        model = UiKit.prepareTable(tblPermissions);
        UiKit.setWidths(tblPermissions, 300, 140, 140, 180);
        for (int i = 1; i < model.getColumnCount(); i++) {
            UiKit.statusColumn(tblPermissions, i);
        }
        lblCurrentUser.setText("<html>Usuario actual: <b>" + context.getCurrentUser().getDisplayName() + "</b> - Rol: <b>"
                + context.getCurrentUser().getRoleType().getLabel() + "</b>. Para cambiar el rol de una cuenta use "
                + "Administración &gt; Gestión de usuarios.</html>");
    }

    /** One row per permission and one column per role (Role enum). */
    private void loadPermissionMatrix() {
        model.setRowCount(0);
        for (Permission permission : Permission.values()) {
            Object[] row = new Object[Role.values().length + 1];
            row[0] = permission.getDescription();
            for (int i = 0; i < Role.values().length; i++) {
                row[i + 1] = Role.values()[i].allows(permission) ? "Sí" : "No";
            }
            model.addRow(row);
        }
        showRecordCount(lblRecordCount, model.getRowCount());
    }

    @Override
    public void refreshData() {
        // the matrix is fixed by the Role enum; nothing to reload
    }

    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        pnlHeader = new javax.swing.JPanel();
        pnlTitles = new javax.swing.JPanel();
        lblTitle = new javax.swing.JLabel();
        lblDescription = new javax.swing.JLabel();
        pnlRecordCountHolder = new javax.swing.JPanel();
        lblRecordCount = new javax.swing.JLabel();
        pnlRolesCard = new javax.swing.JPanel();
        lblCurrentUser = new javax.swing.JLabel();
        scrPermissions = new javax.swing.JScrollPane();
        tblPermissions = new javax.swing.JTable();

        setBackground(new java.awt.Color(243, 245, 248));
        setBorder(javax.swing.BorderFactory.createEmptyBorder(14, 18, 14, 18));
        setLayout(new java.awt.BorderLayout(0, 12));

        pnlHeader.setOpaque(false);
        pnlHeader.setLayout(new java.awt.BorderLayout());

        pnlTitles.setOpaque(false);
        pnlTitles.setLayout(new javax.swing.BoxLayout(pnlTitles, javax.swing.BoxLayout.Y_AXIS));

        lblTitle.setFont(new java.awt.Font("Segoe UI", 1, 20)); // NOI18N
        lblTitle.setForeground(new java.awt.Color(15, 31, 54));
        lblTitle.setText("Roles y permisos");
        pnlTitles.add(lblTitle);

        lblDescription.setForeground(new java.awt.Color(91, 103, 120));
        lblDescription.setText("Cada rol habilita menús y operaciones. Los controladores verifican estos permisos antes de cada acción.");
        pnlTitles.add(lblDescription);

        pnlHeader.add(pnlTitles, java.awt.BorderLayout.LINE_START);

        pnlRecordCountHolder.setOpaque(false);
        pnlRecordCountHolder.setLayout(new java.awt.BorderLayout());

        lblRecordCount.setBackground(new java.awt.Color(232, 237, 244));
        lblRecordCount.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        lblRecordCount.setForeground(new java.awt.Color(15, 31, 54));
        lblRecordCount.setText("0 registros");
        lblRecordCount.setBorder(javax.swing.BorderFactory.createEmptyBorder(4, 10, 4, 10));
        lblRecordCount.setOpaque(true);
        lblRecordCount.setVisible(false);
        pnlRecordCountHolder.add(lblRecordCount, java.awt.BorderLayout.PAGE_END);

        pnlHeader.add(pnlRecordCountHolder, java.awt.BorderLayout.LINE_END);

        add(pnlHeader, java.awt.BorderLayout.PAGE_START);

        pnlRolesCard.setBackground(new java.awt.Color(255, 255, 255));
        pnlRolesCard.setBorder(javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(220, 226, 234)), javax.swing.BorderFactory.createEmptyBorder(12, 14, 12, 14)));
        pnlRolesCard.setLayout(new java.awt.BorderLayout(0, 8));

        lblCurrentUser.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblCurrentUser.setForeground(new java.awt.Color(91, 103, 120));
        lblCurrentUser.setText("Usuario actual");
        pnlRolesCard.add(lblCurrentUser, java.awt.BorderLayout.PAGE_START);

        scrPermissions.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(220, 226, 234)));

        tblPermissions.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Permiso", "Administrador", "Técnico", "Recepcionista / Operador"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        scrPermissions.setViewportView(tblPermissions);

        pnlRolesCard.add(scrPermissions, java.awt.BorderLayout.CENTER);

        add(pnlRolesCard, java.awt.BorderLayout.CENTER);
    }// </editor-fold>//GEN-END:initComponents


    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JLabel lblCurrentUser;
    private javax.swing.JLabel lblDescription;
    private javax.swing.JLabel lblRecordCount;
    private javax.swing.JLabel lblTitle;
    private javax.swing.JPanel pnlHeader;
    private javax.swing.JPanel pnlRecordCountHolder;
    private javax.swing.JPanel pnlRolesCard;
    private javax.swing.JPanel pnlTitles;
    private javax.swing.JScrollPane scrPermissions;
    private javax.swing.JTable tblPermissions;
    // End of variables declaration//GEN-END:variables
}
