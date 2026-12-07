package ec.edu.espe.electromechanicalmaintenancemanagementsystem.view;

import ec.edu.espe.electromechanicalmaintenancemanagementsystem.controller.*;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.*;
import java.awt.BorderLayout;
import java.util.List;
import java.util.concurrent.Callable;
import javax.swing.*;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Date;

/** Maintenance planning per equipment and generation of work orders from a schedule. */
public class PnlMaintenanceSchedules extends AbstractCrudPanel<MaintenanceSchedule> {
    private final ScheduleController controller;
    private final JLabel lblId = UiKit.label("(automático)");
    private final JComboBox<ComboItem> cmbEquipment = new JComboBox<>();
    private final JComboBox<ComboItem> cmbFrequency = new JComboBox<>();
    private final JSpinner spnDate = new JSpinner(new SpinnerDateModel());
    private final JCheckBox chkPreventive = new JCheckBox("Mantenimiento preventivo", true);
    private final JComboBox<ComboItem> cmbService = new JComboBox<>();
    private final JComboBox<ComboItem> cmbTechnician = new JComboBox<>();
    private final JButton btnGenerate = UiKit.button("Generar orden de trabajo", UiKit.Kind.NEW);

    public PnlMaintenanceSchedules(AppContext context) {
        super(context, "Programación de mantenimiento", "Planificación periódica por equipo. Próximos 30 días se muestran en el panel principal.");
        this.controller = new ScheduleController(context);
        for (String frequency : ScheduleController.FREQUENCIES) {
            cmbFrequency.addItem(new ComboItem(0, frequency, ScheduleController.describeFrequency(frequency)));
        }
        spnDate.setEditor(new JSpinner.DateEditor(spnDate, "yyyy-MM-dd"));
        chkPreventive.setOpaque(false);
        btnGenerate.addActionListener(event -> generateOrder());
        buildLayout();
    }

    @Override
    protected String[] columns() {
        return new String[]{"ID", "Equipo", "Frecuencia", "Fecha programada", "Tipo", "Situación", "Órdenes generadas"};
    }

    @Override
    protected Object[] toRow(MaintenanceSchedule schedule) {
        Equipment equipment = controller.findEquipmentOf(schedule);
        return new Object[]{schedule.getScheduleId(), equipment == null ? "-" : equipment.getName(),
            ScheduleController.describeFrequency(schedule.getFrequency()), schedule.getScheduleDate(),
            schedule.getIsPreventive() ? "Preventivo" : "Correctivo", situation(schedule), schedule.countWorkOrders()};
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

    @Override
    protected void configureTable(JTable table) {
        UiKit.setWidths(table, 45, 180, 100, 120, 100, 100, 120);
    }

    @Override
    protected String[] filterOptions() {
        return new String[]{"Todas", "Próximo", "Vencido", "Programado"};
    }

    @Override
    protected int filterColumn() {
        return 5;
    }

    @Override
    protected Object keyOf(MaintenanceSchedule schedule) {
        return schedule.getScheduleId();
    }

    @Override
    protected MaintenanceSchedule findByKey(Object key) {
        return context.getState().findSchedule((Integer) key);
    }

    @Override
    protected List<MaintenanceSchedule> loadAll() {
        return controller.getAll();
    }

    @Override
    protected List<MaintenanceSchedule> search(String term) {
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

    @Override
    public void refreshData() {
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
        super.refreshData();
    }

    @Override
    protected String formTitle() {
        return "Datos de la programación";
    }

    @Override
    protected JPanel buildForm() {
        return new UiKit.FormBuilder()
                .add("ID:", lblId)
                .add("Equipo:", cmbEquipment)
                .add("Frecuencia:", cmbFrequency)
                .add("Fecha programada:", spnDate)
                .add("Tipo:", chkPreventive)
                .build();
    }

    @Override
    protected JPanel extraPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setOpaque(false);
        panel.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, Theme.BORDER));
        panel.add(new UiKit.FormBuilder()
                .addFull(UiKit.sectionTitle("Generar orden desde la programación"))
                .add("Servicio:", cmbService)
                .add("Técnico:", cmbTechnician)
                .addFull(btnGenerate)
                .build(), BorderLayout.CENTER);
        return panel;
    }

    @Override
    protected void fillForm(MaintenanceSchedule schedule) {
        lblId.setText(String.valueOf(schedule.getScheduleId()));
        Equipment equipment = controller.findEquipmentOf(schedule);
        if (equipment != null) {
            ComboItem.select(cmbEquipment, equipment.getEquipmentId());
        }
        cmbEquipment.setEnabled(false);
        ComboItem.selectCode(cmbFrequency, schedule.getFrequency());
        try {
            spnDate.setValue(Date.from(LocalDate.parse(schedule.getScheduleDate()).atStartOfDay(ZoneId.systemDefault()).toInstant()));
        } catch (RuntimeException invalidDate) {
            spnDate.setValue(new Date());
        }
        chkPreventive.setSelected(schedule.getIsPreventive());
    }

    @Override
    protected void clearFields() {
        lblId.setText("(automático)");
        cmbEquipment.setEnabled(true);
        cmbFrequency.setSelectedIndex(1);
        spnDate.setValue(new Date());
        chkPreventive.setSelected(true);
    }

    private String selectedDate() {
        return ((Date) spnDate.getValue()).toInstant().atZone(ZoneId.systemDefault()).toLocalDate().toString();
    }

    @Override
    protected void updateButtons() {
        super.updateButtons();
        btnGenerate.setEnabled(getSelectedKey() != null && context.can(Permission.CREATE_ORDERS));
    }

    @Override
    protected Callable<MaintenanceSchedule> createAction() {
        int equipment = ComboItem.selectedId(cmbEquipment);
        String frequency = ComboItem.selectedCode(cmbFrequency);
        String date = selectedDate();
        boolean preventive = chkPreventive.isSelected();
        return () -> controller.create(equipment, frequency, date, preventive);
    }

    @Override
    protected Callable<MaintenanceSchedule> updateAction(Object key) {
        String frequency = ComboItem.selectedCode(cmbFrequency);
        String date = selectedDate();
        boolean preventive = chkPreventive.isSelected();
        return () -> controller.update((Integer) key, frequency, date, preventive);
    }

    @Override
    protected Callable<Void> deleteAction(Object key) {
        return () -> {
            controller.delete((Integer) key);
            return null;
        };
    }

    private void generateOrder() {
        Object key = getSelectedKey();
        if (key == null) {
            warn("Seleccione una programación.");
            return;
        }
        int service = ComboItem.selectedId(cmbService);
        int technician = ComboItem.selectedId(cmbTechnician);
        runTask("Generando orden de trabajo...", () -> controller.generateOrder((Integer) key, service, technician), order -> {
            context.fireDataChanged();
            refreshData();
            info("Se creó la orden #" + order.getWorkOrderId() + ". La siguiente fecha de la programación se actualizó.");
        });
    }

    @Override
    protected String describe(MaintenanceSchedule schedule) {
        return "programación #" + schedule.getScheduleId() + " (" + schedule.getScheduleDate() + ")";
    }

    @Override
    protected boolean canCreate() {
        return context.can(Permission.MANAGE_SCHEDULES);
    }

    @Override
    protected boolean canUpdate() {
        return context.can(Permission.MANAGE_SCHEDULES);
    }

    @Override
    protected boolean canDelete() {
        return context.can(Permission.DELETE_RECORDS);
    }
}
