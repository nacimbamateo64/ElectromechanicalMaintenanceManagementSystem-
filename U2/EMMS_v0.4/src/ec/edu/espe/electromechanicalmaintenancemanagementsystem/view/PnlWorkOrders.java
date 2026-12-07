package ec.edu.espe.electromechanicalmaintenancemanagementsystem.view;

import ec.edu.espe.electromechanicalmaintenancemanagementsystem.controller.AppContext;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.controller.WorkOrderController;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.Client;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.CostCalculator;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.CostSummary;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.Equipment;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.MaintenancePriceCatalog;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.MaintenanceService;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.MaintenanceTask;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.Part;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.PartUsage;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.Permission;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.ReportGenerator;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.Searchable;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.Technician;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.WorkOrder;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.WorkOrderService;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.WorkOrderStatus;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.GridLayout;
import java.math.BigDecimal;
import java.util.concurrent.Callable;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JSplitPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import javax.swing.table.DefaultTableModel;

/**
 * THURSDAY BUSINESS LOGIC: complete management of an electromechanical maintenance order.
 * Client -> equipment of the client -> service (automatic price) -> available technician ->
 * priority -> tasks -> parts with stock check -> costs (labor, discount, tax) -> state ->
 * completion (inventory, history) -> voucher in the Billing module.
 */
public class PnlWorkOrders extends ModulePanel {
    private static final String[] TASK_TYPES = {"Preventivo", "Correctivo", "Inspección", "Lubricación", "Limpieza",
        "Pruebas eléctricas", "General"};

    private final WorkOrderController controller;
    private WorkOrder current;

    // list of orders
    private final DefaultTableModel ordersModel = UiKit.readOnlyModel("N.º", "Cliente", "Servicio", "Prioridad",
            "Estado", "Total");
    private final JTable tblOrders = UiKit.table(ordersModel);
    private final JComboBox<String> cmbStatusFilter = new JComboBox<>(new String[]{"Todas", "Pendiente", "En proceso",
        "Completada", "Cancelada"});
    private final JTextField txtSearch = UiKit.textField(12);
    private final JButton btnNewOrder = UiKit.button("Nueva orden", UiKit.Kind.NEW);
    private final JButton btnRefresh = UiKit.button("Refrescar", UiKit.Kind.PRIMARY);

    // header of the detail
    private final JLabel lblOrderTitle = new JLabel();
    private final JLabel lblOrderStatus = new JLabel();

    // general data
    private final JComboBox<ComboItem> cmbClient = new JComboBox<>();
    private final JComboBox<ComboItem> cmbEquipment = new JComboBox<>();
    private final JComboBox<ComboItem> cmbService = new JComboBox<>();
    private final JLabel lblServicePrice = UiKit.label("-");
    private final JComboBox<ComboItem> cmbTechnician = new JComboBox<>();
    private final JComboBox<ComboItem> cmbPriority = new JComboBox<>();
    private final JTextArea txtDescription = new JTextArea(3, 20);
    private final JLabel lblDates = UiKit.label("-");
    private final JButton btnCreate = UiKit.button("Crear orden", UiKit.Kind.SAVE);
    private final JButton btnSaveGeneral = UiKit.button("Guardar cambios", UiKit.Kind.UPDATE);
    private final JButton btnClearGeneral = UiKit.button("Limpiar", UiKit.Kind.NEUTRAL);

    // tasks
    private final DefaultTableModel tasksModel = UiKit.readOnlyModel("ID", "Descripción", "Tipo", "Horas", "Obligatoria", "Estado");
    private final JTable tblTasks = UiKit.table(tasksModel);
    private final JTextField txtTask = UiKit.textField(16);
    private final JComboBox<String> cmbTaskType = new JComboBox<>(TASK_TYPES);
    private final JSpinner spnHours = new JSpinner(new SpinnerNumberModel(1.0, 0.5, 200.0, 0.5));
    private final JCheckBox chkMandatory = new JCheckBox("Obligatoria", true);
    private final JButton btnAddTask = UiKit.button("Agregar tarea", UiKit.Kind.NEW);
    private final JButton btnCompleteTask = UiKit.button("Marcar completada", UiKit.Kind.SAVE);
    private final JButton btnPendingTask = UiKit.button("Marcar pendiente", UiKit.Kind.UPDATE);
    private final JButton btnRemoveTask = UiKit.button("Quitar tarea", UiKit.Kind.DELETE);

