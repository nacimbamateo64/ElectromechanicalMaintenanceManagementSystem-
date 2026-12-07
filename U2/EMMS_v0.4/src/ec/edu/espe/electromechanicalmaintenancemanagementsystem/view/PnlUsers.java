package ec.edu.espe.electromechanicalmaintenancemanagementsystem.view;

import ec.edu.espe.electromechanicalmaintenancemanagementsystem.controller.*;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.*;
import java.awt.BorderLayout;
import java.util.List;
import java.util.concurrent.Callable;
import javax.swing.*;

/** Users and roles (administrators only). Passwords are saved as PBKDF2 hashes with salt. */
public class PnlUsers extends AbstractCrudPanel<AppUser> {
    private final UserController controller;
    private final JTextField txtUsername = UiKit.textField(16);
    private final JTextField txtFullName = UiKit.textField(16);
    private final JComboBox<Role> cmbRole = new JComboBox<>(Role.values());
    private final JComboBox<ComboItem> cmbTechnician = new JComboBox<>();
    private final JCheckBox chkActive = new JCheckBox("Usuario activo", true);
    private final JPasswordField txtPassword = new JPasswordField(16);
    private final JButton btnResetPassword = UiKit.button("Restablecer contraseña", UiKit.Kind.UPDATE);
    private List<AppUser> cache = new java.util.ArrayList<>();

    public PnlUsers(AppContext context) {
        super(context, "Gestión de usuarios", "Cuentas de acceso, rol asignado y vínculo con el técnico correspondiente.");
        this.controller = new UserController(context);
        chkActive.setOpaque(false);
        UiKit.styleInput(txtPassword);
        txtPassword.setBorder(txtUsername.getBorder());
        cmbRole.addActionListener(event -> cmbTechnician.setEnabled(cmbRole.getSelectedItem() == Role.TECHNICIAN));
        btnResetPassword.addActionListener(event -> resetPassword());
        buildLayout();
    }

    @Override
    protected String[] columns() {
        return new String[]{"Usuario", "Nombre completo", "Rol", "Técnico vinculado", "Estado"};
    }

    @Override
    protected Object[] toRow(AppUser user) {
        Technician technician = context.getState().findTechnician(user.getTechnicianId());
        return new Object[]{user.getUsername(), user.getFullName(), user.getRoleType().getLabel(),
            technician == null ? "-" : technician.getName(), user.isActive() ? "Activo" : "Inactivo"};
    }

    @Override
    protected void configureTable(JTable table) {
        UiKit.setWidths(table, 110, 200, 170, 160, 80);
        UiKit.statusColumn(table, 4);
    }

    @Override
    protected String[] filterOptions() {
        String[] options = new String[Role.values().length + 1];
        options[0] = "Todos";
        for (int i = 0; i < Role.values().length; i++) {
            options[i + 1] = Role.values()[i].getLabel();
        }
        return options;
    }

    @Override
    protected int filterColumn() {
        return 2;
    }

    @Override
    protected Object keyOf(AppUser user) {
        return user.getUsername();
    }

    @Override
    protected AppUser findByKey(Object key) {
        for (AppUser user : cache) {
            if (user.getUsername().equals(key)) {
                return user;
            }
        }
        return null;
    }

    @Override
    protected List<AppUser> loadAll() {
        cache = controller.getAll();
        return cache;
    }

    @Override
    protected List<AppUser> search(String term) {
        List<AppUser> result = new java.util.ArrayList<>();
        for (AppUser user : loadAll()) {
            if (Searchable.containsIgnoreCase(user.getUsername(), term) || Searchable.containsIgnoreCase(user.getFullName(), term)) {
                result.add(user);
            }
        }
        return result;
    }

    @Override
    public void refreshData() {
        cmbTechnician.removeAllItems();
        for (Technician technician : context.getState().technicians) {
            cmbTechnician.addItem(new ComboItem(technician.getTechnicianId(), technician.getName()));
        }
        super.refreshData();
    }

    @Override
    protected String formTitle() {
        return "Datos del usuario";
    }

    @Override
    protected JPanel buildForm() {
        JLabel note = UiKit.label("<html>La contraseña debe tener 8 caracteres o más, con letras y números. "
                + "Se guarda cifrada (PBKDF2 + salt).</html>");
        note.setFont(Theme.FONT_SMALL);
        return new UiKit.FormBuilder()
                .add("Usuario:", txtUsername)
                .add("Nombre completo:", txtFullName)
                .add("Rol:", cmbRole)
                .add("Técnico vinculado:", cmbTechnician)
                .add("Estado:", chkActive)
                .add("Contraseña:", txtPassword)
                .addFull(note)
                .addFull(btnResetPassword)
                .build();
    }

    @Override
    protected void fillForm(AppUser user) {
        txtUsername.setText(user.getUsername());
        txtUsername.setEditable(false);
        txtFullName.setText(user.getFullName());
        cmbRole.setSelectedItem(user.getRoleType());
        ComboItem.select(cmbTechnician, user.getTechnicianId());
        chkActive.setSelected(user.isActive());
        txtPassword.setText("");
    }

    @Override
    protected void clearFields() {
        txtUsername.setText("");
        txtUsername.setEditable(true);
        txtFullName.setText("");
        cmbRole.setSelectedItem(Role.RECEPTIONIST);
        chkActive.setSelected(true);
        txtPassword.setText("");
    }

    @Override
    protected void updateButtons() {
        super.updateButtons();
        btnResetPassword.setEnabled(getSelectedKey() != null);
    }

    @Override
    protected Callable<AppUser> createAction() {
        String username = txtUsername.getText();
        String fullName = txtFullName.getText();
        Role role = (Role) cmbRole.getSelectedItem();
        int technician = ComboItem.selectedId(cmbTechnician);
        char[] password = txtPassword.getPassword();
        txtPassword.setText("");
        return () -> controller.create(username, fullName, role, password, technician);
    }

    @Override
    protected Callable<AppUser> updateAction(Object key) {
        String fullName = txtFullName.getText();
        Role role = (Role) cmbRole.getSelectedItem();
        int technician = ComboItem.selectedId(cmbTechnician);
        boolean active = chkActive.isSelected();
        return () -> controller.update((String) key, fullName, role, active, technician);
    }

    @Override
    protected Callable<Void> deleteAction(Object key) {
        return () -> {
            controller.delete((String) key);
            return null;
        };
    }

    private void resetPassword() {
        Object key = getSelectedKey();
        char[] password = txtPassword.getPassword();
        txtPassword.setText("");
        if (key == null) {
            warn("Seleccione un usuario.");
            return;
        }
        if (password.length == 0) {
            warn("Escriba la nueva contraseña en el campo \"Contraseña\".");
            return;
        }
        runTask("Actualizando contraseña...", () -> {
            controller.resetPassword((String) key, password);
            return null;
        }, ignored -> info("La contraseña del usuario " + key + " fue restablecida."));
    }

    @Override
    protected String describe(AppUser user) {
        return "usuario " + user.getUsername() + " (" + user.getRoleType().getLabel() + ")";
    }
}
