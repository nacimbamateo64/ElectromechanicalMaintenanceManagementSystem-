package ec.edu.espe.electromechanicalmaintenancemanagementsystem.view;

import ec.edu.espe.electromechanicalmaintenancemanagementsystem.controller.*;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.*;
import java.util.List;
import java.util.concurrent.Callable;
import javax.swing.table.DefaultTableModel;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Date;
import javax.swing.JSpinner;
import javax.swing.SpinnerDateModel;

/**
 * Maintenance planning per equipment and generation of work orders from a schedule.
 * <p>
 * Screen designed with the NetBeans GUI builder (FrmMaintenanceSchedules.form). Every button only calls its
 * method; the logic of the module is in the methods of this class and in the controller.
 *
 * @author Nacimba Mateo, Group5, @ESPE
 */
public class FrmMaintenanceSchedules extends ModuleForm {

    private final ScheduleController controller;
    private DefaultTableModel model;
    private Integer selectedKey;
    private boolean searching;

    public FrmMaintenanceSchedules(AppContext context) {
        super(context);
        this.controller = new ScheduleController(context);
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
        UiKit.styleButton(btnGenerateOrder, UiKit.Kind.NEW);
        model = UiKit.prepareTable(tblSchedules);
        UiKit.setWidths(tblSchedules, 45, 180, 100, 120, 100, 100, 120);
        UiKit.addMatteBorder(pnlGenerateOrder, 1, 0, 0, 0, Theme.BORDER, true);
        for (String frequency : ScheduleController.FREQUENCIES) {
            cmbFrequency.addItem(new ComboItem(0, frequency, ScheduleController.describeFrequency(frequency)));
        }
        spnScheduleDate.setModel(new SpinnerDateModel());
        spnScheduleDate.setEditor(new JSpinner.DateEditor(spnScheduleDate, "yyyy-MM-dd"));
        UiKit.styleFormScroll(scrForm);
        tblSchedules.getSelectionModel().addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting()) {
                showSelectedSchedule();
            }
        });
    }

    // ---------------------------------------------------------------- read all / find

    @Override
    public void refreshData() {
        loadCombos();
        Integer keep = selectedKey;
        String term = txtSearch.getText().trim();
        loadTable(searching && !term.isEmpty() ? searchSchedules(term) : controller.getAll());
        selectRowByKey(tblSchedules, keep);
    }

    /** Fills the table with the records and applies the filter of the combo. */
    private void loadTable(List<MaintenanceSchedule> records) {
        model.setRowCount(0);
        for (MaintenanceSchedule schedule : records) {
            model.addRow(new Object[]{schedule.getScheduleId(), equipmentName(schedule),
                ScheduleController.describeFrequency(schedule.getFrequency()), schedule.getScheduleDate(),
                schedule.getIsPreventive() ? "Preventivo" : "Correctivo", situation(schedule), schedule.countWorkOrders()});
        }
        applyFilter();
    }

    private void applyFilter() {
        applyTableFilter(tblSchedules, cmbFilter, 5);
        showRecordCount(lblRecordCount, tblSchedules.getRowCount());
    }

    private void findSchedules() {
        String term = txtSearch.getText().trim();
        searching = !term.isEmpty();
        List<MaintenanceSchedule> results = searching ? searchSchedules(term) : controller.getAll();
        loadTable(results);
        if (results.isEmpty()) {
            warn("No se encontraron registros que coincidan con \"" + term + "\".");
        }
    }

    private void showAllSchedules() {
        txtSearch.setText("");
        searching = false;
        cmbFilter.setSelectedIndex(0);
        loadTable(controller.getAll());
    }

    /** FIND by ID, name or other attributes. */
    private List<MaintenanceSchedule> searchSchedules(String term) {
        List<MaintenanceSchedule> result = new java.util.ArrayList<>();
        for (MaintenanceSchedule schedule : controller.getAll()) {
            Equipment equipment = controller.findEquipmentOf(schedule);
            if (String.valueOf(schedule.getScheduleId()).equals(term)
                    || (equipment != null && Searchable.containsIgnoreCase(equipment.getName(), term))
                    || schedule.getScheduleDate().contains(term)) {
                result.add(schedule);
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
        tblSchedules.clearSelection();
        selectedKey = null;
        clearFields();
        lblMode.setText("Nuevo registro (el ID se genera automáticamente)");
        updateButtons();
    }

    private void showSelectedSchedule() {
        Object key = selectedKey(tblSchedules);
        if (key == null) {
            selectedKey = null;
            updateButtons();
            return;
        }
        selectedKey = (Integer) key;
        MaintenanceSchedule schedule = findSchedule(selectedKey);
        if (schedule != null) {
            fillForm(schedule);
            lblMode.setText("Editando: " + describe(schedule));
        }
        updateButtons();
    }

    private MaintenanceSchedule findSchedule(Integer key) {
        return context.getState().findSchedule(key);
    }

    private void fillForm(MaintenanceSchedule schedule) {
        lblIdValue.setText(String.valueOf(schedule.getScheduleId()));
        Equipment equipment = controller.findEquipmentOf(schedule);
        if (equipment != null) {
            ComboItem.select(cmbEquipment, equipment.getEquipmentId());
        }
        cmbEquipment.setEnabled(false);
        ComboItem.selectCode(cmbFrequency, schedule.getFrequency());
        try {
            spnScheduleDate.setValue(Date.from(LocalDate.parse(schedule.getScheduleDate()).atStartOfDay(ZoneId.systemDefault()).toInstant()));
        } catch (RuntimeException invalidDate) {
            spnScheduleDate.setValue(new Date());
        }
        chkPreventive.setSelected(schedule.getIsPreventive());
    }

    private void clearFields() {
        lblIdValue.setText("(automático)");
        cmbEquipment.setEnabled(true);
        cmbFrequency.setSelectedIndex(1);
        spnScheduleDate.setValue(new Date());
        chkPreventive.setSelected(true);
    }

    // ---------------------------------------------------------------- create / update / delete

    private void saveSchedule() {
        Callable<MaintenanceSchedule> action;
        try {
            action = createAction();
        } catch (IllegalArgumentException exception) {
            BackgroundTask.showError(this, exception);
            return;
        }
        runTask("Guardando en MongoDB Atlas...", action, created -> {
            context.fireDataChanged();
            refreshData();
            selectRowByKey(tblSchedules, created.getScheduleId());
            info("Registro creado correctamente: " + describe(created) + ".");
        });
    }

    /** Reads the form on the EDT and returns the CREATE operation to run in the background. */
    private Callable<MaintenanceSchedule> createAction() {
        int equipment = ComboItem.selectedId(cmbEquipment);
        String frequency = ComboItem.selectedCode(cmbFrequency);
        String date = selectedDate();
        boolean preventive = chkPreventive.isSelected();
        return () -> controller.create(equipment, frequency, date, preventive);
    }

    private void updateSchedule() {
        if (selectedKey == null) {
            warn("Seleccione un registro de la tabla.");
            return;
        }
        Callable<MaintenanceSchedule> action;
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
            selectRowByKey(tblSchedules, key);
            info("Registro actualizado correctamente: " + describe(updated) + ".");
        });
    }

    /** Reads the form on the EDT and returns the UPDATE operation to run in the background. */
    private Callable<MaintenanceSchedule> updateAction(Integer key) {
        String frequency = ComboItem.selectedCode(cmbFrequency);
        String date = selectedDate();
        boolean preventive = chkPreventive.isSelected();
        return () -> controller.update(key, frequency, date, preventive);
    }

    private void deleteSchedule() {
        if (selectedKey == null) {
            warn("Seleccione un registro de la tabla.");
            return;
        }
        MaintenanceSchedule schedule = findSchedule(selectedKey);
        String name = schedule == null ? String.valueOf(selectedKey) : describe(schedule);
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
        btnGenerateOrder.setEnabled(selected && context.can(Permission.CREATE_ORDERS));
    }

    private String describe(MaintenanceSchedule schedule) {
        return "programación #" + schedule.getScheduleId() + " (" + schedule.getScheduleDate() + ")";
    }

    private boolean canCreate() {
        return context.can(Permission.MANAGE_SCHEDULES);
    }

    private boolean canUpdate() {
        return context.can(Permission.MANAGE_SCHEDULES);
    }

    private boolean canDelete() {
        return context.can(Permission.DELETE_RECORDS);
    }

    /** Equipment, active services and available technicians for the combos. */
    private void loadCombos() {
        cmbEquipment.removeAllItems();
        for (Equipment equipment : context.getState().equipments) {
            cmbEquipment.addItem(new ComboItem(equipment.getEquipmentId(), equipment.getEquipmentId() + " - " + equipment.getName()));
        }
        cmbService.removeAllItems();
        for (MaintenanceService service : MaintenancePriceCatalog.getActiveServices()) {
            cmbService.addItem(new ComboItem(service.getServiceId(), service.getServiceName() + " - "
                    + ReportGenerator.money(service.calculatePrice())));
        }
        cmbTechnician.removeAllItems();
        cmbTechnician.addItem(new ComboItem(0, "Asignar después"));
        for (Technician technician : context.getState().findAvailableTechnicians()) {
            cmbTechnician.addItem(new ComboItem(technician.getTechnicianId(), technician.getName()));
        }
    }

    private String equipmentName(MaintenanceSchedule schedule) {
        Equipment equipment = controller.findEquipmentOf(schedule);
        return equipment == null ? "-" : equipment.getName();
    }

    private static String situation(MaintenanceSchedule schedule) {
        try {
            LocalDate today = LocalDate.now();
            if (schedule.isOverdue(today)) {
                return "Vencido";
            }
            return schedule.isDueWithinDays(today, 30) ? "Próximo" : "Programado";
        } catch (RuntimeException invalidDate) {
            return "Fecha inválida";
        }
    }

    private String selectedDate() {
        return ((Date) spnScheduleDate.getValue()).toInstant().atZone(ZoneId.systemDefault()).toLocalDate().toString();
    }

    private void generateOrder() {
        Integer key = selectedKey;
        if (key == null) {
            warn("Seleccione una programación.");
            return;
        }
        int service = ComboItem.selectedId(cmbService);
        int technician = ComboItem.selectedId(cmbTechnician);
        runTask("Generando orden de trabajo...", () -> controller.generateOrder(key, service, technician), order -> {
            context.fireDataChanged();
            refreshData();
            info("Se creó la orden #" + order.getWorkOrderId() + ". La siguiente fecha de la programación se actualizó.");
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
        scrSchedules = new javax.swing.JScrollPane();
        tblSchedules = new javax.swing.JTable();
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
        lblEquipment = new javax.swing.JLabel();
        cmbEquipment = new javax.swing.JComboBox<>();
        lblFrequency = new javax.swing.JLabel();
        cmbFrequency = new javax.swing.JComboBox<>();
        lblScheduleDate = new javax.swing.JLabel();
        spnScheduleDate = new javax.swing.JSpinner();
        lblScheduleType = new javax.swing.JLabel();
        chkPreventive = new javax.swing.JCheckBox();
        lblFieldsFiller = new javax.swing.JLabel();
        pnlFormBelow = new javax.swing.JPanel();
        pnlFormSouth = new javax.swing.JPanel();
        pnlCrudButtons = new javax.swing.JPanel();
        btnNew = new javax.swing.JButton();
        btnSave = new javax.swing.JButton();
        btnUpdate = new javax.swing.JButton();
        btnDelete = new javax.swing.JButton();
        btnClear = new javax.swing.JButton();
        pnlGenerateOrder = new javax.swing.JPanel();
        pnlGenerateFields = new javax.swing.JPanel();
        lblGenerateOrder = new javax.swing.JLabel();
        lblService = new javax.swing.JLabel();
        cmbService = new javax.swing.JComboBox<>();
        lblTechnician = new javax.swing.JLabel();
        cmbTechnician = new javax.swing.JComboBox<>();
        btnGenerateOrder = new javax.swing.JButton();
        lblGenerateFieldsFiller = new javax.swing.JLabel();

        setBackground(new java.awt.Color(244, 245, 247));
        setBorder(javax.swing.BorderFactory.createEmptyBorder(14, 18, 14, 18));
        setLayout(new java.awt.BorderLayout(0, 12));

        pnlHeader.setOpaque(false);
        pnlHeader.setLayout(new java.awt.BorderLayout());

        pnlTitles.setOpaque(false);
        pnlTitles.setLayout(new javax.swing.BoxLayout(pnlTitles, javax.swing.BoxLayout.Y_AXIS));

        lblTitle.setFont(new java.awt.Font("Segoe UI", 1, 20)); // NOI18N
        lblTitle.setForeground(new java.awt.Color(30, 43, 60));
        lblTitle.setText("Programación de mantenimiento");
        pnlTitles.add(lblTitle);

        lblDescription.setForeground(new java.awt.Color(96, 106, 120));
        lblDescription.setText("Planificación periódica por equipo. Próximos 30 días se muestran en el panel principal.");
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
        cmbFilter.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Todas", "Próximo", "Vencido", "Programado" }));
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

        scrSchedules.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(221, 225, 230)));

        tblSchedules.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "ID", "Equipo", "Frecuencia", "Fecha programada", "Tipo", "Situación", "Órdenes generadas"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false, false, false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        scrSchedules.setViewportView(tblSchedules);

        pnlTableCard.add(scrSchedules, java.awt.BorderLayout.CENTER);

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
        lblFormTitle.setText("Datos de la programación");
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

        lblEquipment.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblEquipment.setForeground(new java.awt.Color(96, 106, 120));
        lblEquipment.setText("Equipo:");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 4, 10);
        pnlFields.add(lblEquipment, gridBagConstraints);
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 4, 0);
        pnlFields.add(cmbEquipment, gridBagConstraints);

        lblFrequency.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblFrequency.setForeground(new java.awt.Color(96, 106, 120));
        lblFrequency.setText("Frecuencia:");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 2;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 4, 10);
        pnlFields.add(lblFrequency, gridBagConstraints);
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 2;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 4, 0);
        pnlFields.add(cmbFrequency, gridBagConstraints);

        lblScheduleDate.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblScheduleDate.setForeground(new java.awt.Color(96, 106, 120));
        lblScheduleDate.setText("Fecha programada:");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 3;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 4, 10);
        pnlFields.add(lblScheduleDate, gridBagConstraints);
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 3;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 4, 0);
        pnlFields.add(spnScheduleDate, gridBagConstraints);

        lblScheduleType.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblScheduleType.setForeground(new java.awt.Color(96, 106, 120));
        lblScheduleType.setText("Tipo:");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 4;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 4, 10);
        pnlFields.add(lblScheduleType, gridBagConstraints);

        chkPreventive.setText("Mantenimiento preventivo");
        chkPreventive.setSelected(true);
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 4;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 4, 0);
        pnlFields.add(chkPreventive, gridBagConstraints);
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 5;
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
        btnSave.setToolTipText("Registrar un nuevo datos de la programación");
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

        pnlGenerateOrder.setOpaque(false);
        pnlGenerateOrder.setLayout(new java.awt.BorderLayout());

        pnlGenerateFields.setOpaque(false);
        pnlGenerateFields.setLayout(new java.awt.GridBagLayout());

        lblGenerateOrder.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        lblGenerateOrder.setForeground(new java.awt.Color(30, 43, 60));
        lblGenerateOrder.setText("Generar orden desde la programación");
        lblGenerateOrder.setBorder(javax.swing.BorderFactory.createEmptyBorder(0, 0, 6, 0));
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.gridwidth = 2;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(6, 0, 4, 0);
        pnlGenerateFields.add(lblGenerateOrder, gridBagConstraints);

        lblService.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblService.setForeground(new java.awt.Color(96, 106, 120));
        lblService.setText("Servicio:");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 4, 10);
        pnlGenerateFields.add(lblService, gridBagConstraints);
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 4, 0);
        pnlGenerateFields.add(cmbService, gridBagConstraints);

        lblTechnician.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblTechnician.setForeground(new java.awt.Color(96, 106, 120));
        lblTechnician.setText("Técnico:");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 2;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 4, 10);
        pnlGenerateFields.add(lblTechnician, gridBagConstraints);
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 2;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 4, 0);
        pnlGenerateFields.add(cmbTechnician, gridBagConstraints);

        btnGenerateOrder.setBackground(new java.awt.Color(74, 103, 133));
        btnGenerateOrder.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        btnGenerateOrder.setForeground(new java.awt.Color(255, 255, 255));
        btnGenerateOrder.setText("Generar orden de trabajo");
        btnGenerateOrder.setBorder(javax.swing.BorderFactory.createEmptyBorder(7, 14, 7, 14));
        btnGenerateOrder.setBorderPainted(false);
        btnGenerateOrder.setContentAreaFilled(false);
        btnGenerateOrder.setFocusPainted(false);
        btnGenerateOrder.setOpaque(true);
        btnGenerateOrder.addActionListener(this::btnGenerateOrderActionPerformed);
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 3;
        gridBagConstraints.gridwidth = 2;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(6, 0, 4, 0);
        pnlGenerateFields.add(btnGenerateOrder, gridBagConstraints);
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 4;
        gridBagConstraints.weighty = 1.0;
        pnlGenerateFields.add(lblGenerateFieldsFiller, gridBagConstraints);

        pnlGenerateOrder.add(pnlGenerateFields, java.awt.BorderLayout.CENTER);

        pnlFormSouth.add(pnlGenerateOrder, java.awt.BorderLayout.CENTER);

        pnlFormBelow.add(pnlFormSouth, java.awt.BorderLayout.PAGE_START);

        pnlFormStack.add(pnlFormBelow, java.awt.BorderLayout.CENTER);

        pnlFormCard.add(pnlFormStack, java.awt.BorderLayout.CENTER);

        pnlFormHolder.add(pnlFormCard, java.awt.BorderLayout.CENTER);

        scrForm.setViewportView(pnlFormHolder);

        pnlBody.add(scrForm, java.awt.BorderLayout.LINE_END);

        add(pnlBody, java.awt.BorderLayout.CENTER);
    }// </editor-fold>//GEN-END:initComponents

    private void txtSearchActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_txtSearchActionPerformed
        findSchedules();
    }//GEN-LAST:event_txtSearchActionPerformed

    private void btnSearchActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnSearchActionPerformed
        findSchedules();
    }//GEN-LAST:event_btnSearchActionPerformed

    private void btnShowAllActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnShowAllActionPerformed
        showAllSchedules();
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
        saveSchedule();
    }//GEN-LAST:event_btnSaveActionPerformed

    private void btnUpdateActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnUpdateActionPerformed
        updateSchedule();
    }//GEN-LAST:event_btnUpdateActionPerformed

    private void btnDeleteActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnDeleteActionPerformed
        deleteSchedule();
    }//GEN-LAST:event_btnDeleteActionPerformed

    private void btnClearActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnClearActionPerformed
        startNewRecord();
    }//GEN-LAST:event_btnClearActionPerformed

    private void btnGenerateOrderActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnGenerateOrderActionPerformed
        generateOrder();
    }//GEN-LAST:event_btnGenerateOrderActionPerformed

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnClear;
    private javax.swing.JButton btnDelete;
    private javax.swing.JButton btnGenerateOrder;
    private javax.swing.JButton btnNew;
    private javax.swing.JButton btnRefresh;
    private javax.swing.JButton btnSave;
    private javax.swing.JButton btnSearch;
    private javax.swing.JButton btnShowAll;
    private javax.swing.JButton btnUpdate;
    private javax.swing.JCheckBox chkPreventive;
    private javax.swing.JComboBox<ComboItem> cmbEquipment;
    private javax.swing.JComboBox<String> cmbFilter;
    private javax.swing.JComboBox<ComboItem> cmbFrequency;
    private javax.swing.JComboBox<ComboItem> cmbService;
    private javax.swing.JComboBox<ComboItem> cmbTechnician;
    private javax.swing.JLabel lblDescription;
    private javax.swing.JLabel lblEquipment;
    private javax.swing.JLabel lblFieldsFiller;
    private javax.swing.JLabel lblFilter;
    private javax.swing.JLabel lblFormTitle;
    private javax.swing.JLabel lblFrequency;
    private javax.swing.JLabel lblGenerateFieldsFiller;
    private javax.swing.JLabel lblGenerateOrder;
    private javax.swing.JLabel lblId;
    private javax.swing.JLabel lblIdValue;
    private javax.swing.JLabel lblMode;
    private javax.swing.JLabel lblRecordCount;
    private javax.swing.JLabel lblScheduleDate;
    private javax.swing.JLabel lblScheduleType;
    private javax.swing.JLabel lblSearch;
    private javax.swing.JLabel lblService;
    private javax.swing.JLabel lblTechnician;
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
    private javax.swing.JPanel pnlGenerateFields;
    private javax.swing.JPanel pnlGenerateOrder;
    private javax.swing.JPanel pnlHeader;
    private javax.swing.JPanel pnlRecordCountHolder;
    private javax.swing.JPanel pnlRefreshBar;
    private javax.swing.JPanel pnlSearchBar;
    private javax.swing.JPanel pnlTableCard;
    private javax.swing.JPanel pnlTitles;
    private javax.swing.JPanel pnlToolbar;
    private javax.swing.JScrollPane scrForm;
    private javax.swing.JScrollPane scrSchedules;
    private javax.swing.JSpinner spnScheduleDate;
    private javax.swing.JTable tblSchedules;
    private javax.swing.JTextField txtSearch;
    // End of variables declaration//GEN-END:variables
}
