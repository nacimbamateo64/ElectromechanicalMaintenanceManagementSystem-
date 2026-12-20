package ec.edu.espe.electromechanicalmaintenancemanagementsystem.view;

import ec.edu.espe.electromechanicalmaintenancemanagementsystem.controller.*;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.*;
import java.util.List;
import java.util.concurrent.Callable;
import javax.swing.table.DefaultTableModel;

/**
 * Users and roles (administrators only). Passwords are saved as PBKDF2 hashes with salt.
 * <p>
 * Screen designed with the NetBeans GUI builder (FrmUsers.form). Every button only calls its
 * method; the logic of the module is in the methods of this class and in the controller.
 *
 * @author Nacimba Mateo, Group5, @ESPE
 */
public class FrmUsers extends ModuleForm {

    private final UserController controller;
    private DefaultTableModel model;
    private String selectedKey;
    private boolean searching;

    private List<AppUser> cache = new java.util.ArrayList<>();

    public FrmUsers(AppContext context) {
        super(context);
        this.controller = new UserController(context);
        initComponents();
        configureComponents();
        startNewRecord();
    }

    /** Style and behaviour that the designer cannot express (hover colours, renderers, listeners). */
    private void configureComponents() {
        UiKit.styleButton(btnSearch, UiKit.Kind.SEARCH);
        UiKit.styleButton(btnShowAll, UiKit.Kind.NEUTRAL);
        UiKit.styleButton(btnRefresh, UiKit.Kind.PRIMARY);
        UiKit.styleButton(btnResetPassword, UiKit.Kind.UPDATE);
        UiKit.styleButton(btnNew, UiKit.Kind.NEW);
        UiKit.styleButton(btnSave, UiKit.Kind.SAVE);
        UiKit.styleButton(btnUpdate, UiKit.Kind.UPDATE);
        UiKit.styleButton(btnDelete, UiKit.Kind.DELETE);
        UiKit.styleButton(btnClear, UiKit.Kind.NEUTRAL);
        model = UiKit.prepareTable(tblUsers);
        UiKit.setWidths(tblUsers, 110, 200, 170, 160, 80);
        UiKit.statusColumn(tblUsers, 4);
        cmbRole.setModel(new javax.swing.DefaultComboBoxModel<>(Role.values()));
        UiKit.styleFormScroll(scrForm);
        tblUsers.getSelectionModel().addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting()) {
                showSelectedUser();
            }
        });
    }

    // ---------------------------------------------------------------- read all / find

    @Override
    public void refreshData() {
        loadTechnicianCombo();
        String keep = selectedKey;
        String term = txtSearch.getText().trim();
        loadTable(searching && !term.isEmpty() ? searchUsers(term) : loadAllUsers());
        selectRowByKey(tblUsers, keep);
    }

    /** Fills the table with the records and applies the filter of the combo. */
    private void loadTable(List<AppUser> records) {
        model.setRowCount(0);
        for (AppUser user : records) {
            model.addRow(new Object[]{user.getUsername(), user.getFullName(), user.getRoleType().getLabel(),
                linkedTechnicianName(user), user.isActive() ? "Activo" : "Inactivo"});
        }
        applyFilter();
    }

    private void applyFilter() {
        applyTableFilter(tblUsers, cmbFilter, 2);
        showRecordCount(lblRecordCount, tblUsers.getRowCount());
    }

    private void findUsers() {
        String term = txtSearch.getText().trim();
        searching = !term.isEmpty();
        List<AppUser> results = searching ? searchUsers(term) : loadAllUsers();
        loadTable(results);
        if (results.isEmpty()) {
            warn("No se encontraron registros que coincidan con \"" + term + "\".");
        }
    }

    private void showAllUsers() {
        txtSearch.setText("");
        searching = false;
        cmbFilter.setSelectedIndex(0);
        loadTable(loadAllUsers());
    }

    /** FIND by ID, name or other attributes. */
    private List<AppUser> searchUsers(String term) {
        List<AppUser> result = new java.util.ArrayList<>();
        for (AppUser user : loadAllUsers()) {
            if (Searchable.containsIgnoreCase(user.getUsername(), term) || Searchable.containsIgnoreCase(user.getFullName(), term)) {
                result.add(user);
            }
        }
        return result;
    }

    private void reloadFromDatabase() {
        runTask("Leyendo datos desde MongoDB Atlas...", () -> {
            context.reload();
            return null;
        }, ignored -> {
            context.fireDataChanged();
            refreshData();
        });
    }

    // ---------------------------------------------------------------- form

    private void startNewRecord() {
        tblUsers.clearSelection();
        selectedKey = null;
        clearFields();
        lblMode.setText("Nuevo registro (el ID se genera automáticamente)");
        updateButtons();
    }

    private void showSelectedUser() {
        Object key = selectedKey(tblUsers);
        if (key == null) {
            selectedKey = null;
            updateButtons();
            return;
        }
        selectedKey = (String) key;
        AppUser user = findUser(selectedKey);
        if (user != null) {
            fillForm(user);
            lblMode.setText("Editando: " + describe(user));
        }
        updateButtons();
    }

    private AppUser findUser(String key) {
        for (AppUser user : cache) {
            if (user.getUsername().equals(key)) {
                return user;
            }
        }
        return null;
    }

    private void fillForm(AppUser user) {
        txtUsername.setText(user.getUsername());
        txtUsername.setEditable(false);
        txtFullName.setText(user.getFullName());
        cmbRole.setSelectedItem(user.getRoleType());
        ComboItem.select(cmbTechnician, user.getTechnicianId());
        chkActive.setSelected(user.isActive());
        pwdPassword.setText("");
    }

    private void clearFields() {
        txtUsername.setText("");
        txtUsername.setEditable(true);
        txtFullName.setText("");
        cmbRole.setSelectedItem(Role.RECEPTIONIST);
        chkActive.setSelected(true);
        pwdPassword.setText("");
    }

    // ---------------------------------------------------------------- create / update / delete

    private void saveUser() {
        Callable<AppUser> action;
        try {
            action = createAction();
        } catch (IllegalArgumentException exception) {
            BackgroundTask.showError(this, exception);
            return;
        }
        runTask("Guardando en MongoDB Atlas...", action, created -> {
            context.fireDataChanged();
            refreshData();
            selectRowByKey(tblUsers, created.getUsername());
            info("Registro creado correctamente: " + describe(created) + ".");
        });
    }

    /** Reads the form on the EDT and returns the CREATE operation to run in the background. */
    private Callable<AppUser> createAction() {
        String username = txtUsername.getText();
        String fullName = txtFullName.getText();
        Role role = (Role) cmbRole.getSelectedItem();
        int technician = ComboItem.selectedId(cmbTechnician);
        char[] password = pwdPassword.getPassword();
        pwdPassword.setText("");
        return () -> controller.create(username, fullName, role, password, technician);
    }

    private void updateUser() {
        if (selectedKey == null) {
            warn("Seleccione un registro de la tabla.");
            return;
        }
        Callable<AppUser> action;
        try {
            action = updateAction(selectedKey);
        } catch (IllegalArgumentException exception) {
            BackgroundTask.showError(this, exception);
            return;
        }
        String key = selectedKey;
        runTask("Actualizando en MongoDB Atlas...", action, updated -> {
            context.fireDataChanged();
            refreshData();
            selectRowByKey(tblUsers, key);
            info("Registro actualizado correctamente: " + describe(updated) + ".");
        });
    }

    /** Reads the form on the EDT and returns the UPDATE operation to run in the background. */
    private Callable<AppUser> updateAction(String key) {
        String fullName = txtFullName.getText();
        Role role = (Role) cmbRole.getSelectedItem();
        int technician = ComboItem.selectedId(cmbTechnician);
        boolean active = chkActive.isSelected();
        return () -> controller.update(key, fullName, role, active, technician);
    }

    private void deleteUser() {
        if (selectedKey == null) {
            warn("Seleccione un registro de la tabla.");
            return;
        }
        AppUser user = findUser(selectedKey);
        String name = user == null ? String.valueOf(selectedKey) : describe(user);
        if (!confirm("¿Desea eliminar " + name + "?\nEsta acción no se puede deshacer.", "Confirmar eliminación")) {
            return;
        }
        String key = selectedKey;
        runTask("Eliminando en MongoDB Atlas...", deleteAction(key), ignored -> {
            startNewRecord();
            context.fireDataChanged();
            refreshData();
            info("Registro eliminado: " + name + ".");
        });
    }

    /** Returns the DELETE operation to run in the background. */
    private Callable<Void> deleteAction(String key) {
        return () -> {
            controller.delete(key);
            return null;
        };
    }

    /** Edit and delete buttons are only enabled with a selected row and the right permission. */
    private void updateButtons() {
        boolean selected = selectedKey != null;
        btnNew.setEnabled(canCreate());
        btnSave.setEnabled(canCreate() && !selected);
        btnUpdate.setEnabled(canUpdate() && selected);
        btnDelete.setEnabled(canDelete() && selected);
        btnResetPassword.setEnabled(selected);
    }

    private String describe(AppUser user) {
        return "usuario " + user.getUsername() + " (" + user.getRoleType().getLabel() + ")";
    }

    private boolean canCreate() {
        return true;
    }

    private boolean canUpdate() {
        return true;
    }

    private boolean canDelete() {
        return true;
    }

    /** READ ALL (the list is kept to find the selected user). */
    private List<AppUser> loadAllUsers() {
        cache = controller.getAll();
        return cache;
    }

    private String linkedTechnicianName(AppUser user) {
        Technician technician = context.getState().findTechnician(user.getTechnicianId());
        return technician == null ? "-" : technician.getName();
    }

    private void loadTechnicianCombo() {
        cmbTechnician.removeAllItems();
        for (Technician technician : context.getState().technicians) {
            cmbTechnician.addItem(new ComboItem(technician.getTechnicianId(), technician.getName()));
        }
    }

    /** Only users with the Technician role are linked to a technician. */
    private void updateTechnicianCombo() {
        cmbTechnician.setEnabled(cmbRole.getSelectedItem() == Role.TECHNICIAN);
    }

    private void resetPassword() {
        String key = selectedKey;
        char[] password = pwdPassword.getPassword();
        pwdPassword.setText("");
        if (key == null) {
            warn("Seleccione un usuario.");
            return;
        }
        if (password.length == 0) {
            warn("Escriba la nueva contraseña en el campo \"Contraseña\".");
            return;
        }
        runTask("Actualizando contraseña...", () -> {
            controller.resetPassword(key, password);
            return null;
        }, ignored -> info("La contraseña del usuario " + key + " fue restablecida."));
    }

    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {
        java.awt.GridBagConstraints gridBagConstraints;

        pnlHeader = new javax.swing.JPanel();
        pnlTitles = new javax.swing.JPanel();
        lblTitle = new javax.swing.JLabel();
        lblDescription = new javax.swing.JLabel();
        pnlRecordCountHolder = new javax.swing.JPanel();
        lblRecordCount = new javax.swing.JLabel();
        pnlBody = new javax.swing.JPanel();
        pnlTableCard = new javax.swing.JPanel();
        pnlToolbar = new javax.swing.JPanel();
        pnlSearchBar = new javax.swing.JPanel();
        lblSearch = new javax.swing.JLabel();
        txtSearch = new javax.swing.JTextField();
        btnSearch = new javax.swing.JButton();
        btnShowAll = new javax.swing.JButton();
        lblFilter = new javax.swing.JLabel();
        cmbFilter = new javax.swing.JComboBox<>();
        pnlRefreshBar = new javax.swing.JPanel();
        btnRefresh = new javax.swing.JButton();
        scrUsers = new javax.swing.JScrollPane();
        tblUsers = new javax.swing.JTable();
        scrForm = new javax.swing.JScrollPane();
        pnlFormHolder = new ScrollablePanel();
        pnlFormCard = new javax.swing.JPanel();
        pnlFormHeader = new javax.swing.JPanel();
        lblFormTitle = new javax.swing.JLabel();
        lblMode = new javax.swing.JLabel();
        pnlFormStack = new javax.swing.JPanel();
        pnlFields = new javax.swing.JPanel();
        lblUsername = new javax.swing.JLabel();
        txtUsername = new javax.swing.JTextField();
        lblFullName = new javax.swing.JLabel();
        txtFullName = new javax.swing.JTextField();
        lblRole = new javax.swing.JLabel();
        cmbRole = new javax.swing.JComboBox<>();
        lblTechnician = new javax.swing.JLabel();
        cmbTechnician = new javax.swing.JComboBox<>();
        lblActive = new javax.swing.JLabel();
        chkActive = new javax.swing.JCheckBox();
        lblPassword = new javax.swing.JLabel();
        pwdPassword = new javax.swing.JPasswordField();
        lblPasswordNote = new javax.swing.JLabel();
        btnResetPassword = new javax.swing.JButton();
        lblFieldsFiller = new javax.swing.JLabel();
        pnlFormBelow = new javax.swing.JPanel();
        pnlFormSouth = new javax.swing.JPanel();
        pnlCrudButtons = new javax.swing.JPanel();
        btnNew = new javax.swing.JButton();
        btnSave = new javax.swing.JButton();
        btnUpdate = new javax.swing.JButton();
        btnDelete = new javax.swing.JButton();
        btnClear = new javax.swing.JButton();

        setBackground(new java.awt.Color(244, 245, 247));
        setBorder(javax.swing.BorderFactory.createEmptyBorder(14, 18, 14, 18));
        setLayout(new java.awt.BorderLayout(0, 12));

        pnlHeader.setOpaque(false);
        pnlHeader.setLayout(new java.awt.BorderLayout());

        pnlTitles.setOpaque(false);
        pnlTitles.setLayout(new javax.swing.BoxLayout(pnlTitles, javax.swing.BoxLayout.Y_AXIS));

        lblTitle.setFont(new java.awt.Font("Segoe UI", 1, 20)); // NOI18N
        lblTitle.setForeground(new java.awt.Color(30, 43, 60));
        lblTitle.setText("Gestión de usuarios");
        pnlTitles.add(lblTitle);

        lblDescription.setForeground(new java.awt.Color(96, 106, 120));
        lblDescription.setText("Cuentas de acceso, rol asignado y vínculo con el técnico correspondiente.");
        pnlTitles.add(lblDescription);

        pnlHeader.add(pnlTitles, java.awt.BorderLayout.LINE_START);

        pnlRecordCountHolder.setOpaque(false);
        pnlRecordCountHolder.setLayout(new java.awt.BorderLayout());

        lblRecordCount.setBackground(new java.awt.Color(236, 239, 243));
        lblRecordCount.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        lblRecordCount.setForeground(new java.awt.Color(30, 43, 60));
        lblRecordCount.setText("0 registros");
        lblRecordCount.setBorder(javax.swing.BorderFactory.createEmptyBorder(4, 10, 4, 10));
        lblRecordCount.setOpaque(true);
        lblRecordCount.setVisible(false);
        pnlRecordCountHolder.add(lblRecordCount, java.awt.BorderLayout.PAGE_END);

        pnlHeader.add(pnlRecordCountHolder, java.awt.BorderLayout.LINE_END);

        add(pnlHeader, java.awt.BorderLayout.PAGE_START);

        pnlBody.setOpaque(false);
        pnlBody.setLayout(new java.awt.BorderLayout(12, 0));

        pnlTableCard.setBackground(new java.awt.Color(255, 255, 255));
        pnlTableCard.setBorder(javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(221, 225, 230)), javax.swing.BorderFactory.createEmptyBorder(12, 14, 12, 14)));
        pnlTableCard.setLayout(new java.awt.BorderLayout(0, 8));

        pnlToolbar.setOpaque(false);
        pnlToolbar.setLayout(new java.awt.BorderLayout());

        pnlSearchBar.setOpaque(false);
        pnlSearchBar.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 6, 0));

        lblSearch.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblSearch.setForeground(new java.awt.Color(96, 106, 120));
        lblSearch.setText("Buscar:");
        pnlSearchBar.add(lblSearch);

        txtSearch.setColumns(18);
        txtSearch.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        txtSearch.setForeground(new java.awt.Color(43, 47, 54));
        txtSearch.setBorder(javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(221, 225, 230)), javax.swing.BorderFactory.createEmptyBorder(5, 8, 5, 8)));
        txtSearch.addActionListener(this::txtSearchActionPerformed);
        pnlSearchBar.add(txtSearch);

        btnSearch.setBackground(new java.awt.Color(74, 103, 133));
        btnSearch.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        btnSearch.setForeground(new java.awt.Color(255, 255, 255));
        btnSearch.setText("Buscar");
        btnSearch.setBorder(javax.swing.BorderFactory.createEmptyBorder(7, 14, 7, 14));
        btnSearch.setBorderPainted(false);
        btnSearch.setContentAreaFilled(false);
        btnSearch.setFocusPainted(false);
        btnSearch.setOpaque(true);
        btnSearch.addActionListener(this::btnSearchActionPerformed);
        pnlSearchBar.add(btnSearch);

        btnShowAll.setBackground(new java.awt.Color(115, 123, 135));
        btnShowAll.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        btnShowAll.setForeground(new java.awt.Color(255, 255, 255));
        btnShowAll.setText("Mostrar todos");
        btnShowAll.setBorder(javax.swing.BorderFactory.createEmptyBorder(7, 14, 7, 14));
        btnShowAll.setBorderPainted(false);
        btnShowAll.setContentAreaFilled(false);
        btnShowAll.setFocusPainted(false);
        btnShowAll.setOpaque(true);
        btnShowAll.addActionListener(this::btnShowAllActionPerformed);
        pnlSearchBar.add(btnShowAll);

        lblFilter.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblFilter.setForeground(new java.awt.Color(96, 106, 120));
        lblFilter.setText("  Filtro:");
        pnlSearchBar.add(lblFilter);

        cmbFilter.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        cmbFilter.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Todos", "Administrador", "Técnico", "Recepcionista / Operador" }));
        cmbFilter.addActionListener(this::cmbFilterActionPerformed);
        pnlSearchBar.add(cmbFilter);

        pnlToolbar.add(pnlSearchBar, java.awt.BorderLayout.LINE_START);

        pnlRefreshBar.setOpaque(false);
        pnlRefreshBar.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 6, 0));

        btnRefresh.setBackground(new java.awt.Color(43, 58, 78));
        btnRefresh.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        btnRefresh.setForeground(new java.awt.Color(255, 255, 255));
        btnRefresh.setText("Refrescar");
        btnRefresh.setBorder(javax.swing.BorderFactory.createEmptyBorder(7, 14, 7, 14));
        btnRefresh.setBorderPainted(false);
        btnRefresh.setContentAreaFilled(false);
        btnRefresh.setFocusPainted(false);
        btnRefresh.setOpaque(true);
        btnRefresh.setToolTipText("Volver a leer los datos desde MongoDB Atlas");
        btnRefresh.addActionListener(this::btnRefreshActionPerformed);
        pnlRefreshBar.add(btnRefresh);

        pnlToolbar.add(pnlRefreshBar, java.awt.BorderLayout.LINE_END);

        pnlTableCard.add(pnlToolbar, java.awt.BorderLayout.PAGE_START);

        scrUsers.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(221, 225, 230)));

        tblUsers.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Usuario", "Nombre completo", "Rol", "Técnico vinculado", "Estado"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        scrUsers.setViewportView(tblUsers);

        pnlTableCard.add(scrUsers, java.awt.BorderLayout.CENTER);

        pnlBody.add(pnlTableCard, java.awt.BorderLayout.CENTER);

        scrForm.setBorder(javax.swing.BorderFactory.createEmptyBorder(0, 0, 0, 0));
        scrForm.setHorizontalScrollBarPolicy(javax.swing.ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scrForm.setOpaque(false);
        scrForm.setPreferredSize(new java.awt.Dimension(380, 10));

        pnlFormHolder.setOpaque(false);
        pnlFormHolder.setLayout(new java.awt.BorderLayout());

        pnlFormCard.setBackground(new java.awt.Color(255, 255, 255));
        pnlFormCard.setBorder(javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(221, 225, 230)), javax.swing.BorderFactory.createEmptyBorder(12, 14, 12, 14)));
        pnlFormCard.setLayout(new java.awt.BorderLayout(0, 8));

        pnlFormHeader.setOpaque(false);
        pnlFormHeader.setLayout(new java.awt.GridLayout(2, 1, 0, 0));

        lblFormTitle.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        lblFormTitle.setForeground(new java.awt.Color(30, 43, 60));
        lblFormTitle.setText("Datos del usuario");
        lblFormTitle.setBorder(javax.swing.BorderFactory.createEmptyBorder(0, 0, 6, 0));
        pnlFormHeader.add(lblFormTitle);

        lblMode.setForeground(new java.awt.Color(96, 106, 120));
        lblMode.setText("Nuevo registro (el ID se genera automáticamente)");
        pnlFormHeader.add(lblMode);

        pnlFormCard.add(pnlFormHeader, java.awt.BorderLayout.PAGE_START);

        pnlFormStack.setOpaque(false);
        pnlFormStack.setLayout(new java.awt.BorderLayout(0, 10));

        pnlFields.setOpaque(false);
        pnlFields.setLayout(new java.awt.GridBagLayout());

        lblUsername.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblUsername.setForeground(new java.awt.Color(96, 106, 120));
        lblUsername.setText("Usuario:");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 4, 10);
        pnlFields.add(lblUsername, gridBagConstraints);

        txtUsername.setColumns(16);
        txtUsername.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        txtUsername.setForeground(new java.awt.Color(43, 47, 54));
        txtUsername.setBorder(javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(221, 225, 230)), javax.swing.BorderFactory.createEmptyBorder(5, 8, 5, 8)));
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 4, 0);
        pnlFields.add(txtUsername, gridBagConstraints);

        lblFullName.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblFullName.setForeground(new java.awt.Color(96, 106, 120));
        lblFullName.setText("Nombre completo:");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 4, 10);
        pnlFields.add(lblFullName, gridBagConstraints);

        txtFullName.setColumns(16);
        txtFullName.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        txtFullName.setForeground(new java.awt.Color(43, 47, 54));
        txtFullName.setBorder(javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(221, 225, 230)), javax.swing.BorderFactory.createEmptyBorder(5, 8, 5, 8)));
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 4, 0);
        pnlFields.add(txtFullName, gridBagConstraints);

        lblRole.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblRole.setForeground(new java.awt.Color(96, 106, 120));
        lblRole.setText("Rol:");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 2;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 4, 10);
        pnlFields.add(lblRole, gridBagConstraints);

        cmbRole.addActionListener(this::cmbRoleActionPerformed);
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 2;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 4, 0);
        pnlFields.add(cmbRole, gridBagConstraints);

        lblTechnician.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblTechnician.setForeground(new java.awt.Color(96, 106, 120));
        lblTechnician.setText("Técnico vinculado:");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 3;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 4, 10);
        pnlFields.add(lblTechnician, gridBagConstraints);
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 3;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 4, 0);
        pnlFields.add(cmbTechnician, gridBagConstraints);

        lblActive.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblActive.setForeground(new java.awt.Color(96, 106, 120));
        lblActive.setText("Estado:");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 4;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 4, 10);
        pnlFields.add(lblActive, gridBagConstraints);

        chkActive.setText("Usuario activo");
        chkActive.setSelected(true);
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 4;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 4, 0);
        pnlFields.add(chkActive, gridBagConstraints);

        lblPassword.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblPassword.setForeground(new java.awt.Color(96, 106, 120));
        lblPassword.setText("Contraseña:");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 5;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 4, 10);
        pnlFields.add(lblPassword, gridBagConstraints);

        pwdPassword.setColumns(16);
        pwdPassword.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        pwdPassword.setForeground(new java.awt.Color(43, 47, 54));
        pwdPassword.setBorder(javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(221, 225, 230)), javax.swing.BorderFactory.createEmptyBorder(5, 8, 5, 8)));
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 5;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 4, 0);
        pnlFields.add(pwdPassword, gridBagConstraints);

        lblPasswordNote.setForeground(new java.awt.Color(96, 106, 120));
        lblPasswordNote.setText("<html>La contraseña debe tener 8 caracteres o más, con letras y números. Se guarda cifrada (PBKDF2 + salt).</html>");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 6;
        gridBagConstraints.gridwidth = 2;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(6, 0, 4, 0);
        pnlFields.add(lblPasswordNote, gridBagConstraints);

        btnResetPassword.setBackground(new java.awt.Color(79, 124, 130));
        btnResetPassword.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        btnResetPassword.setForeground(new java.awt.Color(255, 255, 255));
        btnResetPassword.setText("Restablecer contraseña");
        btnResetPassword.setBorder(javax.swing.BorderFactory.createEmptyBorder(7, 14, 7, 14));
        btnResetPassword.setBorderPainted(false);
        btnResetPassword.setContentAreaFilled(false);
        btnResetPassword.setFocusPainted(false);
        btnResetPassword.setOpaque(true);
        btnResetPassword.addActionListener(this::btnResetPasswordActionPerformed);
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 7;
        gridBagConstraints.gridwidth = 2;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(6, 0, 4, 0);
        pnlFields.add(btnResetPassword, gridBagConstraints);
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 8;
        gridBagConstraints.weighty = 1.0;
        pnlFields.add(lblFieldsFiller, gridBagConstraints);

        pnlFormStack.add(pnlFields, java.awt.BorderLayout.PAGE_START);

        pnlFormBelow.setOpaque(false);
        pnlFormBelow.setLayout(new java.awt.BorderLayout());

        pnlFormSouth.setOpaque(false);
        pnlFormSouth.setLayout(new java.awt.BorderLayout(0, 10));

        pnlCrudButtons.setOpaque(false);
        pnlCrudButtons.setLayout(new java.awt.GridLayout(0, 3, 6, 6));

        btnNew.setBackground(new java.awt.Color(74, 103, 133));
        btnNew.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        btnNew.setForeground(new java.awt.Color(255, 255, 255));
        btnNew.setText("Nuevo");
        btnNew.setBorder(javax.swing.BorderFactory.createEmptyBorder(7, 14, 7, 14));
        btnNew.setBorderPainted(false);
        btnNew.setContentAreaFilled(false);
        btnNew.setFocusPainted(false);
        btnNew.setOpaque(true);
        btnNew.setToolTipText("Preparar el formulario para un nuevo registro");
        btnNew.addActionListener(this::btnNewActionPerformed);
        pnlCrudButtons.add(btnNew);

        btnSave.setBackground(new java.awt.Color(78, 122, 98));
        btnSave.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        btnSave.setForeground(new java.awt.Color(255, 255, 255));
        btnSave.setText("Guardar");
        btnSave.setBorder(javax.swing.BorderFactory.createEmptyBorder(7, 14, 7, 14));
        btnSave.setBorderPainted(false);
        btnSave.setContentAreaFilled(false);
        btnSave.setFocusPainted(false);
        btnSave.setOpaque(true);
        btnSave.setToolTipText("Registrar un nuevo datos del usuario");
        btnSave.addActionListener(this::btnSaveActionPerformed);
        pnlCrudButtons.add(btnSave);

        btnUpdate.setBackground(new java.awt.Color(79, 124, 130));
        btnUpdate.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        btnUpdate.setForeground(new java.awt.Color(255, 255, 255));
        btnUpdate.setText("Actualizar");
        btnUpdate.setBorder(javax.swing.BorderFactory.createEmptyBorder(7, 14, 7, 14));
        btnUpdate.setBorderPainted(false);
        btnUpdate.setContentAreaFilled(false);
        btnUpdate.setFocusPainted(false);
        btnUpdate.setOpaque(true);
        btnUpdate.setToolTipText("Guardar los cambios del registro seleccionado");
        btnUpdate.addActionListener(this::btnUpdateActionPerformed);
        pnlCrudButtons.add(btnUpdate);

        btnDelete.setBackground(new java.awt.Color(154, 75, 72));
        btnDelete.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        btnDelete.setForeground(new java.awt.Color(255, 255, 255));
        btnDelete.setText("Eliminar");
        btnDelete.setBorder(javax.swing.BorderFactory.createEmptyBorder(7, 14, 7, 14));
        btnDelete.setBorderPainted(false);
        btnDelete.setContentAreaFilled(false);
        btnDelete.setFocusPainted(false);
        btnDelete.setOpaque(true);
        btnDelete.setToolTipText("Eliminar el registro seleccionado");
        btnDelete.addActionListener(this::btnDeleteActionPerformed);
        pnlCrudButtons.add(btnDelete);

        btnClear.setBackground(new java.awt.Color(115, 123, 135));
        btnClear.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        btnClear.setForeground(new java.awt.Color(255, 255, 255));
        btnClear.setText("Limpiar");
        btnClear.setBorder(javax.swing.BorderFactory.createEmptyBorder(7, 14, 7, 14));
        btnClear.setBorderPainted(false);
        btnClear.setContentAreaFilled(false);
        btnClear.setFocusPainted(false);
        btnClear.setOpaque(true);
        btnClear.addActionListener(this::btnClearActionPerformed);
        pnlCrudButtons.add(btnClear);

        pnlFormSouth.add(pnlCrudButtons, java.awt.BorderLayout.PAGE_START);

        pnlFormBelow.add(pnlFormSouth, java.awt.BorderLayout.PAGE_START);

        pnlFormStack.add(pnlFormBelow, java.awt.BorderLayout.CENTER);

        pnlFormCard.add(pnlFormStack, java.awt.BorderLayout.CENTER);

        pnlFormHolder.add(pnlFormCard, java.awt.BorderLayout.CENTER);

        scrForm.setViewportView(pnlFormHolder);

        pnlBody.add(scrForm, java.awt.BorderLayout.LINE_END);

        add(pnlBody, java.awt.BorderLayout.CENTER);
    }// </editor-fold>//GEN-END:initComponents

    private void txtSearchActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_txtSearchActionPerformed
        findUsers();
    }//GEN-LAST:event_txtSearchActionPerformed

    private void btnSearchActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnSearchActionPerformed
        findUsers();
    }//GEN-LAST:event_btnSearchActionPerformed

    private void btnShowAllActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnShowAllActionPerformed
        showAllUsers();
    }//GEN-LAST:event_btnShowAllActionPerformed

    private void cmbFilterActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_cmbFilterActionPerformed
        applyFilter();
    }//GEN-LAST:event_cmbFilterActionPerformed

    private void btnRefreshActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnRefreshActionPerformed
        reloadFromDatabase();
    }//GEN-LAST:event_btnRefreshActionPerformed

    private void cmbRoleActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_cmbRoleActionPerformed
        updateTechnicianCombo();
    }//GEN-LAST:event_cmbRoleActionPerformed

    private void btnResetPasswordActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnResetPasswordActionPerformed
        resetPassword();
    }//GEN-LAST:event_btnResetPasswordActionPerformed

    private void btnNewActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnNewActionPerformed
        startNewRecord();
    }//GEN-LAST:event_btnNewActionPerformed

    private void btnSaveActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnSaveActionPerformed
        saveUser();
    }//GEN-LAST:event_btnSaveActionPerformed

    private void btnUpdateActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnUpdateActionPerformed
        updateUser();
    }//GEN-LAST:event_btnUpdateActionPerformed

    private void btnDeleteActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnDeleteActionPerformed
        deleteUser();
    }//GEN-LAST:event_btnDeleteActionPerformed

    private void btnClearActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnClearActionPerformed
        startNewRecord();
    }//GEN-LAST:event_btnClearActionPerformed

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnClear;
    private javax.swing.JButton btnDelete;
    private javax.swing.JButton btnNew;
    private javax.swing.JButton btnRefresh;
    private javax.swing.JButton btnResetPassword;
    private javax.swing.JButton btnSave;
    private javax.swing.JButton btnSearch;
    private javax.swing.JButton btnShowAll;
    private javax.swing.JButton btnUpdate;
    private javax.swing.JCheckBox chkActive;
    private javax.swing.JComboBox<String> cmbFilter;
    private javax.swing.JComboBox<Role> cmbRole;
    private javax.swing.JComboBox<ComboItem> cmbTechnician;
    private javax.swing.JLabel lblActive;
    private javax.swing.JLabel lblDescription;
    private javax.swing.JLabel lblFieldsFiller;
    private javax.swing.JLabel lblFilter;
    private javax.swing.JLabel lblFormTitle;
    private javax.swing.JLabel lblFullName;
    private javax.swing.JLabel lblMode;
    private javax.swing.JLabel lblPassword;
    private javax.swing.JLabel lblPasswordNote;
    private javax.swing.JLabel lblRecordCount;
    private javax.swing.JLabel lblRole;
    private javax.swing.JLabel lblSearch;
    private javax.swing.JLabel lblTechnician;
    private javax.swing.JLabel lblTitle;
    private javax.swing.JLabel lblUsername;
    private javax.swing.JPanel pnlBody;
    private javax.swing.JPanel pnlCrudButtons;
    private javax.swing.JPanel pnlFields;
    private javax.swing.JPanel pnlFormBelow;
    private javax.swing.JPanel pnlFormCard;
    private javax.swing.JPanel pnlFormHeader;
    private javax.swing.JPanel pnlFormHolder;
    private javax.swing.JPanel pnlFormSouth;
    private javax.swing.JPanel pnlFormStack;
    private javax.swing.JPanel pnlHeader;
    private javax.swing.JPanel pnlRecordCountHolder;
    private javax.swing.JPanel pnlRefreshBar;
    private javax.swing.JPanel pnlSearchBar;
    private javax.swing.JPanel pnlTableCard;
    private javax.swing.JPanel pnlTitles;
    private javax.swing.JPanel pnlToolbar;
    private javax.swing.JPasswordField pwdPassword;
    private javax.swing.JScrollPane scrForm;
    private javax.swing.JScrollPane scrUsers;
    private javax.swing.JTable tblUsers;
    private javax.swing.JTextField txtFullName;
    private javax.swing.JTextField txtSearch;
    private javax.swing.JTextField txtUsername;
    // End of variables declaration//GEN-END:variables
}
