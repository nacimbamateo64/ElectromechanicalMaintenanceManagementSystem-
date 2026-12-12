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
import java.awt.Color;
import java.math.BigDecimal;
import java.util.concurrent.Callable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;

/**
 * THURSDAY BUSINESS LOGIC: complete management of an electromechanical maintenance order.
 * Client -> equipment of the client -> service (automatic price) -> available technician ->
 * priority -> tasks -> parts with stock check -> costs (labor, discount, tax) -> state ->
 * completion (inventory, history) -> voucher in the Billing module.
 * <p>
 * Screen designed with the NetBeans GUI builder (FrmWorkOrders.form). Every button only calls its
 * method; the logic of the module is in the methods of this class and in the controller.
 *
 * @author Nacimba Mateo, Group5, @ESPE
 */
public class FrmWorkOrders extends ModuleForm {

    private final WorkOrderController controller;
    private WorkOrder current;
    private boolean loading;
    private DefaultTableModel ordersModel;
    private DefaultTableModel tasksModel;
    private DefaultTableModel partsModel;

    public FrmWorkOrders(AppContext context) {
        super(context);
        this.controller = new WorkOrderController(context);
        initComponents();
        configureComponents();
        showNewOrderForm();
    }

    /** Style and behaviour that the designer cannot express (hover colours, renderers, listeners). */
    private void configureComponents() {
        UiKit.styleButton(btnNewOrder, UiKit.Kind.NEW);
        UiKit.styleButton(btnRefresh, UiKit.Kind.PRIMARY);
        UiKit.styleButton(btnCreateOrder, UiKit.Kind.SAVE);
        UiKit.styleButton(btnSaveGeneral, UiKit.Kind.UPDATE);
        UiKit.styleButton(btnClearGeneral, UiKit.Kind.NEUTRAL);
        UiKit.styleButton(btnAddTask, UiKit.Kind.NEW);
        UiKit.styleButton(btnCompleteTask, UiKit.Kind.SAVE);
        UiKit.styleButton(btnPendingTask, UiKit.Kind.UPDATE);
        UiKit.styleButton(btnRemoveTask, UiKit.Kind.DELETE);
        UiKit.styleButton(btnAddPart, UiKit.Kind.NEW);
        UiKit.styleButton(btnRemovePart, UiKit.Kind.DELETE);
        UiKit.styleButton(btnSaveCosts, UiKit.Kind.SAVE);
        UiKit.styleButton(btnStartOrder, UiKit.Kind.NEW);
        UiKit.styleButton(btnCompleteOrder, UiKit.Kind.SAVE);
        UiKit.styleButton(btnCancelOrder, UiKit.Kind.DELETE);
        loading = true;
        for (String priority : WorkOrderService.PRIORITIES) {
            cmbPriority.addItem(new ComboItem(0, priority, WorkOrderService.describePriority(priority)));
        }
        loading = false;
        ordersModel = UiKit.prepareTable(tblOrders);
        UiKit.setWidths(tblOrders, 40, 150, 160, 65, 90, 75);
        UiKit.statusColumn(tblOrders, 3);
        UiKit.statusColumn(tblOrders, 4);
        UiKit.alignRight(tblOrders, 5);
        tasksModel = UiKit.prepareTable(tblTasks);
        UiKit.setWidths(tblTasks, 45, 230, 100, 55, 85, 95);
        UiKit.statusColumn(tblTasks, 4);
        UiKit.statusColumn(tblTasks, 5);
        partsModel = UiKit.prepareTable(tblParts);
        UiKit.setWidths(tblParts, 40, 170, 65, 95, 90);
        UiKit.alignRight(tblParts, 3, 4);
        configureTabScroll(scrGeneral);
        configureTabScroll(scrCosts);
        tblOrders.getSelectionModel().addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting() && !loading) {
                openSelectedOrder();
            }
        });
        txtSearch.getDocument().addDocumentListener(SimpleDocumentListener.of(this::fillOrdersTable));
        for (JTextField field : new JTextField[]{txtLabor, txtDiscount, txtTaxRate}) {
            field.getDocument().addDocumentListener(SimpleDocumentListener.of(this::recalculate));
        }
        tblTasks.getSelectionModel().addListSelectionListener(event -> updateButtons());
        tblParts.getSelectionModel().addListSelectionListener(event -> updateButtons());
    }

    /** White background and smooth wheel of the scrollable tabs. */
    private static void configureTabScroll(javax.swing.JScrollPane scroll) {
        UiKit.styleFormScroll(scroll);
        scroll.getViewport().setOpaque(true);
        scroll.getViewport().setBackground(Theme.SURFACE);
    }

    // ------------------------------------------------------------------ data

    @Override
    public void refreshData() {
        loading = true;
        try {
            loadClientCombo();
            loadServiceCombo();
            loadPartCombo();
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

    private void loadClientCombo() {
        int clientId = ComboItem.selectedId(cmbClient);
        cmbClient.removeAllItems();
        for (Client client : controller.getClients()) {
            cmbClient.addItem(new ComboItem(client.getClientId(), client.getClientId() + " - " + client.getName()));
        }
        ComboItem.select(cmbClient, clientId);
    }

    private void loadServiceCombo() {
        int serviceId = ComboItem.selectedId(cmbService);
        cmbService.removeAllItems();
        for (MaintenanceService service : controller.getActiveServices()) {
            cmbService.addItem(new ComboItem(service.getServiceId(), service.getServiceName() + " ("
                    + service.getCategory() + ")"));
        }
        ComboItem.select(cmbService, serviceId);
    }

    private void loadPartCombo() {
        int partId = ComboItem.selectedId(cmbPart);
        cmbPart.removeAllItems();
        for (Part part : controller.getParts()) {
            cmbPart.addItem(new ComboItem(part.getPartId(), part.getName() + " - disp. " + part.getStockQuantity()
                    + " - " + ReportGenerator.money(part.getUnitPrice())));
        }
        ComboItem.select(cmbPart, partId);
    }

    private void reloadFromDatabase() {
        runTask("Leyendo órdenes desde MongoDB Atlas...", () -> {
            context.reload();
            return null;
        }, ignored -> context.fireDataChanged());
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
            showRecordCount(lblRecordCount, ordersModel.getRowCount());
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

    private void openSelectedOrder() {
        int row = tblOrders.getSelectedRow();
        if (row >= 0) {
            loadOrder(controller.findOrder((Integer) ordersModel.getValueAt(tblOrders.convertRowIndexToModel(row), 0)));
        }
    }

    /** Opens an order from another module (for example the task list). */
    public void openOrder(int orderId) {
        current = controller.findOrder(orderId);
        cmbStatusFilter.setSelectedIndex(0);
        txtSearch.setText("");
        refreshData();
    }

    private void clientChanged() {
        if (!loading) {
            fillEquipmentCombo(ComboItem.selectedId(cmbClient));
        }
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
            lblServicePriceValue.setText("-");
            return;
        }
        boolean keepsOldPrice = current != null && current.getServiceId() == service.getServiceId();
        BigDecimal price = keepsOldPrice ? current.calculatePrice() : service.calculatePrice();
        lblServicePriceValue.setText(ReportGenerator.money(price) + "  -  " + service.getCategory()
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
        txaOrderDescription.setText("");
        lblDatesValue.setText("Se registrará con la fecha de hoy");
        fillEquipmentCombo(ComboItem.selectedId(cmbClient));
        fillTechnicianCombo(null);
        serviceChanged();
        tasksModel.setRowCount(0);
        partsModel.setRowCount(0);
        txtLabor.setText("0.00");
        txtDiscount.setText("0.00");
        txtTaxRate.setText(WorkOrderService.DEFAULT_TAX_RATE.toPlainString());
        tabOrder.setSelectedIndex(0);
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
            txaOrderDescription.setText(order.getDescription());
            lblDatesValue.setText("Creada: " + order.getCreationDate()
                    + (order.getCompletedDate().isEmpty() ? "" : "   Cierre: " + order.getCompletedDate())
                    + (order.hasVoucher() ? "   Comprobante: " + order.getVoucherNumber() : ""));
            loadTasks(order);
            loadParts(order);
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

    private void loadTasks(WorkOrder order) {
        tasksModel.setRowCount(0);
        for (MaintenanceTask task : order.getTasks()) {
            tasksModel.addRow(new Object[]{task.getTaskId(), task.getTaskDescription(), task.getTaskType(),
                task.getEstimatedDuration(), task.isMandatory() ? "Sí" : "No",
                task.getIsCompleted() ? "Completada" : "Pendiente"});
        }
    }

    private void loadParts(WorkOrder order) {
        partsModel.setRowCount(0);
        for (PartUsage usage : order.getPartUsages()) {
            partsModel.addRow(new Object[]{usage.getPartId(), usage.getPartName(), usage.getQuantity(),
                ReportGenerator.money(usage.getUnitPrice()), ReportGenerator.money(usage.calculatePrice())});
        }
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
                lblCostServiceValue.setText(service == null ? "-" : service.getServiceName());
            } else {
                summary = controller.previewCost(current.getWorkOrderId(), labor, discount, rate);
                lblCostServiceValue.setText(current.getServiceName().isEmpty() ? current.getDescription() : current.getServiceName());
            }
            lblCostServicePriceValue.setText(ReportGenerator.money(summary.getServicePrice()));
            lblCostPartsValue.setText(ReportGenerator.money(summary.getPartsCost()));
            lblCostSubtotalValue.setText(ReportGenerator.money(summary.getSubtotal()));
            lblCostBaseValue.setText(ReportGenerator.money(summary.getTaxableBase()));
            lblCostTaxValue.setText(ReportGenerator.money(summary.getTax()));
            lblCostTotalValue.setText(ReportGenerator.money(summary.getTotal()));
            lblCostMessage.setText(" ");
        } catch (IllegalArgumentException exception) {
            lblCostMessage.setText(exception.getMessage());
            lblCostTotalValue.setText("-");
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
        btnCreateOrder.setVisible(isNew);
        btnCreateOrder.setEnabled(canCreate);
        btnSaveGeneral.setVisible(!isNew);
        btnSaveGeneral.setEnabled(open && canCreate);
        cmbService.setEnabled((isNew || open) && canCreate);
        cmbTechnician.setEnabled((isNew || open) && canCreate);
        cmbPriority.setEnabled((isNew || open) && canCreate);
        txaOrderDescription.setEditable(isNew && canCreate);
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
        btnStartOrder.setEnabled(open && canWork && current.getStatusType() == WorkOrderStatus.PENDING);
        btnCompleteOrder.setEnabled(open && canExecute);
        btnCancelOrder.setEnabled(open && context.can(Permission.CANCEL_ORDERS));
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
        String description = txaOrderDescription.getText();
        runTask("Creando orden en MongoDB Atlas...",
                () -> controller.createOrder(clientId, equipmentId, serviceId, technicianId, priority, description), order -> {
                    current = order;
                    context.fireDataChanged();
                    refreshData();
                    tabOrder.setSelectedIndex(1);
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

    /** Start, complete (inventory, history) or cancel the current order. */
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
                completeOrder(orderId);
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

    private void completeOrder(int orderId) {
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
        splWorkOrders = new javax.swing.JSplitPane();
        pnlOrdersCard = new javax.swing.JPanel();
        pnlOrdersToolbar = new javax.swing.JPanel();
        pnlOrdersFilter = new javax.swing.JPanel();
        lblStatusFilter = new javax.swing.JLabel();
        cmbStatusFilter = new javax.swing.JComboBox<>();
        lblSearch = new javax.swing.JLabel();
        txtSearch = new javax.swing.JTextField();
        pnlOrdersButtons = new javax.swing.JPanel();
        btnNewOrder = new javax.swing.JButton();
        btnRefresh = new javax.swing.JButton();
        scrOrders = new javax.swing.JScrollPane();
        tblOrders = new javax.swing.JTable();
        pnlDetailCard = new javax.swing.JPanel();
        pnlDetailHeader = new javax.swing.JPanel();
        lblOrderTitle = new javax.swing.JLabel();
        lblOrderStatus = new javax.swing.JLabel();
        tabOrder = new javax.swing.JTabbedPane();
        scrGeneral = new javax.swing.JScrollPane();
        pnlGeneralHolder = new ScrollablePanel();
        pnlGeneral = new javax.swing.JPanel();
        lblClient = new javax.swing.JLabel();
        cmbClient = new javax.swing.JComboBox<>();
        lblEquipment = new javax.swing.JLabel();
        cmbEquipment = new javax.swing.JComboBox<>();
        lblService = new javax.swing.JLabel();
        cmbService = new javax.swing.JComboBox<>();
        lblServicePrice = new javax.swing.JLabel();
        lblServicePriceValue = new javax.swing.JLabel();
        lblTechnician = new javax.swing.JLabel();
        cmbTechnician = new javax.swing.JComboBox<>();
        lblPriority = new javax.swing.JLabel();
        cmbPriority = new javax.swing.JComboBox<>();
        lblOrderDescription = new javax.swing.JLabel();
        scrOrderDescription = new javax.swing.JScrollPane();
        txaOrderDescription = new javax.swing.JTextArea();
        lblDates = new javax.swing.JLabel();
        lblDatesValue = new javax.swing.JLabel();
        pnlGeneralButtons = new javax.swing.JPanel();
        btnCreateOrder = new javax.swing.JButton();
        btnSaveGeneral = new javax.swing.JButton();
        btnClearGeneral = new javax.swing.JButton();
        lblGeneralFiller = new javax.swing.JLabel();
        pnlTasksTab = new javax.swing.JPanel();
        scrTasks = new javax.swing.JScrollPane();
        tblTasks = new javax.swing.JTable();
        pnlTaskForm = new javax.swing.JPanel();
        pnlTaskFields = new javax.swing.JPanel();
        lblTask = new javax.swing.JLabel();
        txtTask = new javax.swing.JTextField();
        cmbTaskType = new javax.swing.JComboBox<>();
        lblHours = new javax.swing.JLabel();
        spnHours = new javax.swing.JSpinner();
        chkMandatory = new javax.swing.JCheckBox();
        pnlTaskButtons = new javax.swing.JPanel();
        btnAddTask = new javax.swing.JButton();
        btnCompleteTask = new javax.swing.JButton();
        btnPendingTask = new javax.swing.JButton();
        btnRemoveTask = new javax.swing.JButton();
        scrCosts = new javax.swing.JScrollPane();
        pnlCostsHolder = new ScrollablePanel();
        pnlCostsTab = new javax.swing.JPanel();
        pnlPartsSection = new javax.swing.JPanel();
        lblPartsTitle = new javax.swing.JLabel();
        scrParts = new javax.swing.JScrollPane();
        tblParts = new javax.swing.JTable();
        pnlPartForm = new javax.swing.JPanel();
        pnlPartFields = new javax.swing.JPanel();
        lblPart = new javax.swing.JLabel();
        cmbPart = new javax.swing.JComboBox<>();
        lblQuantity = new javax.swing.JLabel();
        spnQuantity = new javax.swing.JSpinner();
        pnlPartButtons = new javax.swing.JPanel();
        btnAddPart = new javax.swing.JButton();
        btnRemovePart = new javax.swing.JButton();
        pnlCosts = new javax.swing.JPanel();
        lblCostTitle = new javax.swing.JLabel();
        lblCostService = new javax.swing.JLabel();
        lblCostServiceValue = new javax.swing.JLabel();
        lblCostServicePrice = new javax.swing.JLabel();
        lblCostServicePriceValue = new javax.swing.JLabel();
        lblLabor = new javax.swing.JLabel();
        txtLabor = new javax.swing.JTextField();
        lblCostParts = new javax.swing.JLabel();
        lblCostPartsValue = new javax.swing.JLabel();
        lblCostSubtotal = new javax.swing.JLabel();
        lblCostSubtotalValue = new javax.swing.JLabel();
        lblDiscount = new javax.swing.JLabel();
        txtDiscount = new javax.swing.JTextField();
        lblCostBase = new javax.swing.JLabel();
        lblCostBaseValue = new javax.swing.JLabel();
        lblTaxRate = new javax.swing.JLabel();
        txtTaxRate = new javax.swing.JTextField();
        lblCostTax = new javax.swing.JLabel();
        lblCostTaxValue = new javax.swing.JLabel();
        lblCostTotal = new javax.swing.JLabel();
        lblCostTotalValue = new javax.swing.JLabel();
        lblCostMessage = new javax.swing.JLabel();
        lblCostNote = new javax.swing.JLabel();
        pnlCostButtons = new javax.swing.JPanel();
        btnSaveCosts = new javax.swing.JButton();
        lblCostsFiller = new javax.swing.JLabel();
        pnlStateActions = new javax.swing.JPanel();
        btnStartOrder = new javax.swing.JButton();
        btnCompleteOrder = new javax.swing.JButton();
        btnCancelOrder = new javax.swing.JButton();

        setBackground(new java.awt.Color(243, 245, 248));
        setBorder(javax.swing.BorderFactory.createEmptyBorder(14, 18, 14, 18));
        setLayout(new java.awt.BorderLayout(0, 12));

        pnlHeader.setOpaque(false);
        pnlHeader.setLayout(new java.awt.BorderLayout());

        pnlTitles.setOpaque(false);
        pnlTitles.setLayout(new javax.swing.BoxLayout(pnlTitles, javax.swing.BoxLayout.Y_AXIS));

        lblTitle.setFont(new java.awt.Font("Segoe UI", 1, 20)); // NOI18N
        lblTitle.setForeground(new java.awt.Color(15, 31, 54));
        lblTitle.setText("Órdenes de trabajo");
        pnlTitles.add(lblTitle);

        lblDescription.setForeground(new java.awt.Color(91, 103, 120));
        lblDescription.setText("Gestión integral de la orden: tareas, repuestos, costos, estado y cierre.");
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

        splWorkOrders.setBorder(javax.swing.BorderFactory.createEmptyBorder(0, 0, 0, 0));
        splWorkOrders.setDividerSize(8);
        splWorkOrders.setOpaque(false);
        splWorkOrders.setResizeWeight(0.42);

        pnlOrdersCard.setBackground(new java.awt.Color(255, 255, 255));
        pnlOrdersCard.setBorder(javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(220, 226, 234)), javax.swing.BorderFactory.createEmptyBorder(12, 14, 12, 14)));
        pnlOrdersCard.setLayout(new java.awt.BorderLayout(0, 8));

        pnlOrdersToolbar.setOpaque(false);
        pnlOrdersToolbar.setLayout(new java.awt.GridLayout(2, 1, 0, 6));

        pnlOrdersFilter.setOpaque(false);
        pnlOrdersFilter.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 6, 0));

        lblStatusFilter.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblStatusFilter.setForeground(new java.awt.Color(91, 103, 120));
        lblStatusFilter.setText("Estado:");
        pnlOrdersFilter.add(lblStatusFilter);

        cmbStatusFilter.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Todas", "Pendiente", "En proceso", "Completada", "Cancelada" }));
        cmbStatusFilter.addActionListener(this::cmbStatusFilterActionPerformed);
        pnlOrdersFilter.add(cmbStatusFilter);

        lblSearch.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblSearch.setForeground(new java.awt.Color(91, 103, 120));
        lblSearch.setText(" Buscar:");
        pnlOrdersFilter.add(lblSearch);

        txtSearch.setColumns(12);
        txtSearch.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        txtSearch.setForeground(new java.awt.Color(31, 41, 55));
        txtSearch.setBorder(javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(220, 226, 234)), javax.swing.BorderFactory.createEmptyBorder(5, 8, 5, 8)));
        pnlOrdersFilter.add(txtSearch);

        pnlOrdersToolbar.add(pnlOrdersFilter);

        pnlOrdersButtons.setOpaque(false);
        pnlOrdersButtons.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 6, 0));

        btnNewOrder.setBackground(new java.awt.Color(31, 95, 174));
        btnNewOrder.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        btnNewOrder.setForeground(new java.awt.Color(255, 255, 255));
        btnNewOrder.setText("Nueva orden");
        btnNewOrder.setBorder(javax.swing.BorderFactory.createEmptyBorder(7, 14, 7, 14));
        btnNewOrder.setBorderPainted(false);
        btnNewOrder.setContentAreaFilled(false);
        btnNewOrder.setFocusPainted(false);
        btnNewOrder.setOpaque(true);
        btnNewOrder.addActionListener(this::btnNewOrderActionPerformed);
        pnlOrdersButtons.add(btnNewOrder);

        btnRefresh.setBackground(new java.awt.Color(27, 47, 77));
        btnRefresh.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        btnRefresh.setForeground(new java.awt.Color(255, 255, 255));
        btnRefresh.setText("Refrescar");
        btnRefresh.setBorder(javax.swing.BorderFactory.createEmptyBorder(7, 14, 7, 14));
        btnRefresh.setBorderPainted(false);
        btnRefresh.setContentAreaFilled(false);
        btnRefresh.setFocusPainted(false);
        btnRefresh.setOpaque(true);
        btnRefresh.addActionListener(this::btnRefreshActionPerformed);
        pnlOrdersButtons.add(btnRefresh);

        pnlOrdersToolbar.add(pnlOrdersButtons);

        pnlOrdersCard.add(pnlOrdersToolbar, java.awt.BorderLayout.PAGE_START);

        scrOrders.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(220, 226, 234)));

        tblOrders.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "N.º", "Cliente", "Servicio", "Prioridad", "Estado", "Total"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false, false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        scrOrders.setViewportView(tblOrders);

        pnlOrdersCard.add(scrOrders, java.awt.BorderLayout.CENTER);

        splWorkOrders.setLeftComponent(pnlOrdersCard);

        pnlDetailCard.setBackground(new java.awt.Color(255, 255, 255));
        pnlDetailCard.setBorder(javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(220, 226, 234)), javax.swing.BorderFactory.createEmptyBorder(12, 14, 12, 14)));
        pnlDetailCard.setLayout(new java.awt.BorderLayout(0, 8));

        pnlDetailHeader.setOpaque(false);
        pnlDetailHeader.setLayout(new java.awt.BorderLayout());

        lblOrderTitle.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        lblOrderTitle.setForeground(new java.awt.Color(15, 31, 54));
        lblOrderTitle.setText("Nueva orden de trabajo");
        pnlDetailHeader.add(lblOrderTitle, java.awt.BorderLayout.LINE_START);

        lblOrderStatus.setBackground(new java.awt.Color(232, 237, 244));
        lblOrderStatus.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        lblOrderStatus.setForeground(new java.awt.Color(15, 31, 54));
        lblOrderStatus.setText("Nueva");
        lblOrderStatus.setBorder(javax.swing.BorderFactory.createEmptyBorder(3, 10, 3, 10));
        lblOrderStatus.setOpaque(true);
        pnlDetailHeader.add(lblOrderStatus, java.awt.BorderLayout.LINE_END);

        pnlDetailCard.add(pnlDetailHeader, java.awt.BorderLayout.PAGE_START);

        tabOrder.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N

        scrGeneral.setBorder(javax.swing.BorderFactory.createEmptyBorder(0, 0, 0, 0));
        scrGeneral.setHorizontalScrollBarPolicy(javax.swing.ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scrGeneral.setOpaque(false);

        pnlGeneralHolder.setOpaque(false);
        pnlGeneralHolder.setLayout(new java.awt.BorderLayout());

        pnlGeneral.setBackground(new java.awt.Color(255, 255, 255));
        pnlGeneral.setBorder(javax.swing.BorderFactory.createEmptyBorder(10, 8, 8, 8));
        pnlGeneral.setLayout(new java.awt.GridBagLayout());

        lblClient.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblClient.setForeground(new java.awt.Color(91, 103, 120));
        lblClient.setText("1. Cliente:");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 4, 10);
        pnlGeneral.add(lblClient, gridBagConstraints);

        cmbClient.addActionListener(this::cmbClientActionPerformed);
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 4, 0);
        pnlGeneral.add(cmbClient, gridBagConstraints);

        lblEquipment.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblEquipment.setForeground(new java.awt.Color(91, 103, 120));
        lblEquipment.setText("2. Equipo del cliente:");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 4, 10);
        pnlGeneral.add(lblEquipment, gridBagConstraints);
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 4, 0);
        pnlGeneral.add(cmbEquipment, gridBagConstraints);

        lblService.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblService.setForeground(new java.awt.Color(91, 103, 120));
        lblService.setText("3. Servicio:");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 2;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 4, 10);
        pnlGeneral.add(lblService, gridBagConstraints);

        cmbService.addActionListener(this::cmbServiceActionPerformed);
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 2;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 4, 0);
        pnlGeneral.add(cmbService, gridBagConstraints);

        lblServicePrice.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblServicePrice.setForeground(new java.awt.Color(91, 103, 120));
        lblServicePrice.setText("4. Precio del servicio:");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 3;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 4, 10);
        pnlGeneral.add(lblServicePrice, gridBagConstraints);

        lblServicePriceValue.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblServicePriceValue.setForeground(new java.awt.Color(91, 103, 120));
        lblServicePriceValue.setText("-");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 3;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 4, 0);
        pnlGeneral.add(lblServicePriceValue, gridBagConstraints);

        lblTechnician.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblTechnician.setForeground(new java.awt.Color(91, 103, 120));
        lblTechnician.setText("5. Técnico:");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 4;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 4, 10);
        pnlGeneral.add(lblTechnician, gridBagConstraints);
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 4;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 4, 0);
        pnlGeneral.add(cmbTechnician, gridBagConstraints);

        lblPriority.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblPriority.setForeground(new java.awt.Color(91, 103, 120));
        lblPriority.setText("6. Prioridad:");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 5;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 4, 10);
        pnlGeneral.add(lblPriority, gridBagConstraints);
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 5;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 4, 0);
        pnlGeneral.add(cmbPriority, gridBagConstraints);

        lblOrderDescription.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblOrderDescription.setForeground(new java.awt.Color(91, 103, 120));
        lblOrderDescription.setText("Descripción:");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 6;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 4, 10);
        pnlGeneral.add(lblOrderDescription, gridBagConstraints);

        scrOrderDescription.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(220, 226, 234)));

        txaOrderDescription.setColumns(20);
        txaOrderDescription.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        txaOrderDescription.setLineWrap(true);
        txaOrderDescription.setRows(3);
        txaOrderDescription.setWrapStyleWord(true);
        scrOrderDescription.setViewportView(txaOrderDescription);

        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 6;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 4, 0);
        pnlGeneral.add(scrOrderDescription, gridBagConstraints);

        lblDates.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblDates.setForeground(new java.awt.Color(91, 103, 120));
        lblDates.setText("Fechas:");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 7;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 4, 10);
        pnlGeneral.add(lblDates, gridBagConstraints);

        lblDatesValue.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblDatesValue.setForeground(new java.awt.Color(91, 103, 120));
        lblDatesValue.setText("-");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 7;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 4, 0);
        pnlGeneral.add(lblDatesValue, gridBagConstraints);

        pnlGeneralButtons.setOpaque(false);
        pnlGeneralButtons.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 6, 0));

        btnCreateOrder.setBackground(new java.awt.Color(30, 122, 70));
        btnCreateOrder.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        btnCreateOrder.setForeground(new java.awt.Color(255, 255, 255));
        btnCreateOrder.setText("Crear orden");
        btnCreateOrder.setBorder(javax.swing.BorderFactory.createEmptyBorder(7, 14, 7, 14));
        btnCreateOrder.setBorderPainted(false);
        btnCreateOrder.setContentAreaFilled(false);
        btnCreateOrder.setFocusPainted(false);
        btnCreateOrder.setOpaque(true);
        btnCreateOrder.addActionListener(this::btnCreateOrderActionPerformed);
        pnlGeneralButtons.add(btnCreateOrder);

        btnSaveGeneral.setBackground(new java.awt.Color(199, 120, 10));
        btnSaveGeneral.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        btnSaveGeneral.setForeground(new java.awt.Color(255, 255, 255));
        btnSaveGeneral.setText("Guardar cambios");
        btnSaveGeneral.setBorder(javax.swing.BorderFactory.createEmptyBorder(7, 14, 7, 14));
        btnSaveGeneral.setBorderPainted(false);
        btnSaveGeneral.setContentAreaFilled(false);
        btnSaveGeneral.setFocusPainted(false);
        btnSaveGeneral.setOpaque(true);
        btnSaveGeneral.addActionListener(this::btnSaveGeneralActionPerformed);
        pnlGeneralButtons.add(btnSaveGeneral);

        btnClearGeneral.setBackground(new java.awt.Color(102, 112, 133));
        btnClearGeneral.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        btnClearGeneral.setForeground(new java.awt.Color(255, 255, 255));
        btnClearGeneral.setText("Limpiar");
        btnClearGeneral.setBorder(javax.swing.BorderFactory.createEmptyBorder(7, 14, 7, 14));
        btnClearGeneral.setBorderPainted(false);
        btnClearGeneral.setContentAreaFilled(false);
        btnClearGeneral.setFocusPainted(false);
        btnClearGeneral.setOpaque(true);
        btnClearGeneral.addActionListener(this::btnClearGeneralActionPerformed);
        pnlGeneralButtons.add(btnClearGeneral);

        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 8;
        gridBagConstraints.gridwidth = 2;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(6, 0, 4, 0);
        pnlGeneral.add(pnlGeneralButtons, gridBagConstraints);
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 9;
        gridBagConstraints.weighty = 1.0;
        pnlGeneral.add(lblGeneralFiller, gridBagConstraints);

        pnlGeneralHolder.add(pnlGeneral, java.awt.BorderLayout.CENTER);

        scrGeneral.setViewportView(pnlGeneralHolder);

        tabOrder.addTab("Datos generales", scrGeneral);

        pnlTasksTab.setBackground(new java.awt.Color(255, 255, 255));
        pnlTasksTab.setBorder(javax.swing.BorderFactory.createEmptyBorder(8, 8, 8, 8));
        pnlTasksTab.setLayout(new java.awt.BorderLayout(0, 8));

        scrTasks.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(220, 226, 234)));

        tblTasks.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "ID", "Descripción", "Tipo", "Horas", "Obligatoria", "Estado"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false, false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        scrTasks.setViewportView(tblTasks);

        pnlTasksTab.add(scrTasks, java.awt.BorderLayout.CENTER);

        pnlTaskForm.setOpaque(false);
        pnlTaskForm.setLayout(new java.awt.GridLayout(2, 1, 0, 6));

        pnlTaskFields.setOpaque(false);
        pnlTaskFields.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 6, 0));

        lblTask.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblTask.setForeground(new java.awt.Color(91, 103, 120));
        lblTask.setText("7. Tarea:");
        pnlTaskFields.add(lblTask);

        txtTask.setColumns(16);
        txtTask.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        txtTask.setForeground(new java.awt.Color(31, 41, 55));
        txtTask.setBorder(javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(220, 226, 234)), javax.swing.BorderFactory.createEmptyBorder(5, 8, 5, 8)));
        pnlTaskFields.add(txtTask);

        cmbTaskType.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Preventivo", "Correctivo", "Inspección", "Lubricación", "Limpieza", "Pruebas eléctricas", "General" }));
        pnlTaskFields.add(cmbTaskType);

        lblHours.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblHours.setForeground(new java.awt.Color(91, 103, 120));
        lblHours.setText("Horas:");
        pnlTaskFields.add(lblHours);

        spnHours.setModel(new javax.swing.SpinnerNumberModel(1.0d, 0.5d, 200.0d, 0.5d));
        pnlTaskFields.add(spnHours);

        chkMandatory.setText("Obligatoria");
        chkMandatory.setSelected(true);
        pnlTaskFields.add(chkMandatory);

        pnlTaskForm.add(pnlTaskFields);

        pnlTaskButtons.setOpaque(false);
        pnlTaskButtons.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 6, 0));

        btnAddTask.setBackground(new java.awt.Color(31, 95, 174));
        btnAddTask.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        btnAddTask.setForeground(new java.awt.Color(255, 255, 255));
        btnAddTask.setText("Agregar tarea");
        btnAddTask.setBorder(javax.swing.BorderFactory.createEmptyBorder(7, 14, 7, 14));
        btnAddTask.setBorderPainted(false);
        btnAddTask.setContentAreaFilled(false);
        btnAddTask.setFocusPainted(false);
        btnAddTask.setOpaque(true);
        btnAddTask.addActionListener(this::btnAddTaskActionPerformed);
        pnlTaskButtons.add(btnAddTask);

        btnCompleteTask.setBackground(new java.awt.Color(30, 122, 70));
        btnCompleteTask.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        btnCompleteTask.setForeground(new java.awt.Color(255, 255, 255));
        btnCompleteTask.setText("Marcar completada");
        btnCompleteTask.setBorder(javax.swing.BorderFactory.createEmptyBorder(7, 14, 7, 14));
        btnCompleteTask.setBorderPainted(false);
        btnCompleteTask.setContentAreaFilled(false);
        btnCompleteTask.setFocusPainted(false);
        btnCompleteTask.setOpaque(true);
        btnCompleteTask.addActionListener(this::btnCompleteTaskActionPerformed);
        pnlTaskButtons.add(btnCompleteTask);

        btnPendingTask.setBackground(new java.awt.Color(199, 120, 10));
        btnPendingTask.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        btnPendingTask.setForeground(new java.awt.Color(255, 255, 255));
        btnPendingTask.setText("Marcar pendiente");
        btnPendingTask.setBorder(javax.swing.BorderFactory.createEmptyBorder(7, 14, 7, 14));
        btnPendingTask.setBorderPainted(false);
        btnPendingTask.setContentAreaFilled(false);
        btnPendingTask.setFocusPainted(false);
        btnPendingTask.setOpaque(true);
        btnPendingTask.addActionListener(this::btnPendingTaskActionPerformed);
        pnlTaskButtons.add(btnPendingTask);

        btnRemoveTask.setBackground(new java.awt.Color(180, 35, 24));
        btnRemoveTask.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        btnRemoveTask.setForeground(new java.awt.Color(255, 255, 255));
        btnRemoveTask.setText("Quitar tarea");
        btnRemoveTask.setBorder(javax.swing.BorderFactory.createEmptyBorder(7, 14, 7, 14));
        btnRemoveTask.setBorderPainted(false);
        btnRemoveTask.setContentAreaFilled(false);
        btnRemoveTask.setFocusPainted(false);
        btnRemoveTask.setOpaque(true);
        btnRemoveTask.addActionListener(this::btnRemoveTaskActionPerformed);
        pnlTaskButtons.add(btnRemoveTask);

        pnlTaskForm.add(pnlTaskButtons);

        pnlTasksTab.add(pnlTaskForm, java.awt.BorderLayout.PAGE_END);

        tabOrder.addTab("Tareas", pnlTasksTab);

        scrCosts.setBorder(javax.swing.BorderFactory.createEmptyBorder(0, 0, 0, 0));
        scrCosts.setHorizontalScrollBarPolicy(javax.swing.ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scrCosts.setOpaque(false);

        pnlCostsHolder.setOpaque(false);
        pnlCostsHolder.setLayout(new java.awt.BorderLayout());

        pnlCostsTab.setBackground(new java.awt.Color(255, 255, 255));
        pnlCostsTab.setBorder(javax.swing.BorderFactory.createEmptyBorder(8, 8, 8, 8));
        pnlCostsTab.setLayout(new java.awt.BorderLayout(0, 12));

        pnlPartsSection.setOpaque(false);
        pnlPartsSection.setLayout(new java.awt.BorderLayout(0, 6));

        lblPartsTitle.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        lblPartsTitle.setForeground(new java.awt.Color(15, 31, 54));
        lblPartsTitle.setText("8-9. Repuestos necesarios");
        lblPartsTitle.setBorder(javax.swing.BorderFactory.createEmptyBorder(0, 0, 6, 0));
        pnlPartsSection.add(lblPartsTitle, java.awt.BorderLayout.PAGE_START);

        scrParts.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(220, 226, 234)));
        scrParts.setPreferredSize(new java.awt.Dimension(300, 130));

        tblParts.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "ID", "Repuesto", "Cantidad", "Precio unitario", "Subtotal"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        scrParts.setViewportView(tblParts);

        pnlPartsSection.add(scrParts, java.awt.BorderLayout.CENTER);

        pnlPartForm.setOpaque(false);
        pnlPartForm.setLayout(new java.awt.GridLayout(2, 1, 0, 6));

        pnlPartFields.setOpaque(false);
        pnlPartFields.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 6, 0));

        lblPart.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblPart.setForeground(new java.awt.Color(91, 103, 120));
        lblPart.setText("Repuesto:");
        pnlPartFields.add(lblPart);
        pnlPartFields.add(cmbPart);

        lblQuantity.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblQuantity.setForeground(new java.awt.Color(91, 103, 120));
        lblQuantity.setText("Cantidad:");
        pnlPartFields.add(lblQuantity);

        spnQuantity.setModel(new javax.swing.SpinnerNumberModel(1, 1, 10000, 1));
        pnlPartFields.add(spnQuantity);

        pnlPartForm.add(pnlPartFields);

        pnlPartButtons.setOpaque(false);
        pnlPartButtons.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 6, 0));

        btnAddPart.setBackground(new java.awt.Color(31, 95, 174));
        btnAddPart.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        btnAddPart.setForeground(new java.awt.Color(255, 255, 255));
        btnAddPart.setText("Agregar repuesto");
        btnAddPart.setBorder(javax.swing.BorderFactory.createEmptyBorder(7, 14, 7, 14));
        btnAddPart.setBorderPainted(false);
        btnAddPart.setContentAreaFilled(false);
        btnAddPart.setFocusPainted(false);
        btnAddPart.setOpaque(true);
        btnAddPart.addActionListener(this::btnAddPartActionPerformed);
        pnlPartButtons.add(btnAddPart);

        btnRemovePart.setBackground(new java.awt.Color(180, 35, 24));
        btnRemovePart.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        btnRemovePart.setForeground(new java.awt.Color(255, 255, 255));
        btnRemovePart.setText("Quitar repuesto");
        btnRemovePart.setBorder(javax.swing.BorderFactory.createEmptyBorder(7, 14, 7, 14));
        btnRemovePart.setBorderPainted(false);
        btnRemovePart.setContentAreaFilled(false);
        btnRemovePart.setFocusPainted(false);
        btnRemovePart.setOpaque(true);
        btnRemovePart.addActionListener(this::btnRemovePartActionPerformed);
        pnlPartButtons.add(btnRemovePart);

        pnlPartForm.add(pnlPartButtons);

        pnlPartsSection.add(pnlPartForm, java.awt.BorderLayout.PAGE_END);

        pnlCostsTab.add(pnlPartsSection, java.awt.BorderLayout.PAGE_START);

        pnlCosts.setOpaque(false);
        pnlCosts.setLayout(new java.awt.GridBagLayout());

        lblCostTitle.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        lblCostTitle.setForeground(new java.awt.Color(15, 31, 54));
        lblCostTitle.setText("10. Cálculo del costo");
        lblCostTitle.setBorder(javax.swing.BorderFactory.createEmptyBorder(0, 0, 6, 0));
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.gridwidth = 2;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(6, 0, 4, 0);
        pnlCosts.add(lblCostTitle, gridBagConstraints);

        lblCostService.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblCostService.setForeground(new java.awt.Color(91, 103, 120));
        lblCostService.setText("Servicio seleccionado:");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 4, 10);
        pnlCosts.add(lblCostService, gridBagConstraints);

        lblCostServiceValue.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblCostServiceValue.setForeground(new java.awt.Color(91, 103, 120));
        lblCostServiceValue.setText("-");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 4, 0);
        pnlCosts.add(lblCostServiceValue, gridBagConstraints);

        lblCostServicePrice.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblCostServicePrice.setForeground(new java.awt.Color(91, 103, 120));
        lblCostServicePrice.setText("Precio del servicio:");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 2;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 4, 10);
        pnlCosts.add(lblCostServicePrice, gridBagConstraints);

        lblCostServicePriceValue.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        lblCostServicePriceValue.setForeground(new java.awt.Color(31, 41, 55));
        lblCostServicePriceValue.setHorizontalAlignment(javax.swing.SwingConstants.RIGHT);
        lblCostServicePriceValue.setText("$0.00");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 2;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 4, 0);
        pnlCosts.add(lblCostServicePriceValue, gridBagConstraints);

        lblLabor.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblLabor.setForeground(new java.awt.Color(91, 103, 120));
        lblLabor.setText("Mano de obra adicional ($):");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 3;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 4, 10);
        pnlCosts.add(lblLabor, gridBagConstraints);

        txtLabor.setColumns(8);
        txtLabor.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        txtLabor.setForeground(new java.awt.Color(31, 41, 55));
        txtLabor.setBorder(javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(220, 226, 234)), javax.swing.BorderFactory.createEmptyBorder(5, 8, 5, 8)));
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 3;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 4, 0);
        pnlCosts.add(txtLabor, gridBagConstraints);

        lblCostParts.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblCostParts.setForeground(new java.awt.Color(91, 103, 120));
        lblCostParts.setText("Costo de repuestos:");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 4;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 4, 10);
        pnlCosts.add(lblCostParts, gridBagConstraints);

        lblCostPartsValue.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        lblCostPartsValue.setForeground(new java.awt.Color(31, 41, 55));
        lblCostPartsValue.setHorizontalAlignment(javax.swing.SwingConstants.RIGHT);
        lblCostPartsValue.setText("$0.00");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 4;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 4, 0);
        pnlCosts.add(lblCostPartsValue, gridBagConstraints);

        lblCostSubtotal.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblCostSubtotal.setForeground(new java.awt.Color(91, 103, 120));
        lblCostSubtotal.setText("Subtotal:");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 5;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 4, 10);
        pnlCosts.add(lblCostSubtotal, gridBagConstraints);

        lblCostSubtotalValue.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        lblCostSubtotalValue.setForeground(new java.awt.Color(31, 41, 55));
        lblCostSubtotalValue.setHorizontalAlignment(javax.swing.SwingConstants.RIGHT);
        lblCostSubtotalValue.setText("$0.00");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 5;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 4, 0);
        pnlCosts.add(lblCostSubtotalValue, gridBagConstraints);

        lblDiscount.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblDiscount.setForeground(new java.awt.Color(91, 103, 120));
        lblDiscount.setText("Descuento autorizado ($):");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 6;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 4, 10);
        pnlCosts.add(lblDiscount, gridBagConstraints);

        txtDiscount.setColumns(8);
        txtDiscount.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        txtDiscount.setForeground(new java.awt.Color(31, 41, 55));
        txtDiscount.setBorder(javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(220, 226, 234)), javax.swing.BorderFactory.createEmptyBorder(5, 8, 5, 8)));
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 6;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 4, 0);
        pnlCosts.add(txtDiscount, gridBagConstraints);

        lblCostBase.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblCostBase.setForeground(new java.awt.Color(91, 103, 120));
        lblCostBase.setText("Base imponible:");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 7;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 4, 10);
        pnlCosts.add(lblCostBase, gridBagConstraints);

        lblCostBaseValue.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        lblCostBaseValue.setForeground(new java.awt.Color(31, 41, 55));
        lblCostBaseValue.setHorizontalAlignment(javax.swing.SwingConstants.RIGHT);
        lblCostBaseValue.setText("$0.00");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 7;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 4, 0);
        pnlCosts.add(lblCostBaseValue, gridBagConstraints);

        lblTaxRate.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblTaxRate.setForeground(new java.awt.Color(91, 103, 120));
        lblTaxRate.setText("Tasa de impuesto (%):");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 8;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 4, 10);
        pnlCosts.add(lblTaxRate, gridBagConstraints);

        txtTaxRate.setColumns(8);
        txtTaxRate.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        txtTaxRate.setForeground(new java.awt.Color(31, 41, 55));
        txtTaxRate.setBorder(javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(220, 226, 234)), javax.swing.BorderFactory.createEmptyBorder(5, 8, 5, 8)));
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 8;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 4, 0);
        pnlCosts.add(txtTaxRate, gridBagConstraints);

        lblCostTax.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblCostTax.setForeground(new java.awt.Color(91, 103, 120));
        lblCostTax.setText("Impuesto:");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 9;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 4, 10);
        pnlCosts.add(lblCostTax, gridBagConstraints);

        lblCostTaxValue.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        lblCostTaxValue.setForeground(new java.awt.Color(31, 41, 55));
        lblCostTaxValue.setHorizontalAlignment(javax.swing.SwingConstants.RIGHT);
        lblCostTaxValue.setText("$0.00");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 9;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 4, 0);
        pnlCosts.add(lblCostTaxValue, gridBagConstraints);

        lblCostTotal.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblCostTotal.setForeground(new java.awt.Color(91, 103, 120));
        lblCostTotal.setText("TOTAL:");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 10;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 4, 10);
        pnlCosts.add(lblCostTotal, gridBagConstraints);

        lblCostTotalValue.setFont(new java.awt.Font("Segoe UI", 1, 20)); // NOI18N
        lblCostTotalValue.setForeground(new java.awt.Color(15, 31, 54));
        lblCostTotalValue.setHorizontalAlignment(javax.swing.SwingConstants.RIGHT);
        lblCostTotalValue.setText("$0.00");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 10;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 4, 0);
        pnlCosts.add(lblCostTotalValue, gridBagConstraints);

        lblCostMessage.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblCostMessage.setForeground(new java.awt.Color(180, 35, 24));
        lblCostMessage.setText(" ");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 11;
        gridBagConstraints.gridwidth = 2;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(6, 0, 4, 0);
        pnlCosts.add(lblCostMessage, gridBagConstraints);

        lblCostNote.setForeground(new java.awt.Color(91, 103, 120));
        lblCostNote.setText("<html>El precio del servicio ya incluye la mano de obra estándar; registre solo trabajo adicional. La tasa de impuesto es configurable con fines académicos.</html>");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 12;
        gridBagConstraints.gridwidth = 2;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(6, 0, 4, 0);
        pnlCosts.add(lblCostNote, gridBagConstraints);

        pnlCostButtons.setOpaque(false);
        pnlCostButtons.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 6, 0));

        btnSaveCosts.setBackground(new java.awt.Color(30, 122, 70));
        btnSaveCosts.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        btnSaveCosts.setForeground(new java.awt.Color(255, 255, 255));
        btnSaveCosts.setText("Guardar costos");
        btnSaveCosts.setBorder(javax.swing.BorderFactory.createEmptyBorder(7, 14, 7, 14));
        btnSaveCosts.setBorderPainted(false);
        btnSaveCosts.setContentAreaFilled(false);
        btnSaveCosts.setFocusPainted(false);
        btnSaveCosts.setOpaque(true);
        btnSaveCosts.addActionListener(this::btnSaveCostsActionPerformed);
        pnlCostButtons.add(btnSaveCosts);

        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 13;
        gridBagConstraints.gridwidth = 2;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(6, 0, 4, 0);
        pnlCosts.add(pnlCostButtons, gridBagConstraints);
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 14;
        gridBagConstraints.weighty = 1.0;
        pnlCosts.add(lblCostsFiller, gridBagConstraints);

        pnlCostsTab.add(pnlCosts, java.awt.BorderLayout.CENTER);

        pnlCostsHolder.add(pnlCostsTab, java.awt.BorderLayout.CENTER);

        scrCosts.setViewportView(pnlCostsHolder);

        tabOrder.addTab("Repuestos y costos", scrCosts);

        pnlDetailCard.add(tabOrder, java.awt.BorderLayout.CENTER);

        pnlStateActions.setOpaque(false);
        pnlStateActions.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 6, 0));

        btnStartOrder.setBackground(new java.awt.Color(31, 95, 174));
        btnStartOrder.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        btnStartOrder.setForeground(new java.awt.Color(255, 255, 255));
        btnStartOrder.setText("Iniciar orden");
        btnStartOrder.setBorder(javax.swing.BorderFactory.createEmptyBorder(7, 14, 7, 14));
        btnStartOrder.setBorderPainted(false);
        btnStartOrder.setContentAreaFilled(false);
        btnStartOrder.setFocusPainted(false);
        btnStartOrder.setOpaque(true);
        btnStartOrder.addActionListener(this::btnStartOrderActionPerformed);
        pnlStateActions.add(btnStartOrder);

        btnCompleteOrder.setBackground(new java.awt.Color(30, 122, 70));
        btnCompleteOrder.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        btnCompleteOrder.setForeground(new java.awt.Color(255, 255, 255));
        btnCompleteOrder.setText("Finalizar orden");
        btnCompleteOrder.setBorder(javax.swing.BorderFactory.createEmptyBorder(7, 14, 7, 14));
        btnCompleteOrder.setBorderPainted(false);
        btnCompleteOrder.setContentAreaFilled(false);
        btnCompleteOrder.setFocusPainted(false);
        btnCompleteOrder.setOpaque(true);
        btnCompleteOrder.addActionListener(this::btnCompleteOrderActionPerformed);
        pnlStateActions.add(btnCompleteOrder);

        btnCancelOrder.setBackground(new java.awt.Color(180, 35, 24));
        btnCancelOrder.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        btnCancelOrder.setForeground(new java.awt.Color(255, 255, 255));
        btnCancelOrder.setText("Cancelar orden");
        btnCancelOrder.setBorder(javax.swing.BorderFactory.createEmptyBorder(7, 14, 7, 14));
        btnCancelOrder.setBorderPainted(false);
        btnCancelOrder.setContentAreaFilled(false);
        btnCancelOrder.setFocusPainted(false);
        btnCancelOrder.setOpaque(true);
        btnCancelOrder.addActionListener(this::btnCancelOrderActionPerformed);
        pnlStateActions.add(btnCancelOrder);

        pnlDetailCard.add(pnlStateActions, java.awt.BorderLayout.PAGE_END);

        splWorkOrders.setRightComponent(pnlDetailCard);

        add(splWorkOrders, java.awt.BorderLayout.CENTER);
    }// </editor-fold>//GEN-END:initComponents

    private void cmbStatusFilterActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_cmbStatusFilterActionPerformed
        fillOrdersTable();
    }//GEN-LAST:event_cmbStatusFilterActionPerformed

    private void btnNewOrderActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnNewOrderActionPerformed
        showNewOrderForm();
    }//GEN-LAST:event_btnNewOrderActionPerformed

    private void btnRefreshActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnRefreshActionPerformed
        reloadFromDatabase();
    }//GEN-LAST:event_btnRefreshActionPerformed

    private void cmbClientActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_cmbClientActionPerformed
        clientChanged();
    }//GEN-LAST:event_cmbClientActionPerformed

    private void cmbServiceActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_cmbServiceActionPerformed
        if (!loading) {
            serviceChanged();
        }
    }//GEN-LAST:event_cmbServiceActionPerformed

    private void btnCreateOrderActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnCreateOrderActionPerformed
        createOrder();
    }//GEN-LAST:event_btnCreateOrderActionPerformed

    private void btnSaveGeneralActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnSaveGeneralActionPerformed
        saveGeneralChanges();
    }//GEN-LAST:event_btnSaveGeneralActionPerformed

    private void btnClearGeneralActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnClearGeneralActionPerformed
        showNewOrderForm();
    }//GEN-LAST:event_btnClearGeneralActionPerformed

    private void btnAddTaskActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnAddTaskActionPerformed
        addTask();
    }//GEN-LAST:event_btnAddTaskActionPerformed

    private void btnCompleteTaskActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnCompleteTaskActionPerformed
        markTask(true);
    }//GEN-LAST:event_btnCompleteTaskActionPerformed

    private void btnPendingTaskActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnPendingTaskActionPerformed
        markTask(false);
    }//GEN-LAST:event_btnPendingTaskActionPerformed

    private void btnRemoveTaskActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnRemoveTaskActionPerformed
        removeTask();
    }//GEN-LAST:event_btnRemoveTaskActionPerformed

    private void btnAddPartActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnAddPartActionPerformed
        addPart();
    }//GEN-LAST:event_btnAddPartActionPerformed

    private void btnRemovePartActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnRemovePartActionPerformed
        removePart();
    }//GEN-LAST:event_btnRemovePartActionPerformed

    private void btnSaveCostsActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnSaveCostsActionPerformed
        saveCosts();
    }//GEN-LAST:event_btnSaveCostsActionPerformed

    private void btnStartOrderActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnStartOrderActionPerformed
        changeState("start");
    }//GEN-LAST:event_btnStartOrderActionPerformed

    private void btnCompleteOrderActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnCompleteOrderActionPerformed
        changeState("complete");
    }//GEN-LAST:event_btnCompleteOrderActionPerformed

    private void btnCancelOrderActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnCancelOrderActionPerformed
        changeState("cancel");
    }//GEN-LAST:event_btnCancelOrderActionPerformed

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnAddPart;
    private javax.swing.JButton btnAddTask;
    private javax.swing.JButton btnCancelOrder;
    private javax.swing.JButton btnClearGeneral;
    private javax.swing.JButton btnCompleteOrder;
    private javax.swing.JButton btnCompleteTask;
    private javax.swing.JButton btnCreateOrder;
    private javax.swing.JButton btnNewOrder;
    private javax.swing.JButton btnPendingTask;
    private javax.swing.JButton btnRefresh;
    private javax.swing.JButton btnRemovePart;
    private javax.swing.JButton btnRemoveTask;
    private javax.swing.JButton btnSaveCosts;
    private javax.swing.JButton btnSaveGeneral;
    private javax.swing.JButton btnStartOrder;
    private javax.swing.JCheckBox chkMandatory;
    private javax.swing.JComboBox<ComboItem> cmbClient;
    private javax.swing.JComboBox<ComboItem> cmbEquipment;
    private javax.swing.JComboBox<ComboItem> cmbPart;
    private javax.swing.JComboBox<ComboItem> cmbPriority;
    private javax.swing.JComboBox<ComboItem> cmbService;
    private javax.swing.JComboBox<String> cmbStatusFilter;
    private javax.swing.JComboBox<String> cmbTaskType;
    private javax.swing.JComboBox<ComboItem> cmbTechnician;
    private javax.swing.JLabel lblClient;
    private javax.swing.JLabel lblCostBase;
    private javax.swing.JLabel lblCostBaseValue;
    private javax.swing.JLabel lblCostMessage;
    private javax.swing.JLabel lblCostNote;
    private javax.swing.JLabel lblCostParts;
    private javax.swing.JLabel lblCostPartsValue;
    private javax.swing.JLabel lblCostService;
    private javax.swing.JLabel lblCostServicePrice;
    private javax.swing.JLabel lblCostServicePriceValue;
    private javax.swing.JLabel lblCostServiceValue;
    private javax.swing.JLabel lblCostSubtotal;
    private javax.swing.JLabel lblCostSubtotalValue;
    private javax.swing.JLabel lblCostTax;
    private javax.swing.JLabel lblCostTaxValue;
    private javax.swing.JLabel lblCostTitle;
    private javax.swing.JLabel lblCostTotal;
    private javax.swing.JLabel lblCostTotalValue;
    private javax.swing.JLabel lblCostsFiller;
    private javax.swing.JLabel lblDates;
    private javax.swing.JLabel lblDatesValue;
    private javax.swing.JLabel lblDescription;
    private javax.swing.JLabel lblDiscount;
    private javax.swing.JLabel lblEquipment;
    private javax.swing.JLabel lblGeneralFiller;
    private javax.swing.JLabel lblHours;
    private javax.swing.JLabel lblLabor;
    private javax.swing.JLabel lblOrderDescription;
    private javax.swing.JLabel lblOrderStatus;
    private javax.swing.JLabel lblOrderTitle;
    private javax.swing.JLabel lblPart;
    private javax.swing.JLabel lblPartsTitle;
    private javax.swing.JLabel lblPriority;
    private javax.swing.JLabel lblQuantity;
    private javax.swing.JLabel lblRecordCount;
    private javax.swing.JLabel lblSearch;
    private javax.swing.JLabel lblService;
    private javax.swing.JLabel lblServicePrice;
    private javax.swing.JLabel lblServicePriceValue;
    private javax.swing.JLabel lblStatusFilter;
    private javax.swing.JLabel lblTask;
    private javax.swing.JLabel lblTaxRate;
    private javax.swing.JLabel lblTechnician;
    private javax.swing.JLabel lblTitle;
    private javax.swing.JPanel pnlCostButtons;
    private javax.swing.JPanel pnlCosts;
    private javax.swing.JPanel pnlCostsHolder;
    private javax.swing.JPanel pnlCostsTab;
    private javax.swing.JPanel pnlDetailCard;
    private javax.swing.JPanel pnlDetailHeader;
    private javax.swing.JPanel pnlGeneral;
    private javax.swing.JPanel pnlGeneralButtons;
    private javax.swing.JPanel pnlGeneralHolder;
    private javax.swing.JPanel pnlHeader;
    private javax.swing.JPanel pnlOrdersButtons;
    private javax.swing.JPanel pnlOrdersCard;
    private javax.swing.JPanel pnlOrdersFilter;
    private javax.swing.JPanel pnlOrdersToolbar;
    private javax.swing.JPanel pnlPartButtons;
    private javax.swing.JPanel pnlPartFields;
    private javax.swing.JPanel pnlPartForm;
    private javax.swing.JPanel pnlPartsSection;
    private javax.swing.JPanel pnlRecordCountHolder;
    private javax.swing.JPanel pnlStateActions;
    private javax.swing.JPanel pnlTaskButtons;
    private javax.swing.JPanel pnlTaskFields;
    private javax.swing.JPanel pnlTaskForm;
    private javax.swing.JPanel pnlTasksTab;
    private javax.swing.JPanel pnlTitles;
    private javax.swing.JScrollPane scrCosts;
    private javax.swing.JScrollPane scrGeneral;
    private javax.swing.JScrollPane scrOrderDescription;
    private javax.swing.JScrollPane scrOrders;
    private javax.swing.JScrollPane scrParts;
    private javax.swing.JScrollPane scrTasks;
    private javax.swing.JSplitPane splWorkOrders;
    private javax.swing.JSpinner spnHours;
    private javax.swing.JSpinner spnQuantity;
    private javax.swing.JTabbedPane tabOrder;
    private javax.swing.JTable tblOrders;
    private javax.swing.JTable tblParts;
    private javax.swing.JTable tblTasks;
    private javax.swing.JTextArea txaOrderDescription;
    private javax.swing.JTextField txtDiscount;
    private javax.swing.JTextField txtLabor;
    private javax.swing.JTextField txtSearch;
    private javax.swing.JTextField txtTask;
    private javax.swing.JTextField txtTaxRate;
    // End of variables declaration//GEN-END:variables
}