    // parts and costs
    private final DefaultTableModel partsModel = UiKit.readOnlyModel("ID", "Repuesto", "Cantidad", "Precio unitario", "Subtotal");
    private final JTable tblParts = UiKit.table(partsModel);
    private final JComboBox<ComboItem> cmbPart = new JComboBox<>();
    private final JSpinner spnQuantity = new JSpinner(new SpinnerNumberModel(1, 1, 10000, 1));
    private final JButton btnAddPart = UiKit.button("Agregar repuesto", UiKit.Kind.NEW);
    private final JButton btnRemovePart = UiKit.button("Quitar repuesto", UiKit.Kind.DELETE);
    private final JLabel lblCostService = UiKit.label("-");
    private final JLabel lblCostServicePrice = valueLabel();
    private final JTextField txtLabor = UiKit.textField(8);
    private final JLabel lblCostParts = valueLabel();
    private final JLabel lblCostSubtotal = valueLabel();
    private final JTextField txtDiscount = UiKit.textField(8);
    private final JLabel lblCostBase = valueLabel();
    private final JTextField txtTaxRate = UiKit.textField(8);
    private final JLabel lblCostTax = valueLabel();
    private final JLabel lblCostTotal = valueLabel();
    private final JLabel lblCostMessage = UiKit.label(" ");
    private final JButton btnSaveCosts = UiKit.button("Guardar costos", UiKit.Kind.SAVE);

    // state actions
    private final JButton btnStart = UiKit.button("Iniciar orden", UiKit.Kind.NEW);
    private final JButton btnComplete = UiKit.button("Finalizar orden", UiKit.Kind.SAVE);
    private final JButton btnCancel = UiKit.button("Cancelar orden", UiKit.Kind.DELETE);

    private final JTabbedPane tabs = new JTabbedPane();
    private boolean loading;

    public PnlWorkOrders(AppContext context) {
        super(context, "Órdenes de trabajo", "Gestión integral de la orden: tareas, repuestos, costos, estado y cierre.");
        this.controller = new WorkOrderController(context);
        for (String priority : WorkOrderService.PRIORITIES) {
            cmbPriority.addItem(new ComboItem(0, priority, WorkOrderService.describePriority(priority)));
        }
        txtDescription.setLineWrap(true);
        txtDescription.setWrapStyleWord(true);
        txtDescription.setFont(Theme.FONT_UI);
        chkMandatory.setOpaque(false);
        lblCostTotal.setFont(Theme.FONT_MODULE_TITLE);
        lblCostTotal.setForeground(Theme.NAVY);
        lblOrderTitle.setFont(Theme.FONT_SECTION);
        lblOrderTitle.setForeground(Theme.NAVY);
        lblOrderStatus.setOpaque(true);
        lblOrderStatus.setFont(Theme.FONT_UI_BOLD);
        lblOrderStatus.setBorder(BorderFactory.createEmptyBorder(3, 10, 3, 10));
        setContent(buildBody());
        wireEvents();
        showNewOrderForm();
    }

    private static JLabel valueLabel() {
        JLabel label = new JLabel("$0.00", JLabel.RIGHT);
        label.setFont(Theme.FONT_UI_BOLD);
        label.setForeground(Theme.TEXT);
        return label;
    }

    // ------------------------------------------------------------------ layout

