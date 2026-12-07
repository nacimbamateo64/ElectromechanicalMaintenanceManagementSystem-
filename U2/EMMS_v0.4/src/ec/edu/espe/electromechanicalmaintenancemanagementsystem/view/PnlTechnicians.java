package ec.edu.espe.electromechanicalmaintenancemanagementsystem.view;

import ec.edu.espe.electromechanicalmaintenancemanagementsystem.controller.*;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.*;
import java.util.List;
import java.util.concurrent.Callable;
import javax.swing.*;

/** Technicians module: availability is updated automatically by the work orders. */
public class PnlTechnicians extends AbstractCrudPanel<Technician> {
    private final TechnicianController controller;
    private final JLabel lblId = UiKit.label("(automático)");
    private final JTextField txtName = UiKit.textField(20);
    private final JTextField txtExpertise = UiKit.textField(20);
    private final JCheckBox chkAvailable = new JCheckBox("Disponible para nuevas órdenes", true);

    public PnlTechnicians(AppContext context) {
        super(context, "Técnicos", "Personal técnico, especialidad y disponibilidad para asignar órdenes.");
        this.controller = new TechnicianController(context);
        chkAvailable.setOpaque(false);
        chkAvailable.setFont(Theme.FONT_UI);
        buildLayout();
    }

    @Override
    protected String[] columns() {
        return new String[]{"ID", "Nombre", "Especialidad", "Estado", "Órdenes abiertas", "Historial"};
    }

    @Override
    protected Object[] toRow(Technician technician) {
        return new Object[]{technician.getTechnicianId(), technician.getName(), technician.getExpertise(),
            technician.isAvailable() ? "Disponible" : "Ocupado", controller.countOpenOrders(technician.getTechnicianId()),
            technician.countReviewedHistories()};
    }

    @Override
    protected void configureTable(JTable table) {
        UiKit.setWidths(table, 50, 200, 180, 110, 110, 80);
        UiKit.statusColumn(table, 3);
    }

    @Override
    protected String[] filterOptions() {
        return new String[]{"Todos", "Disponible", "Ocupado"};
    }

    @Override
    protected int filterColumn() {
        return 3;
    }

    @Override
    protected Object keyOf(Technician technician) {
        return technician.getTechnicianId();
    }

    @Override
    protected Technician findByKey(Object key) {
        return context.getState().findTechnician((Integer) key);
    }

    @Override
    protected List<Technician> loadAll() {
        return controller.getAll();
    }

    @Override
    protected List<Technician> search(String term) {
        return controller.find(term);
    }

    @Override
    protected String formTitle() {
        return "Datos del técnico";
    }

    @Override
    protected JPanel buildForm() {
        return new UiKit.FormBuilder()
                .add("ID:", lblId)
                .add("Nombre:", txtName)
                .add("Especialidad:", txtExpertise)
                .add("Disponibilidad:", chkAvailable)
                .build();
    }

    @Override
    protected void fillForm(Technician technician) {
        lblId.setText(String.valueOf(technician.getTechnicianId()));
        txtName.setText(technician.getName());
        txtExpertise.setText(technician.getExpertise());
        chkAvailable.setSelected(technician.isAvailable());
    }

    @Override
    protected void clearFields() {
        lblId.setText("(automático)");
        txtName.setText("");
        txtExpertise.setText("");
        chkAvailable.setSelected(true);
    }

    @Override
    protected Callable<Technician> createAction() {
        String name = txtName.getText();
        String expertise = txtExpertise.getText();
        boolean available = chkAvailable.isSelected();
        return () -> controller.create(name, expertise, available);
    }

    @Override
    protected Callable<Technician> updateAction(Object key) {
        String name = txtName.getText();
        String expertise = txtExpertise.getText();
        boolean available = chkAvailable.isSelected();
        return () -> controller.update((Integer) key, name, expertise, available);
    }

    @Override
    protected Callable<Void> deleteAction(Object key) {
        return () -> {
            controller.delete((Integer) key);
            return null;
        };
    }

    @Override
    protected String describe(Technician technician) {
        return "técnico #" + technician.getTechnicianId() + " (" + technician.getName() + ")";
    }

    @Override
    protected boolean canCreate() {
        return context.can(Permission.MANAGE_TECHNICIANS);
    }

    @Override
    protected boolean canUpdate() {
        return context.can(Permission.MANAGE_TECHNICIANS);
    }

    @Override
    protected boolean canDelete() {
        return context.can(Permission.DELETE_RECORDS);
    }
}
