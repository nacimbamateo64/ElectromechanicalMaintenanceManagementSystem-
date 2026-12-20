package ec.edu.espe.electromechanicalmaintenancemanagementsystem.view;

import ec.edu.espe.electromechanicalmaintenancemanagementsystem.controller.*;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.*;
import java.util.List;
import java.util.concurrent.Callable;
import javax.swing.table.DefaultTableModel;

/**
 * Electromechanical equipment module: each equipment belongs to one client.
 * <p>
 * Screen designed with the NetBeans GUI builder (FrmEquipment.form). Every button only calls its
 * method; the logic of the module is in the methods of this class and in the controller.
 *
 * @author Nacimba Mateo, Group5, @ESPE
 */
public class FrmEquipment extends ModuleForm {

    private final EquipmentController controller;
    private DefaultTableModel model;
    private Integer selectedKey;
    private boolean searching;

    public FrmEquipment(AppContext context) {
        super(context);
        this.controller = new EquipmentController(context);
        initComponents();
        configureComponents();
        startNewRecord();
    }

    /** Style and behaviour that the designer cannot express (hover colours, renderers, listeners). */
    private void configureComponents() {
        UiKit.styleButton(btnSearch, UiKit.Kind.SEARCH);
        UiKit.styleButton(btnShowAll, UiKit.Kind.NEUTRAL);
        UiKit.styleButton(btnRefresh, UiKit.Kind.PRIMARY);
        UiKit.styleButton(btnNew, UiKit.Kind.NEW);
        UiKit.styleButton(btnSave, UiKit.Kind.SAVE);
        UiKit.styleButton(btnUpdate, UiKit.Kind.UPDATE);
        UiKit.styleButton(btnDelete, UiKit.Kind.DELETE);
        UiKit.styleButton(btnClear, UiKit.Kind.NEUTRAL);
        model = UiKit.prepareTable(tblEquipment);
        UiKit.setWidths(tblEquipment, 50, 170, 110, 140, 120, 170, 70);
        UiKit.statusColumn(tblEquipment, 4);
        UiKit.styleFormScroll(scrForm);
        tblEquipment.getSelectionModel().addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting()) {
                showSelectedEquipment();
            }
        });
    }

    // ---------------------------------------------------------------- read all / find

    @Override
    public void refreshData() {
        loadOwnerCombo();
        Integer keep = selectedKey;
        String term = txtSearch.getText().trim();
        loadTable(searching && !term.isEmpty() ? searchEquipment(term) : controller.getAll());
        selectRowByKey(tblEquipment, keep);
    }

    /** Fills the table with the records and applies the filter of the combo. */
    private void loadTable(List<Equipment> records) {
        model.setRowCount(0);
        for (Equipment equipment : records) {
            model.addRow(new Object[]{equipment.getEquipmentId(), equipment.getName(), equipment.getSerialNumber(),
                equipment.getLocation(), equipment.getStatus(), ownerName(equipment),
                context.getState().findOrdersByEquipment(equipment.getEquipmentId()).size()});
        }
        applyFilter();
    }

    private void applyFilter() {
        applyTableFilter(tblEquipment, cmbFilter, 4);
        showRecordCount(lblRecordCount, tblEquipment.getRowCount());
    }

    private void findEquipment() {
        String term = txtSearch.getText().trim();
        searching = !term.isEmpty();
        List<Equipment> results = searching ? searchEquipment(term) : controller.getAll();
        loadTable(results);
        if (results.isEmpty()) {
            warn("No se encontraron registros que coincidan con \"" + term + "\".");
        }
    }

    private void showAllEquipment() {
        txtSearch.setText("");
        searching = false;
        cmbFilter.setSelectedIndex(0);
        loadTable(controller.getAll());
    }

    /** FIND by ID, name or other attributes. */
    private List<Equipment> searchEquipment(String term) {
        return controller.find(term);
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
        tblEquipment.clearSelection();
        selectedKey = null;
        clearFields();
        lblMode.setText("Nuevo registro (el ID se genera automáticamente)");
        updateButtons();
    }

    private void showSelectedEquipment() {
        Object key = selectedKey(tblEquipment);
        if (key == null) {
            selectedKey = null;
            updateButtons();
            return;
        }
        selectedKey = (Integer) key;
        Equipment equipment = findEquipment(selectedKey);
        if (equipment != null) {
            fillForm(equipment);
            lblMode.setText("Editando: " + describe(equipment));
        }
        updateButtons();
    }

    private Equipment findEquipment(Integer key) {
        return context.getState().findEquipment(key);
    }

    private void fillForm(Equipment equipment) {
        lblIdValue.setText(String.valueOf(equipment.getEquipmentId()));
        Client owner = controller.findOwner(equipment.getEquipmentId());
        if (owner != null) {
            ComboItem.select(cmbOwner, owner.getClientId());
        }
        txtName.setText(equipment.getName());
        txtSerial.setText(equipment.getSerialNumber());
        txtLocation.setText(equipment.getLocation());
        cmbStatus.setSelectedItem(equipment.getStatus());
        lblQrValue.setText(equipment.hasQrCode() ? equipment.getQrCode().getGenerateUrl() : "Se genera al guardar");
    }

    private void clearFields() {
        lblIdValue.setText("(automático)");
        txtName.setText("");
        txtSerial.setText("");
        txtLocation.setText("");
        cmbStatus.setSelectedIndex(0);
        lblQrValue.setText("Se genera al guardar");
    }

    // ---------------------------------------------------------------- create / update / delete

    private void saveEquipment() {
        Callable<Equipment> action;
        try {
            action = createAction();
        } catch (IllegalArgumentException exception) {
            BackgroundTask.showError(this, exception);
            return;
        }
        runTask("Guardando en MongoDB Atlas...", action, created -> {
            context.fireDataChanged();
            refreshData();
            selectRowByKey(tblEquipment, created.getEquipmentId());
            info("Registro creado correctamente: " + describe(created) + ".");
        });
    }

    /** Reads the form on the EDT and returns the CREATE operation to run in the background. */
    private Callable<Equipment> createAction() {
        int owner = ComboItem.selectedId(cmbOwner);
        String name = txtName.getText();
        String serial = txtSerial.getText();
        String location = txtLocation.getText();
        String status = (String) cmbStatus.getSelectedItem();
        return () -> controller.create(name, serial, location, status, owner);
    }

    private void updateEquipment() {
        if (selectedKey == null) {
            warn("Seleccione un registro de la tabla.");
            return;
        }
        Callable<Equipment> action;
        try {
            action = updateAction(selectedKey);
        } catch (IllegalArgumentException exception) {
            BackgroundTask.showError(this, exception);
            return;
        }
        Integer key = selectedKey;
        runTask("Actualizando en MongoDB Atlas...", action, updated -> {
            context.fireDataChanged();
            refreshData();
            selectRowByKey(tblEquipment, key);
            info("Registro actualizado correctamente: " + describe(updated) + ".");
        });
    }

    /** Reads the form on the EDT and returns the UPDATE operation to run in the background. */
    private Callable<Equipment> updateAction(Integer key) {
        int owner = ComboItem.selectedId(cmbOwner);
        String name = txtName.getText();
        String serial = txtSerial.getText();
        String location = txtLocation.getText();
        String status = (String) cmbStatus.getSelectedItem();
        return () -> controller.update(key, name, serial, location, status, owner);
    }

    private void deleteEquipment() {
        if (selectedKey == null) {
            warn("Seleccione un registro de la tabla.");
            return;
        }
        Equipment equipment = findEquipment(selectedKey);
        String name = equipment == null ? String.valueOf(selectedKey) : describe(equipment);
        if (!confirm("¿Desea eliminar " + name + "?\nEsta acción no se puede deshacer.", "Confirmar eliminación")) {
            return;
        }
        Integer key = selectedKey;
        runTask("Eliminando en MongoDB Atlas...", deleteAction(key), ignored -> {
            startNewRecord();
            context.fireDataChanged();
            refreshData();
            info("Registro eliminado: " + name + ".");
        });
    }

    /** Returns the DELETE operation to run in the background. */
    private Callable<Void> deleteAction(Integer key) {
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
    }

    private String describe(Equipment equipment) {
        return "equipo #" + equipment.getEquipmentId() + " (" + equipment.getName() + ")";
    }

    private boolean canCreate() {
        return context.can(Permission.MANAGE_EQUIPMENT);
    }

    private boolean canUpdate() {
        return context.can(Permission.MANAGE_EQUIPMENT);
    }

    private boolean canDelete() {
        return context.can(Permission.DELETE_RECORDS);
    }

    /** Clients that can own an equipment (keeps the selected one). */
    private void loadOwnerCombo() {
        ComboItem selected = (ComboItem) cmbOwner.getSelectedItem();
        cmbOwner.removeAllItems();
        for (Client client : context.getState().clients) {
            cmbOwner.addItem(new ComboItem(client.getClientId(), client.getClientId() + " - " + client.getName()));
        }
        if (selected != null) {
            ComboItem.select(cmbOwner, selected.getId());
        }
    }

    private String ownerName(Equipment equipment) {
        Client owner = controller.findOwner(equipment.getEquipmentId());
        return owner == null ? "Sin cliente" : owner.getName();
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
        scrEquipment = new javax.swing.JScrollPane();
        tblEquipment = new javax.swing.JTable();
        scrForm = new javax.swing.JScrollPane();
        pnlFormHolder = new ScrollablePanel();
        pnlFormCard = new javax.swing.JPanel();
        pnlFormHeader = new javax.swing.JPanel();
        lblFormTitle = new javax.swing.JLabel();
        lblMode = new javax.swing.JLabel();
        pnlFormStack = new javax.swing.JPanel();
        pnlFields = new javax.swing.JPanel();
        lblId = new javax.swing.JLabel();
        lblIdValue = new javax.swing.JLabel();
        lblOwner = new javax.swing.JLabel();
        cmbOwner = new javax.swing.JComboBox<>();
        lblName = new javax.swing.JLabel();
        txtName = new javax.swing.JTextField();
        lblSerial = new javax.swing.JLabel();
        txtSerial = new javax.swing.JTextField();
        lblLocation = new javax.swing.JLabel();
        txtLocation = new javax.swing.JTextField();
        lblStatus = new javax.swing.JLabel();
        cmbStatus = new javax.swing.JComboBox<>();
        lblQr = new javax.swing.JLabel();
        lblQrValue = new javax.swing.JLabel();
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
        lblTitle.setText("Equipos electromecánicos");
        pnlTitles.add(lblTitle);

        lblDescription.setForeground(new java.awt.Color(96, 106, 120));
        lblDescription.setText("Motores, bombas, generadores y demás equipos de cada cliente.");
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
        cmbFilter.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Todos", "Operativo", "En mantenimiento", "Fuera de servicio" }));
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

        scrEquipment.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(221, 225, 230)));

        tblEquipment.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "ID", "Equipo", "N.º de serie", "Ubicación", "Estado", "Cliente", "Órdenes"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false, false, false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        scrEquipment.setViewportView(tblEquipment);

        pnlTableCard.add(scrEquipment, java.awt.BorderLayout.CENTER);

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
        lblFormTitle.setText("Datos del equipo");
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

        lblId.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblId.setForeground(new java.awt.Color(96, 106, 120));
        lblId.setText("ID:");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 4, 10);
        pnlFields.add(lblId, gridBagConstraints);

        lblIdValue.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblIdValue.setForeground(new java.awt.Color(96, 106, 120));
        lblIdValue.setText("(automático)");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 4, 0);
        pnlFields.add(lblIdValue, gridBagConstraints);

        lblOwner.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblOwner.setForeground(new java.awt.Color(96, 106, 120));
        lblOwner.setText("Cliente propietario:");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 4, 10);
        pnlFields.add(lblOwner, gridBagConstraints);

        cmbOwner.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 4, 0);
        pnlFields.add(cmbOwner, gridBagConstraints);

        lblName.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblName.setForeground(new java.awt.Color(96, 106, 120));
        lblName.setText("Nombre:");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 2;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 4, 10);
        pnlFields.add(lblName, gridBagConstraints);

        txtName.setColumns(20);
        txtName.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        txtName.setForeground(new java.awt.Color(43, 47, 54));
        txtName.setBorder(javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(221, 225, 230)), javax.swing.BorderFactory.createEmptyBorder(5, 8, 5, 8)));
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 2;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 4, 0);
        pnlFields.add(txtName, gridBagConstraints);

        lblSerial.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblSerial.setForeground(new java.awt.Color(96, 106, 120));
        lblSerial.setText("N.º de serie:");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 3;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 4, 10);
        pnlFields.add(lblSerial, gridBagConstraints);

        txtSerial.setColumns(20);
        txtSerial.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        txtSerial.setForeground(new java.awt.Color(43, 47, 54));
        txtSerial.setBorder(javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(221, 225, 230)), javax.swing.BorderFactory.createEmptyBorder(5, 8, 5, 8)));
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 3;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 4, 0);
        pnlFields.add(txtSerial, gridBagConstraints);

        lblLocation.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblLocation.setForeground(new java.awt.Color(96, 106, 120));
        lblLocation.setText("Ubicación:");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 4;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 4, 10);
        pnlFields.add(lblLocation, gridBagConstraints);

        txtLocation.setColumns(20);
        txtLocation.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        txtLocation.setForeground(new java.awt.Color(43, 47, 54));
        txtLocation.setBorder(javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(221, 225, 230)), javax.swing.BorderFactory.createEmptyBorder(5, 8, 5, 8)));
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 4;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 4, 0);
        pnlFields.add(txtLocation, gridBagConstraints);

        lblStatus.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblStatus.setForeground(new java.awt.Color(96, 106, 120));
        lblStatus.setText("Estado:");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 5;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 4, 10);
        pnlFields.add(lblStatus, gridBagConstraints);

        cmbStatus.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        cmbStatus.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Operativo", "En mantenimiento", "Fuera de servicio" }));
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 5;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 4, 0);
        pnlFields.add(cmbStatus, gridBagConstraints);

        lblQr.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblQr.setForeground(new java.awt.Color(96, 106, 120));
        lblQr.setText("Código QR:");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 6;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 4, 10);
        pnlFields.add(lblQr, gridBagConstraints);

        lblQrValue.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblQrValue.setForeground(new java.awt.Color(96, 106, 120));
        lblQrValue.setText("-");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 6;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 4, 0);
        pnlFields.add(lblQrValue, gridBagConstraints);
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 7;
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
        btnSave.setToolTipText("Registrar un nuevo datos del equipo");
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
        findEquipment();
    }//GEN-LAST:event_txtSearchActionPerformed

    private void btnSearchActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnSearchActionPerformed
        findEquipment();
    }//GEN-LAST:event_btnSearchActionPerformed

    private void btnShowAllActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnShowAllActionPerformed
        showAllEquipment();
    }//GEN-LAST:event_btnShowAllActionPerformed

    private void cmbFilterActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_cmbFilterActionPerformed
        applyFilter();
    }//GEN-LAST:event_cmbFilterActionPerformed

    private void btnRefreshActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnRefreshActionPerformed
        reloadFromDatabase();
    }//GEN-LAST:event_btnRefreshActionPerformed

    private void btnNewActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnNewActionPerformed
        startNewRecord();
    }//GEN-LAST:event_btnNewActionPerformed

    private void btnSaveActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnSaveActionPerformed
        saveEquipment();
    }//GEN-LAST:event_btnSaveActionPerformed

    private void btnUpdateActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnUpdateActionPerformed
        updateEquipment();
    }//GEN-LAST:event_btnUpdateActionPerformed

    private void btnDeleteActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnDeleteActionPerformed
        deleteEquipment();
    }//GEN-LAST:event_btnDeleteActionPerformed

    private void btnClearActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnClearActionPerformed
        startNewRecord();
    }//GEN-LAST:event_btnClearActionPerformed

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnClear;
    private javax.swing.JButton btnDelete;
    private javax.swing.JButton btnNew;
    private javax.swing.JButton btnRefresh;
    private javax.swing.JButton btnSave;
    private javax.swing.JButton btnSearch;
    private javax.swing.JButton btnShowAll;
    private javax.swing.JButton btnUpdate;
    private javax.swing.JComboBox<String> cmbFilter;
    private javax.swing.JComboBox<ComboItem> cmbOwner;
    private javax.swing.JComboBox<String> cmbStatus;
    private javax.swing.JLabel lblDescription;
    private javax.swing.JLabel lblFieldsFiller;
    private javax.swing.JLabel lblFilter;
    private javax.swing.JLabel lblFormTitle;
    private javax.swing.JLabel lblId;
    private javax.swing.JLabel lblIdValue;
    private javax.swing.JLabel lblLocation;
    private javax.swing.JLabel lblMode;
    private javax.swing.JLabel lblName;
    private javax.swing.JLabel lblOwner;
    private javax.swing.JLabel lblQr;
    private javax.swing.JLabel lblQrValue;
    private javax.swing.JLabel lblRecordCount;
    private javax.swing.JLabel lblSearch;
    private javax.swing.JLabel lblSerial;
    private javax.swing.JLabel lblStatus;
    private javax.swing.JLabel lblTitle;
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
    private javax.swing.JScrollPane scrEquipment;
    private javax.swing.JScrollPane scrForm;
    private javax.swing.JTable tblEquipment;
    private javax.swing.JTextField txtLocation;
    private javax.swing.JTextField txtName;
    private javax.swing.JTextField txtSearch;
    private javax.swing.JTextField txtSerial;
    // End of variables declaration//GEN-END:variables
}