    private JSplitPane buildBody() {
        UiKit.setWidths(tblOrders, 40, 150, 160, 65, 90, 75);
        UiKit.statusColumn(tblOrders, 3);
        UiKit.statusColumn(tblOrders, 4);
        UiKit.alignRight(tblOrders, 5);
        JPanel listCard = UiKit.card();
        JPanel toolbar = new JPanel(new GridLayout(2, 1, 0, 6));
        toolbar.setOpaque(false);
        toolbar.add(UiKit.buttonRow(UiKit.label("Estado:"), cmbStatusFilter, UiKit.label(" Buscar:"), txtSearch));
        toolbar.add(UiKit.buttonRow(btnNewOrder, btnRefresh));
        listCard.add(toolbar, BorderLayout.NORTH);
        listCard.add(UiKit.scroll(tblOrders), BorderLayout.CENTER);

        tabs.setFont(Theme.FONT_UI_BOLD);
        tabs.addTab("Datos generales", scrollable(buildGeneralTab()));
        tabs.addTab("Tareas", buildTasksTab());
        tabs.addTab("Repuestos y costos", scrollable(buildCostsTab()));

        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.add(lblOrderTitle, BorderLayout.WEST);
        header.add(lblOrderStatus, BorderLayout.EAST);
        JPanel actions = UiKit.buttonRow(btnStart, btnComplete, btnCancel);
        JPanel detailCard = UiKit.card();
        detailCard.add(header, BorderLayout.NORTH);
        detailCard.add(tabs, BorderLayout.CENTER);
        detailCard.add(actions, BorderLayout.SOUTH);

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, listCard, detailCard);
        split.setResizeWeight(0.42);
        split.setDividerSize(8);
        split.setBorder(BorderFactory.createEmptyBorder());
        split.setOpaque(false);
        return split;
    }

    private static JScrollPane scrollable(JPanel panel) {
        JScrollPane scroll = ScrollablePanel.wrap(panel);
        scroll.getViewport().setOpaque(true);
        scroll.getViewport().setBackground(Theme.SURFACE);
        return scroll;
    }

    private JPanel buildGeneralTab() {
        JScrollPane description = new JScrollPane(txtDescription);
        description.setBorder(BorderFactory.createLineBorder(Theme.BORDER));
        JPanel panel = new UiKit.FormBuilder()
                .add("1. Cliente:", cmbClient)
                .add("2. Equipo del cliente:", cmbEquipment)
                .add("3. Servicio:", cmbService)
                .add("4. Precio del servicio:", lblServicePrice)
                .add("5. Técnico:", cmbTechnician)
                .add("6. Prioridad:", cmbPriority)
                .add("Descripción:", description)
                .add("Fechas:", lblDates)
                .addFull(UiKit.buttonRow(btnCreate, btnSaveGeneral, btnClearGeneral))
                .build();
        panel.setBorder(BorderFactory.createEmptyBorder(10, 8, 8, 8));
        panel.setOpaque(true);
        panel.setBackground(Theme.SURFACE);
        return panel;
    }

    private JPanel buildTasksTab() {
        UiKit.setWidths(tblTasks, 45, 230, 100, 55, 85, 95);
        UiKit.statusColumn(tblTasks, 4);
        UiKit.statusColumn(tblTasks, 5);
        JPanel form = new JPanel(new GridLayout(2, 1, 0, 6));
        form.setOpaque(false);
        form.add(UiKit.buttonRow(UiKit.label("7. Tarea:"), txtTask, cmbTaskType, UiKit.label("Horas:"), spnHours, chkMandatory));
        form.add(UiKit.buttonRow(btnAddTask, btnCompleteTask, btnPendingTask, btnRemoveTask));
        JPanel panel = new JPanel(new BorderLayout(0, 8));
        panel.setBackground(Theme.SURFACE);
        panel.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        panel.add(UiKit.scroll(tblTasks), BorderLayout.CENTER);
        panel.add(form, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel buildCostsTab() {
        UiKit.setWidths(tblParts, 40, 170, 65, 95, 90);
        UiKit.alignRight(tblParts, 3, 4);
        JPanel partsPanel = new JPanel(new BorderLayout(0, 6));
        partsPanel.setOpaque(false);
        partsPanel.add(UiKit.sectionTitle("8-9. Repuestos necesarios"), BorderLayout.NORTH);
        JScrollPane partsScroll = UiKit.scroll(tblParts);
        partsScroll.setPreferredSize(new java.awt.Dimension(300, 130));
        partsPanel.add(partsScroll, BorderLayout.CENTER);
        JPanel partForm = new JPanel(new GridLayout(2, 1, 0, 6));
        partForm.setOpaque(false);
        partForm.add(UiKit.buttonRow(UiKit.label("Repuesto:"), cmbPart, UiKit.label("Cantidad:"), spnQuantity));
        partForm.add(UiKit.buttonRow(btnAddPart, btnRemovePart));
        partsPanel.add(partForm, BorderLayout.SOUTH);

        JLabel note = UiKit.label("<html>El precio del servicio ya incluye la mano de obra estándar; registre solo trabajo "
                + "adicional. La tasa de impuesto es configurable con fines académicos.</html>");
        note.setFont(Theme.FONT_SMALL);
        lblCostMessage.setForeground(Theme.RED);
        JPanel costs = new UiKit.FormBuilder()
                .addFull(UiKit.sectionTitle("10. Cálculo del costo"))
                .add("Servicio seleccionado:", lblCostService)
                .add("Precio del servicio:", lblCostServicePrice)
                .add("Mano de obra adicional ($):", txtLabor)
                .add("Costo de repuestos:", lblCostParts)
                .add("Subtotal:", lblCostSubtotal)
                .add("Descuento autorizado ($):", txtDiscount)
                .add("Base imponible:", lblCostBase)
                .add("Tasa de impuesto (%):", txtTaxRate)
                .add("Impuesto:", lblCostTax)
                .add("TOTAL:", lblCostTotal)
                .addFull(lblCostMessage)
                .addFull(note)
                .addFull(UiKit.buttonRow(btnSaveCosts))
                .build();
        JPanel panel = new JPanel(new BorderLayout(0, 12));
        panel.setBackground(Theme.SURFACE);
        panel.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        panel.add(partsPanel, BorderLayout.NORTH);
        panel.add(costs, BorderLayout.CENTER);
        return panel;
    }

    // ------------------------------------------------------------------ events

    private void wireEvents() {
        tblOrders.getSelectionModel().addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting() && !loading) {
                int row = tblOrders.getSelectedRow();
                if (row >= 0) {
                    loadOrder(controller.findOrder((Integer) ordersModel.getValueAt(tblOrders.convertRowIndexToModel(row), 0)));
                }
            }
        });
        cmbStatusFilter.addActionListener(event -> fillOrdersTable());
        txtSearch.getDocument().addDocumentListener(SimpleDocumentListener.of(this::fillOrdersTable));
        btnNewOrder.addActionListener(event -> showNewOrderForm());
        btnClearGeneral.addActionListener(event -> showNewOrderForm());
        btnRefresh.addActionListener(event -> runTask("Leyendo órdenes desde MongoDB Atlas...", () -> {
            context.reload();
            return null;
        }, ignored -> context.fireDataChanged()));
        cmbClient.addActionListener(event -> {
            if (!loading) {
                fillEquipmentCombo(ComboItem.selectedId(cmbClient));
            }
        });
        cmbService.addActionListener(event -> {
            if (!loading) {
                serviceChanged();
            }
        });
        btnCreate.addActionListener(event -> createOrder());
        btnSaveGeneral.addActionListener(event -> saveGeneralChanges());
        btnAddTask.addActionListener(event -> addTask());
        btnCompleteTask.addActionListener(event -> markTask(true));
        btnPendingTask.addActionListener(event -> markTask(false));
        btnRemoveTask.addActionListener(event -> removeTask());
        btnAddPart.addActionListener(event -> addPart());
        btnRemovePart.addActionListener(event -> removePart());
        btnSaveCosts.addActionListener(event -> saveCosts());
        btnStart.addActionListener(event -> changeState("start"));
        btnComplete.addActionListener(event -> changeState("complete"));
        btnCancel.addActionListener(event -> changeState("cancel"));
        for (JTextField field : new JTextField[]{txtLabor, txtDiscount, txtTaxRate}) {
            field.getDocument().addDocumentListener(SimpleDocumentListener.of(this::recalculate));
        }
        tblTasks.getSelectionModel().addListSelectionListener(event -> updateButtons());
        tblParts.getSelectionModel().addListSelectionListener(event -> updateButtons());
    }

    // ------------------------------------------------------------------ data

    @Override
    public void refreshData() {
        loading = true;
        try {
            int clientId = ComboItem.selectedId(cmbClient);
            cmbClient.removeAllItems();
            for (Client client : controller.getClients()) {
                cmbClient.addItem(new ComboItem(client.getClientId(), client.getClientId() + " - " + client.getName()));
            }
            ComboItem.select(cmbClient, clientId);
            int serviceId = ComboItem.selectedId(cmbService);
            cmbService.removeAllItems();
            for (MaintenanceService service : controller.getActiveServices()) {
                cmbService.addItem(new ComboItem(service.getServiceId(), service.getServiceName() + " ("
                        + service.getCategory() + ")"));
            }
            ComboItem.select(cmbService, serviceId);
            int partId = ComboItem.selectedId(cmbPart);
            cmbPart.removeAllItems();
            for (Part part : controller.getParts()) {
                cmbPart.addItem(new ComboItem(part.getPartId(), part.getName() + " - disp. " + part.getStockQuantity()
                        + " - " + ReportGenerator.money(part.getUnitPrice())));
            }
            ComboItem.select(cmbPart, partId);
        } finally {
            loading = false;
        }
        fillOrdersTable();
        if (current != null) {
            WorkOrder reloaded = context.getState().findOrder(current.getWorkOrderId());
            if (reloaded != null) {
                loadOrder(reloaded);
                selectOrderRow(reloaded.getWorkOrderId());
            } else {
                showNewOrderForm();
            }
        } else {
            fillEquipmentCombo(ComboItem.selectedId(cmbClient));
            fillTechnicianCombo(null);
            serviceChanged();
        }
    }

    private void fillOrdersTable() {
        loading = true;
        try {
            ordersModel.setRowCount(0);
            String status = (String) cmbStatusFilter.getSelectedItem();
            String term = txtSearch.getText().trim();
            java.util.List<WorkOrder> orders = controller.getVisibleOrders();
            orders.sort((a, b) -> Integer.compare(b.getWorkOrderId(), a.getWorkOrderId()));
            for (WorkOrder order : orders) {
                String label = order.getStatusType().getLabel();
                String client = controller.clientName(order.getClientId());
                String equipment = controller.equipmentName(order.getEquipmentId());
                if (!"Todas".equals(status) && !status.equals(label)) {
                    continue;
                }
                if (!term.isEmpty() && !(String.valueOf(order.getWorkOrderId()).equals(term)
                        || Searchable.containsIgnoreCase(client, term) || Searchable.containsIgnoreCase(equipment, term)
                        || Searchable.containsIgnoreCase(order.getServiceName(), term))) {
                    continue;
                }
                ordersModel.addRow(new Object[]{order.getWorkOrderId(), client,
                    order.getServiceName().isEmpty() ? order.getDescription() : order.getServiceName(),
                    WorkOrderService.describePriority(order.getPriority()), label,
                    ReportGenerator.money(order.calculateBillableTotal())});
            }
            setRecordCount(ordersModel.getRowCount());
            if (current != null) {
                selectOrderRow(current.getWorkOrderId());
            }
        } finally {
            loading = false;
        }
    }

    private void selectOrderRow(int orderId) {
        for (int row = 0; row < ordersModel.getRowCount(); row++) {
            if (ordersModel.getValueAt(row, 0).equals(orderId)) {
                int view = tblOrders.convertRowIndexToView(row);
                if (view >= 0) {
                    boolean previous = loading;
                    loading = true;
                    tblOrders.setRowSelectionInterval(view, view);
                    tblOrders.scrollRectToVisible(tblOrders.getCellRect(view, 0, true));
                    loading = previous;
                }
                return;
            }
        }
    }

    /** Opens an order from another module (for example the task list). */
    public void openOrder(int orderId) {
        current = controller.findOrder(orderId);
        cmbStatusFilter.setSelectedIndex(0);
        txtSearch.setText("");
        refreshData();
    }

    private void fillEquipmentCombo(int clientId) {
        cmbEquipment.removeAllItems();
        for (Equipment equipment : controller.getEquipmentOf(clientId)) {
            cmbEquipment.addItem(new ComboItem(equipment.getEquipmentId(), equipment.getName() + " (serie "
                    + equipment.getSerialNumber() + ")"));
        }
        if (cmbEquipment.getItemCount() == 0) {
            cmbEquipment.addItem(new ComboItem(0, "El cliente no tiene equipos registrados"));
        }
    }

    /** Only available technicians (plus the one already assigned to the order). */
    private void fillTechnicianCombo(WorkOrder order) {
        cmbTechnician.removeAllItems();
        cmbTechnician.addItem(new ComboItem(0, "Sin asignar"));
        Technician assigned = order == null ? null : order.getTechnician();
        if (assigned != null) {
            cmbTechnician.addItem(new ComboItem(assigned.getTechnicianId(), assigned.getName() + " (asignado)"));
        }
        for (Technician technician : controller.getTechnicians()) {
            if (technician.isAvailable() && technician != assigned) {
                cmbTechnician.addItem(new ComboItem(technician.getTechnicianId(), technician.getName() + " - "
                        + technician.getExpertise()));
            }
        }
        ComboItem.select(cmbTechnician, assigned == null ? 0 : assigned.getTechnicianId());
    }

    private void serviceChanged() {
        MaintenanceService service = MaintenancePriceCatalog.findById(ComboItem.selectedId(cmbService));
        if (service == null) {
            lblServicePrice.setText("-");
            return;
        }
        boolean keepsOldPrice = current != null && current.getServiceId() == service.getServiceId();
        BigDecimal price = keepsOldPrice ? current.calculatePrice() : service.calculatePrice();
        lblServicePrice.setText(ReportGenerator.money(price) + "  -  " + service.getCategory()
                + (keepsOldPrice ? " (precio registrado en la orden)" : " (precio actual del catálogo)"));
        if (current == null) {
            ComboItem.selectCode(cmbPriority, capitalize(service.getDefaultPriority()));
        }
    }

    private static String capitalize(String value) {
        return value == null || value.isEmpty() ? "Medium" : Character.toUpperCase(value.charAt(0)) + value.substring(1);
    }

    private void showNewOrderForm() {
        current = null;
        loading = true;
        tblOrders.clearSelection();
        loading = false;
        lblOrderTitle.setText("Nueva orden de trabajo");
        paintStatus(null);
        cmbClient.setEnabled(true);
        cmbEquipment.setEnabled(true);
        txtDescription.setText("");
        lblDates.setText("Se registrará con la fecha de hoy");
        fillEquipmentCombo(ComboItem.selectedId(cmbClient));
        fillTechnicianCombo(null);
        serviceChanged();
        tasksModel.setRowCount(0);
        partsModel.setRowCount(0);
        txtLabor.setText("0.00");
        txtDiscount.setText("0.00");
        txtTaxRate.setText(WorkOrderService.DEFAULT_TAX_RATE.toPlainString());
        tabs.setSelectedIndex(0);
        updateButtons();
        recalculate();
    }

    private void loadOrder(WorkOrder order) {
        current = order;
        loading = true;
        try {
            lblOrderTitle.setText("Orden #" + order.getWorkOrderId() + "  -  " + controller.clientName(order.getClientId()));
            paintStatus(order.getStatusType());
            ComboItem.select(cmbClient, order.getClientId());
            cmbClient.setEnabled(false);
            fillEquipmentCombo(order.getClientId());
            ComboItem.select(cmbEquipment, order.getEquipmentId());
            cmbEquipment.setEnabled(false);
            if (order.getServiceId() > 0) {
                ComboItem.select(cmbService, order.getServiceId());
            }
            fillTechnicianCombo(order);
            ComboItem.selectCode(cmbPriority, order.getPriority());
            txtDescription.setText(order.getDescription());
            lblDates.setText("Creada: " + order.getCreationDate()
                    + (order.getCompletedDate().isEmpty() ? "" : "   Cierre: " + order.getCompletedDate())
                    + (order.hasVoucher() ? "   Comprobante: " + order.getVoucherNumber() : ""));
            tasksModel.setRowCount(0);
            for (MaintenanceTask task : order.getTasks()) {
                tasksModel.addRow(new Object[]{task.getTaskId(), task.getTaskDescription(), task.getTaskType(),
                    task.getEstimatedDuration(), task.isMandatory() ? "Sí" : "No",
                    task.getIsCompleted() ? "Completada" : "Pendiente"});
            }
            partsModel.setRowCount(0);
            for (PartUsage usage : order.getPartUsages()) {
                partsModel.addRow(new Object[]{usage.getPartId(), usage.getPartName(), usage.getQuantity(),
                    ReportGenerator.money(usage.getUnitPrice()), ReportGenerator.money(usage.calculatePrice())});
            }
            txtLabor.setText(order.getAdditionalLabor().toPlainString());
            txtDiscount.setText(order.getDiscount().toPlainString());
            txtTaxRate.setText(order.getTaxRate().toPlainString());
        } finally {
            loading = false;
        }
        serviceChanged();
        recalculate();
        updateButtons();
    }

    private void paintStatus(WorkOrderStatus status) {
        if (status == null) {
            lblOrderStatus.setText("Nueva");
            lblOrderStatus.setBackground(Theme.TABLE_HEADER);
            lblOrderStatus.setForeground(Theme.NAVY);
            return;
        }
        Color[] colors = UiKit.statusColors(status.getLabel());
        lblOrderStatus.setText(status.getLabel());
        lblOrderStatus.setBackground(colors[0]);
        lblOrderStatus.setForeground(colors[1]);
    }

    /** Live calculation: runs every time a value changes (nothing is saved). */
    private void recalculate() {
        try {
            BigDecimal labor = CostCalculator.parseAmount(txtLabor.getText(), "La mano de obra adicional");
            BigDecimal discount = CostCalculator.parseAmount(txtDiscount.getText(), "El descuento");
            BigDecimal rate = CostCalculator.parseAmount(txtTaxRate.getText(), "La tasa de impuesto");
            CostSummary summary;
            if (current == null) {
                MaintenanceService service = MaintenancePriceCatalog.findById(ComboItem.selectedId(cmbService));
                BigDecimal price = service == null ? BigDecimal.ZERO : service.calculatePrice();
                summary = CostCalculator.calculate(price, labor, java.util.List.of(), discount, rate);
                lblCostService.setText(service == null ? "-" : service.getServiceName());
            } else {
                summary = controller.previewCost(current.getWorkOrderId(), labor, discount, rate);
                lblCostService.setText(current.getServiceName().isEmpty() ? current.getDescription() : current.getServiceName());
            }
            lblCostServicePrice.setText(ReportGenerator.money(summary.getServicePrice()));
            lblCostParts.setText(ReportGenerator.money(summary.getPartsCost()));
            lblCostSubtotal.setText(ReportGenerator.money(summary.getSubtotal()));
            lblCostBase.setText(ReportGenerator.money(summary.getTaxableBase()));
            lblCostTax.setText(ReportGenerator.money(summary.getTax()));
            lblCostTotal.setText(ReportGenerator.money(summary.getTotal()));
            lblCostMessage.setText(" ");
        } catch (IllegalArgumentException exception) {
            lblCostMessage.setText(exception.getMessage());
            lblCostTotal.setText("-");
        }
    }

    // ------------------------------------------------------------------ permissions / buttons

    private void updateButtons() {
        boolean isNew = current == null;
        boolean open = current != null && current.canBeModified();
        boolean canCreate = context.can(Permission.CREATE_ORDERS);
        boolean canExecute = context.can(Permission.EXECUTE_ORDERS);
        boolean canWork = canCreate || canExecute;
        btnNewOrder.setEnabled(canCreate);
        btnCreate.setVisible(isNew);
        btnCreate.setEnabled(canCreate);
        btnSaveGeneral.setVisible(!isNew);
        btnSaveGeneral.setEnabled(open && canCreate);
        cmbService.setEnabled((isNew || open) && canCreate);
        cmbTechnician.setEnabled((isNew || open) && canCreate);
        cmbPriority.setEnabled((isNew || open) && canCreate);
        txtDescription.setEditable(isNew && canCreate);
        boolean taskSelected = tblTasks.getSelectedRow() >= 0;
        btnAddTask.setEnabled(open && canWork);
        btnCompleteTask.setEnabled(open && canExecute && taskSelected);
        btnPendingTask.setEnabled(open && canExecute && taskSelected);
        btnRemoveTask.setEnabled(open && canWork && taskSelected);
        btnAddPart.setEnabled(open && canWork);
        btnRemovePart.setEnabled(open && canWork && tblParts.getSelectedRow() >= 0);
        txtLabor.setEditable(open && canCreate);
        txtDiscount.setEditable(open && canCreate);
        txtTaxRate.setEditable(open && canCreate);
        btnSaveCosts.setEnabled(open && canCreate);
        btnStart.setEnabled(open && canWork && current.getStatusType() == WorkOrderStatus.PENDING);
        btnComplete.setEnabled(open && canExecute);
        btnCancel.setEnabled(open && context.can(Permission.CANCEL_ORDERS));
    }

    // ------------------------------------------------------------------ operations

    /** Runs an operation on the current order and reloads the screen when it succeeds. */
    private <T> void operate(String busy, Callable<T> action, String successMessage) {
        runTask(busy, action, result -> {
            context.fireDataChanged();
            refreshData();
            if (successMessage != null) {
                info(successMessage);
            }
        });
    }

    private void createOrder() {
        int clientId = ComboItem.selectedId(cmbClient);
        int equipmentId = ComboItem.selectedId(cmbEquipment);
        int serviceId = ComboItem.selectedId(cmbService);
        int technicianId = ComboItem.selectedId(cmbTechnician);
        String priority = ComboItem.selectedCode(cmbPriority);
        String description = txtDescription.getText();
        runTask("Creando orden en MongoDB Atlas...",
                () -> controller.createOrder(clientId, equipmentId, serviceId, technicianId, priority, description), order -> {
                    current = order;
                    context.fireDataChanged();
                    refreshData();
                    tabs.setSelectedIndex(1);
                    info("Orden #" + order.getWorkOrderId() + " creada con estado Pendiente.\nPrecio del servicio: "
                            + ReportGenerator.money(order.calculatePrice()) + ". Continúe con las tareas y los repuestos.");
                });
    }

    private void saveGeneralChanges() {
        if (current == null) {
            return;
        }
        int orderId = current.getWorkOrderId();
        int serviceId = ComboItem.selectedId(cmbService);
        int technicianId = ComboItem.selectedId(cmbTechnician);
        String priority = ComboItem.selectedCode(cmbPriority);
        boolean serviceChanged = serviceId != current.getServiceId();
        boolean technicianChanged = technicianId > 0 && (current.getTechnician() == null
                || current.getTechnician().getTechnicianId() != technicianId);
        if (serviceChanged && !confirm("Al cambiar el servicio se aplicará el precio ACTUAL del catálogo. ¿Continuar?",
                "Cambiar servicio")) {
            return;
        }
        operate("Guardando cambios...", () -> {
            if (serviceChanged) {
                controller.changeService(orderId, serviceId);
            }
            if (technicianChanged) {
                controller.assignTechnician(orderId, technicianId);
            }
            controller.updatePriority(orderId, priority);
            return null;
        }, "Cambios de la orden #" + orderId + " guardados.");
    }

    private void addTask() {
        if (current == null) {
            return;
        }
        int orderId = current.getWorkOrderId();
        String description = txtTask.getText();
        String type = (String) cmbTaskType.getSelectedItem();
        float hours = ((Double) spnHours.getValue()).floatValue();
        boolean mandatory = chkMandatory.isSelected();
        operate("Agregando tarea...", () -> controller.addTask(orderId, description, type, hours, mandatory), null);
        txtTask.setText("");
    }

    private int selectedTaskId() {
        int row = tblTasks.getSelectedRow();
        return row < 0 ? -1 : (Integer) tasksModel.getValueAt(tblTasks.convertRowIndexToModel(row), 0);
    }

    private void markTask(boolean completed) {
        int taskId = selectedTaskId();
        if (current == null || taskId < 0) {
            warn("Seleccione una tarea.");
            return;
        }
        int orderId = current.getWorkOrderId();
        operate("Registrando tarea...", () -> {
            controller.setTaskCompleted(orderId, taskId, completed);
            return null;
        }, null);
    }

    private void removeTask() {
        int taskId = selectedTaskId();
        if (current == null || taskId < 0) {
            warn("Seleccione una tarea.");
            return;
        }
        if (!confirm("¿Quitar la tarea #" + taskId + " de la orden?", "Confirmar")) {
            return;
        }
        int orderId = current.getWorkOrderId();
        operate("Quitando tarea...", () -> {
            controller.removeTask(orderId, taskId);
            return null;
        }, null);
    }

    private void addPart() {
        if (current == null) {
            return;
        }
        int orderId = current.getWorkOrderId();
        int partId = ComboItem.selectedId(cmbPart);
        int quantity = (Integer) spnQuantity.getValue();
        operate("Verificando disponibilidad y agregando repuesto...", () -> {
            controller.addPart(orderId, partId, quantity);
            return null;
        }, null);
    }

    private void removePart() {
        int row = tblParts.getSelectedRow();
        if (current == null || row < 0) {
            warn("Seleccione un repuesto de la orden.");
            return;
        }
        int orderId = current.getWorkOrderId();
        int partId = (Integer) partsModel.getValueAt(tblParts.convertRowIndexToModel(row), 0);
        operate("Quitando repuesto...", () -> {
            controller.removePart(orderId, partId);
            return null;
        }, null);
    }

    private void saveCosts() {
        if (current == null) {
            return;
        }
        int orderId = current.getWorkOrderId();
        BigDecimal labor;
        BigDecimal discount;
        BigDecimal rate;
        try {
            labor = CostCalculator.parseAmount(txtLabor.getText(), "La mano de obra adicional");
            discount = CostCalculator.parseAmount(txtDiscount.getText(), "El descuento");
            rate = CostCalculator.parseAmount(txtTaxRate.getText(), "La tasa de impuesto");
        } catch (IllegalArgumentException exception) {
            BackgroundTask.showError(this, exception);
            return;
        }
        operate("Guardando costos...", () -> {
            controller.updateAdjustments(orderId, labor, discount, rate);
            return null;
        }, "Costos de la orden #" + orderId + " guardados.");
    }

    private void changeState(String action) {
        if (current == null) {
            return;
        }
        int orderId = current.getWorkOrderId();
        switch (action) {
            case "start":
                operate("Iniciando orden...", () -> {
                    controller.startOrder(orderId);
                    return null;
                }, "La orden #" + orderId + " está en proceso.");
                break;
            case "complete":
                if (!confirm("¿Finalizar la orden #" + orderId + "?\nSe descontarán del inventario los repuestos utilizados "
                        + "y la orden ya no podrá modificarse.", "Finalizar orden")) {
                    return;
                }
                runTask("Finalizando orden...", () -> controller.completeOrder(orderId), result -> {
                    context.fireDataChanged();
                    refreshData();
                    StringBuilder message = new StringBuilder("Orden #" + orderId + " completada.\nTotal: "
                            + ReportGenerator.money(result.getOrder().calculateCostSummary().getTotal())
                            + "\nRepuestos descontados del inventario: " + result.getChangedParts().size()
                            + "\nHistorial registrado: #" + result.getHistory().getHistoryId());
                    if (!result.getNewAlerts().isEmpty()) {
                        message.append("\nAlertas de stock bajo generadas: ").append(result.getNewAlerts().size());
                    }
                    message.append("\n\nPuede generar el comprobante en Facturación y costos.");
                    info(message.toString());
                });
                break;
            default:
                if (!confirm("¿Cancelar la orden #" + orderId + "? El técnico quedará disponible.", "Cancelar orden")) {
                    return;
                }
                operate("Cancelando orden...", () -> {
                    controller.cancelOrder(orderId);
                    return null;
                }, "La orden #" + orderId + " fue cancelada.");
                break;
        }
    }
}
