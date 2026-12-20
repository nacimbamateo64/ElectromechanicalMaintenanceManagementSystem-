package ec.edu.espe.electromechanicalmaintenancemanagementsystem.view;

import ec.edu.espe.electromechanicalmaintenancemanagementsystem.utils.InputValidator;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.controller.*;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.*;
import java.util.List;
import java.util.concurrent.Callable;
import javax.swing.table.DefaultTableModel;

/**
 * Inventory module: spare parts CRUD, stock control (entries and exits) and low-stock view.
 * Stock only changes through movements or when a work order is completed.
 * <p>
 * Screen designed with the NetBeans GUI builder (FrmParts.form). Every button only calls its
 * method; the logic of the module is in the methods of this class and in the controller.
 *
 * @author Nacimba Mateo, Group5, @ESPE
 */
public class FrmParts extends ModuleForm {

    private final PartController controller;
    private DefaultTableModel model;
    private Integer selectedKey;
    private boolean searching;

    public FrmParts(AppContext context) {
        super(context);
        this.controller = new PartController(context);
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
        UiKit.styleButton(btnRegisterMovement, UiKit.Kind.UPDATE);
        model = UiKit.prepareTable(tblParts);
        UiKit.setWidths(tblParts, 40, 75, 170, 140, 75, 65, 75, 95, 110, 105);
        UiKit.alignRight(tblParts, 7, 8);
        UiKit.numericSorting(tblParts, 7);
        UiKit.numericSorting(tblParts, 8);
        UiKit.statusColumn(tblParts, 9);
        UiKit.addMatteBorder(pnlStockMovement, 1, 0, 0, 0, Theme.BORDER, true);
        UiKit.styleFormScroll(scrForm);
        tblParts.getSelectionModel().addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting()) {
                showSelectedPart();
            }
        });
    }

    // ---------------------------------------------------------------- read all / find

    @Override
    public void refreshData() {
        Integer keep = selectedKey;
        String term = txtSearch.getText().trim();
        loadTable(searching && !term.isEmpty() ? searchParts(term) : controller.getAll());
        selectRowByKey(tblParts, keep);
    }

    /** Fills the table with the records and applies the filter of the combo. */
    private void loadTable(List<Part> records) {
        model.setRowCount(0);
        for (Part part : records) {
            model.addRow(new Object[]{part.getPartId(), ReportGenerator.partCode(part), part.getName(), part.getSupplier(),
                part.getStockQuantity(), part.getMinimumStock(), controller.reservedUnits(part.getPartId()),
                ReportGenerator.money(part.getUnitPrice()), ReportGenerator.money(part.calculatePrice()),
                part.describeStockLevel()});
        }
        applyFilter();
    }

    private void applyFilter() {
        applyTableFilter(tblParts, cmbFilter, 9);
        showRecordCount(lblRecordCount, tblParts.getRowCount());
    }

    private void findParts() {
        String term = txtSearch.getText().trim();
        searching = !term.isEmpty();
        List<Part> results = searching ? searchParts(term) : controller.getAll();
        loadTable(results);
        if (results.isEmpty()) {
            warn("No se encontraron registros que coincidan con \"" + term + "\".");
        }
    }

    private void showAllParts() {
        txtSearch.setText("");
        searching = false;
        cmbFilter.setSelectedIndex(0);
        loadTable(controller.getAll());
    }

    /** FIND by ID, name or other attributes. */
    private List<Part> searchParts(String term) {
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
        tblParts.clearSelection();
        selectedKey = null;
        clearFields();
        lblMode.setText("Nuevo registro (el ID se genera automáticamente)");
        updateButtons();
    }

    private void showSelectedPart() {
        Object key = selectedKey(tblParts);
        if (key == null) {
            selectedKey = null;
            updateButtons();
            return;
        }
        selectedKey = (Integer) key;
        Part part = findPart(selectedKey);
        if (part != null) {
            fillForm(part);
            lblMode.setText("Editando: " + describe(part));
        }
        updateButtons();
    }

    private Part findPart(Integer key) {
        return context.getState().findPart(key);
    }

    private void fillForm(Part part) {
        lblIdValue.setText(ReportGenerator.partCode(part));
        txtName.setText(part.getName());
        txtSupplier.setText(part.getSupplier());
        txtUnitPrice.setText(part.getUnitPrice().toPlainString());
        spnStock.setValue(part.getStockQuantity());
        spnStock.setEnabled(false);
        spnStock.setToolTipText("El stock de un repuesto existente cambia con \"Registrar movimiento\".");
        spnMinimumStock.setValue(part.getMinimumStock());
    }

    private void clearFields() {
        lblIdValue.setText("(automático)");
        txtName.setText("");
        txtSupplier.setText("");
        txtUnitPrice.setText("");
        spnStock.setValue(0);
        spnStock.setEnabled(true);
        spnMinimumStock.setValue(Part.DEFAULT_MINIMUM_STOCK);
        txtReason.setText("");
    }

    // ---------------------------------------------------------------- create / update / delete

    private void savePart() {
        Callable<Part> action;
        try {
            action = createAction();
        } catch (IllegalArgumentException exception) {
            BackgroundTask.showError(this, exception);
            return;
        }
        runTask("Guardando en MongoDB Atlas...", action, created -> {
            context.fireDataChanged();
            refreshData();
            selectRowByKey(tblParts, created.getPartId());
            info("Registro creado correctamente: " + describe(created) + ".");
        });
    }

    /** Reads the form on the EDT and returns the CREATE operation to run in the background. */
    private Callable<Part> createAction() {
        String name = txtName.getText();
        String supplier = txtSupplier.getText();
        String price = txtUnitPrice.getText();
        int stock = (Integer) spnStock.getValue();
        int minimum = (Integer) spnMinimumStock.getValue();
        InputValidator.parseMoney(price, "El precio unitario");
        return () -> controller.create(name, stock, price, supplier, minimum);
    }

    private void updatePart() {
        if (selectedKey == null) {
            warn("Seleccione un registro de la tabla.");
            return;
        }
        Callable<Part> action;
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
            selectRowByKey(tblParts, key);
            info("Registro actualizado correctamente: " + describe(updated) + ".");
        });
    }

    /** Reads the form on the EDT and returns the UPDATE operation to run in the background. */
    private Callable<Part> updateAction(Integer key) {
        String name = txtName.getText();
        String supplier = txtSupplier.getText();
        String price = txtUnitPrice.getText();
        int minimum = (Integer) spnMinimumStock.getValue();
        InputValidator.parseMoney(price, "El precio unitario");
        return () -> controller.update(key, name, price, supplier, minimum);
    }

    private void deletePart() {
        if (selectedKey == null) {
            warn("Seleccione un registro de la tabla.");
            return;
        }
        Part part = findPart(selectedKey);
        String name = part == null ? String.valueOf(selectedKey) : describe(part);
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
        btnRegisterMovement.setEnabled(selected && context.can(Permission.MANAGE_INVENTORY));
    }

    private String describe(Part part) {
        return ReportGenerator.partCode(part) + " (" + part.getName() + ")";
    }

    private boolean canCreate() {
        return context.can(Permission.MANAGE_INVENTORY);
    }

    private boolean canUpdate() {
        return context.can(Permission.MANAGE_INVENTORY);
    }

    private boolean canDelete() {
        return context.can(Permission.DELETE_RECORDS);
    }

    /** Called by the menu "Control de existencias": focuses the movement section. */
    public void focusStockControl() {
        txtReason.requestFocusInWindow();
        pnlStockMovement.scrollRectToVisible(pnlStockMovement.getBounds());
    }

    /** Entry (purchase) or exit (damage) of stock of the selected part. */
    private void registerMovement() {
        Integer key = selectedKey;
        if (key == null) {
            warn("Seleccione un repuesto de la tabla.");
            return;
        }
        int quantity = (Integer) spnMovementQuantity.getValue();
        int signed = cmbMovement.getSelectedIndex() == 0 ? quantity : -quantity;
        String reason = txtReason.getText();
        runTask("Registrando movimiento de inventario...", () -> controller.adjustStock(key, signed, reason),
                part -> {
                    txtReason.setText("");
                    context.fireDataChanged();
                    refreshData();
                    selectRowByKey(tblParts, key);
                    info("Movimiento registrado. Stock actual de " + part.getName() + ": " + part.getStockQuantity()
                            + (part.needsRestock() ? "\nAtención: el repuesto está bajo el stock mínimo." : ""));
                });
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
        scrParts = new javax.swing.JScrollPane();
        tblParts = new javax.swing.JTable();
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
        lblName = new javax.swing.JLabel();
        txtName = new javax.swing.JTextField();
        lblSupplier = new javax.swing.JLabel();
        txtSupplier = new javax.swing.JTextField();
        lblUnitPrice = new javax.swing.JLabel();
        txtUnitPrice = new javax.swing.JTextField();
        lblStock = new javax.swing.JLabel();
        spnStock = new javax.swing.JSpinner();
        lblMinimumStock = new javax.swing.JLabel();
        spnMinimumStock = new javax.swing.JSpinner();
        lblFieldsFiller = new javax.swing.JLabel();
        pnlFormBelow = new javax.swing.JPanel();
        pnlFormSouth = new javax.swing.JPanel();
        pnlCrudButtons = new javax.swing.JPanel();
        btnNew = new javax.swing.JButton();
        btnSave = new javax.swing.JButton();
        btnUpdate = new javax.swing.JButton();
        btnDelete = new javax.swing.JButton();
        btnClear = new javax.swing.JButton();
        pnlStockMovement = new javax.swing.JPanel();
        pnlMovementFields = new javax.swing.JPanel();
        lblStockControl = new javax.swing.JLabel();
        lblMovement = new javax.swing.JLabel();
        cmbMovement = new javax.swing.JComboBox<>();
        lblMovementQuantity = new javax.swing.JLabel();
        spnMovementQuantity = new javax.swing.JSpinner();
        lblReason = new javax.swing.JLabel();
        txtReason = new javax.swing.JTextField();
        btnRegisterMovement = new javax.swing.JButton();
        lblMovementFieldsFiller = new javax.swing.JLabel();

        setBackground(new java.awt.Color(244, 245, 247));
        setBorder(javax.swing.BorderFactory.createEmptyBorder(14, 18, 14, 18));
        setLayout(new java.awt.BorderLayout(0, 12));

        pnlHeader.setOpaque(false);
        pnlHeader.setLayout(new java.awt.BorderLayout());

        pnlTitles.setOpaque(false);
        pnlTitles.setLayout(new javax.swing.BoxLayout(pnlTitles, javax.swing.BoxLayout.Y_AXIS));

        lblTitle.setFont(new java.awt.Font("Segoe UI", 1, 20)); // NOI18N
        lblTitle.setForeground(new java.awt.Color(30, 43, 60));
        lblTitle.setText("Inventario de repuestos");
        pnlTitles.add(lblTitle);

        lblDescription.setForeground(new java.awt.Color(96, 106, 120));
        lblDescription.setText("Gestión de repuestos, control de existencias y alertas de stock bajo.");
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
        cmbFilter.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Todos", "Disponible", "Stock bajo", "Agotado" }));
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

        scrParts.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(221, 225, 230)));

        tblParts.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "ID", "Código", "Repuesto", "Proveedor", "Disponible", "Mínimo", "Reservado", "Precio unitario", "Valor existencias", "Estado de stock"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false, false, false, false, false, false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        scrParts.setViewportView(tblParts);

        pnlTableCard.add(scrParts, java.awt.BorderLayout.CENTER);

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
        lblFormTitle.setText("Datos del repuesto");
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

        lblName.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblName.setForeground(new java.awt.Color(96, 106, 120));
        lblName.setText("Nombre:");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 4, 10);
        pnlFields.add(lblName, gridBagConstraints);

        txtName.setColumns(18);
        txtName.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        txtName.setForeground(new java.awt.Color(43, 47, 54));
        txtName.setBorder(javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(221, 225, 230)), javax.swing.BorderFactory.createEmptyBorder(5, 8, 5, 8)));
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 4, 0);
        pnlFields.add(txtName, gridBagConstraints);

        lblSupplier.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblSupplier.setForeground(new java.awt.Color(96, 106, 120));
        lblSupplier.setText("Proveedor:");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 2;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 4, 10);
        pnlFields.add(lblSupplier, gridBagConstraints);

        txtSupplier.setColumns(18);
        txtSupplier.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        txtSupplier.setForeground(new java.awt.Color(43, 47, 54));
        txtSupplier.setBorder(javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(221, 225, 230)), javax.swing.BorderFactory.createEmptyBorder(5, 8, 5, 8)));
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 2;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 4, 0);
        pnlFields.add(txtSupplier, gridBagConstraints);

        lblUnitPrice.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblUnitPrice.setForeground(new java.awt.Color(96, 106, 120));
        lblUnitPrice.setText("Precio unitario (USD):");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 3;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 4, 10);
        pnlFields.add(lblUnitPrice, gridBagConstraints);

        txtUnitPrice.setColumns(10);
        txtUnitPrice.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        txtUnitPrice.setForeground(new java.awt.Color(43, 47, 54));
        txtUnitPrice.setBorder(javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(221, 225, 230)), javax.swing.BorderFactory.createEmptyBorder(5, 8, 5, 8)));
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 3;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 4, 0);
        pnlFields.add(txtUnitPrice, gridBagConstraints);

        lblStock.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblStock.setForeground(new java.awt.Color(96, 106, 120));
        lblStock.setText("Stock inicial:");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 4;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 4, 10);
        pnlFields.add(lblStock, gridBagConstraints);

        spnStock.setModel(new javax.swing.SpinnerNumberModel(0, 0, 100000, 1));
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 4;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 4, 0);
        pnlFields.add(spnStock, gridBagConstraints);

        lblMinimumStock.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblMinimumStock.setForeground(new java.awt.Color(96, 106, 120));
        lblMinimumStock.setText("Stock mínimo:");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 5;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 4, 10);
        pnlFields.add(lblMinimumStock, gridBagConstraints);

        spnMinimumStock.setModel(new javax.swing.SpinnerNumberModel(5, 0, 100000, 1));
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 5;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 4, 0);
        pnlFields.add(spnMinimumStock, gridBagConstraints);
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 6;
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
        btnSave.setToolTipText("Registrar un nuevo datos del repuesto");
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

        pnlStockMovement.setOpaque(false);
        pnlStockMovement.setLayout(new java.awt.BorderLayout(0, 6));

        pnlMovementFields.setOpaque(false);
        pnlMovementFields.setLayout(new java.awt.GridBagLayout());

        lblStockControl.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        lblStockControl.setForeground(new java.awt.Color(30, 43, 60));
        lblStockControl.setText("Control de existencias");
        lblStockControl.setBorder(javax.swing.BorderFactory.createEmptyBorder(0, 0, 6, 0));
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.gridwidth = 2;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(6, 0, 4, 0);
        pnlMovementFields.add(lblStockControl, gridBagConstraints);

        lblMovement.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblMovement.setForeground(new java.awt.Color(96, 106, 120));
        lblMovement.setText("Movimiento:");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 4, 10);
        pnlMovementFields.add(lblMovement, gridBagConstraints);

        cmbMovement.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Entrada (compra)", "Salida (baja/daño)" }));
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 4, 0);
        pnlMovementFields.add(cmbMovement, gridBagConstraints);

        lblMovementQuantity.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblMovementQuantity.setForeground(new java.awt.Color(96, 106, 120));
        lblMovementQuantity.setText("Cantidad:");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 2;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 4, 10);
        pnlMovementFields.add(lblMovementQuantity, gridBagConstraints);

        spnMovementQuantity.setModel(new javax.swing.SpinnerNumberModel(1, 1, 100000, 1));
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 2;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 4, 0);
        pnlMovementFields.add(spnMovementQuantity, gridBagConstraints);

        lblReason.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblReason.setForeground(new java.awt.Color(96, 106, 120));
        lblReason.setText("Motivo:");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 3;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 4, 10);
        pnlMovementFields.add(lblReason, gridBagConstraints);

        txtReason.setColumns(18);
        txtReason.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        txtReason.setForeground(new java.awt.Color(43, 47, 54));
        txtReason.setBorder(javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(221, 225, 230)), javax.swing.BorderFactory.createEmptyBorder(5, 8, 5, 8)));
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 3;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 4, 0);
        pnlMovementFields.add(txtReason, gridBagConstraints);

        btnRegisterMovement.setBackground(new java.awt.Color(79, 124, 130));
        btnRegisterMovement.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        btnRegisterMovement.setForeground(new java.awt.Color(255, 255, 255));
        btnRegisterMovement.setText("Registrar movimiento");
        btnRegisterMovement.setBorder(javax.swing.BorderFactory.createEmptyBorder(7, 14, 7, 14));
        btnRegisterMovement.setBorderPainted(false);
        btnRegisterMovement.setContentAreaFilled(false);
        btnRegisterMovement.setFocusPainted(false);
        btnRegisterMovement.setOpaque(true);
        btnRegisterMovement.addActionListener(this::btnRegisterMovementActionPerformed);
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 4;
        gridBagConstraints.gridwidth = 2;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(6, 0, 4, 0);
        pnlMovementFields.add(btnRegisterMovement, gridBagConstraints);
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 5;
        gridBagConstraints.weighty = 1.0;
        pnlMovementFields.add(lblMovementFieldsFiller, gridBagConstraints);

        pnlStockMovement.add(pnlMovementFields, java.awt.BorderLayout.CENTER);

        pnlFormSouth.add(pnlStockMovement, java.awt.BorderLayout.CENTER);

        pnlFormBelow.add(pnlFormSouth, java.awt.BorderLayout.PAGE_START);

        pnlFormStack.add(pnlFormBelow, java.awt.BorderLayout.CENTER);

        pnlFormCard.add(pnlFormStack, java.awt.BorderLayout.CENTER);

        pnlFormHolder.add(pnlFormCard, java.awt.BorderLayout.CENTER);

        scrForm.setViewportView(pnlFormHolder);

        pnlBody.add(scrForm, java.awt.BorderLayout.LINE_END);

        add(pnlBody, java.awt.BorderLayout.CENTER);
    }// </editor-fold>//GEN-END:initComponents

    private void txtSearchActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_txtSearchActionPerformed
        findParts();
    }//GEN-LAST:event_txtSearchActionPerformed

    private void btnSearchActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnSearchActionPerformed
        findParts();
    }//GEN-LAST:event_btnSearchActionPerformed

    private void btnShowAllActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnShowAllActionPerformed
        showAllParts();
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
        savePart();
    }//GEN-LAST:event_btnSaveActionPerformed

    private void btnUpdateActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnUpdateActionPerformed
        updatePart();
    }//GEN-LAST:event_btnUpdateActionPerformed

    private void btnDeleteActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnDeleteActionPerformed
        deletePart();
    }//GEN-LAST:event_btnDeleteActionPerformed

    private void btnClearActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnClearActionPerformed
        startNewRecord();
    }//GEN-LAST:event_btnClearActionPerformed

    private void btnRegisterMovementActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnRegisterMovementActionPerformed
        registerMovement();
    }//GEN-LAST:event_btnRegisterMovementActionPerformed

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnClear;
    private javax.swing.JButton btnDelete;
    private javax.swing.JButton btnNew;
    private javax.swing.JButton btnRefresh;
    private javax.swing.JButton btnRegisterMovement;
    private javax.swing.JButton btnSave;
    private javax.swing.JButton btnSearch;
    private javax.swing.JButton btnShowAll;
    private javax.swing.JButton btnUpdate;
    private javax.swing.JComboBox<String> cmbFilter;
    private javax.swing.JComboBox<String> cmbMovement;
    private javax.swing.JLabel lblDescription;
    private javax.swing.JLabel lblFieldsFiller;
    private javax.swing.JLabel lblFilter;
    private javax.swing.JLabel lblFormTitle;
    private javax.swing.JLabel lblId;
    private javax.swing.JLabel lblIdValue;
    private javax.swing.JLabel lblMinimumStock;
    private javax.swing.JLabel lblMode;
    private javax.swing.JLabel lblMovement;
    private javax.swing.JLabel lblMovementFieldsFiller;
    private javax.swing.JLabel lblMovementQuantity;
    private javax.swing.JLabel lblName;
    private javax.swing.JLabel lblReason;
    private javax.swing.JLabel lblRecordCount;
    private javax.swing.JLabel lblSearch;
    private javax.swing.JLabel lblStock;
    private javax.swing.JLabel lblStockControl;
    private javax.swing.JLabel lblSupplier;
    private javax.swing.JLabel lblTitle;
    private javax.swing.JLabel lblUnitPrice;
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
    private javax.swing.JPanel pnlMovementFields;
    private javax.swing.JPanel pnlRecordCountHolder;
    private javax.swing.JPanel pnlRefreshBar;
    private javax.swing.JPanel pnlSearchBar;
    private javax.swing.JPanel pnlStockMovement;
    private javax.swing.JPanel pnlTableCard;
    private javax.swing.JPanel pnlTitles;
    private javax.swing.JPanel pnlToolbar;
    private javax.swing.JScrollPane scrForm;
    private javax.swing.JScrollPane scrParts;
    private javax.swing.JSpinner spnMinimumStock;
    private javax.swing.JSpinner spnMovementQuantity;
    private javax.swing.JSpinner spnStock;
    private javax.swing.JTable tblParts;
    private javax.swing.JTextField txtName;
    private javax.swing.JTextField txtReason;
    private javax.swing.JTextField txtSearch;
    private javax.swing.JTextField txtSupplier;
    private javax.swing.JTextField txtUnitPrice;
    // End of variables declaration//GEN-END:variables
}
