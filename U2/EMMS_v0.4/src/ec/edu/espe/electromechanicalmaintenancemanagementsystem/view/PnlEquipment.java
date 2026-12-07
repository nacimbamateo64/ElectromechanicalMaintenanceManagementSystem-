package ec.edu.espe.electromechanicalmaintenancemanagementsystem.view;

import ec.edu.espe.electromechanicalmaintenancemanagementsystem.controller.*;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.*;
import java.util.List;
import java.util.concurrent.Callable;
import javax.swing.*;

/** Electromechanical equipment module: each equipment belongs to one client. */
public class PnlEquipment extends AbstractCrudPanel<Equipment> {
    private final EquipmentController controller;
    private final JLabel lblId = UiKit.label("(automático)");
    private final JComboBox<ComboItem> cmbOwner = new JComboBox<>();
    private final JTextField txtName = UiKit.textField(20);
    private final JTextField txtSerial = UiKit.textField(20);
    private final JTextField txtLocation = UiKit.textField(20);
    private final JComboBox<String> cmbStatus = new JComboBox<>(EquipmentController.STATUSES);
    private final JLabel lblQr = UiKit.label("-");

    public PnlEquipment(AppContext context) {
        super(context, "Equipos electromecánicos", "Motores, bombas, generadores y demás equipos de cada cliente.");
        this.controller = new EquipmentController(context);
        cmbOwner.setFont(Theme.FONT_UI);
        cmbStatus.setFont(Theme.FONT_UI);
        buildLayout();
    }

    @Override
    protected String[] columns() {
        return new String[]{"ID", "Equipo", "N.º de serie", "Ubicación", "Estado", "Cliente", "Órdenes"};
    }

    @Override
    protected Object[] toRow(Equipment equipment) {
        Client owner = controller.findOwner(equipment.getEquipmentId());
        return new Object[]{equipment.getEquipmentId(), equipment.getName(), equipment.getSerialNumber(),
            equipment.getLocation(), equipment.getStatus(), owner == null ? "Sin cliente" : owner.getName(),
            context.getState().findOrdersByEquipment(equipment.getEquipmentId()).size()};
    }

    @Override
    protected void configureTable(JTable table) {
        UiKit.setWidths(table, 50, 170, 110, 140, 120, 170, 70);
        UiKit.statusColumn(table, 4);
    }

    @Override
    protected String[] filterOptions() {
        return new String[]{"Todos", "Operativo", "En mantenimiento", "Fuera de servicio"};
    }

    @Override
    protected int filterColumn() {
        return 4;
    }

    @Override
    protected Object keyOf(Equipment equipment) {
        return equipment.getEquipmentId();
    }

    @Override
    protected Equipment findByKey(Object key) {
        return context.getState().findEquipment((Integer) key);
    }

    @Override
    protected List<Equipment> loadAll() {
        return controller.getAll();
    }

    @Override
    protected List<Equipment> search(String term) {
        return controller.find(term);
    }

    @Override
    public void refreshData() {
        ComboItem selected = (ComboItem) cmbOwner.getSelectedItem();
        cmbOwner.removeAllItems();
        for (Client client : context.getState().clients) {
            cmbOwner.addItem(new ComboItem(client.getClientId(), client.getClientId() + " - " + client.getName()));
        }
        if (selected != null) {
            ComboItem.select(cmbOwner, selected.getId());
        }
        super.refreshData();
    }

    @Override
    protected String formTitle() {
        return "Datos del equipo";
    }

    @Override
    protected JPanel buildForm() {
        return new UiKit.FormBuilder()
                .add("ID:", lblId)
                .add("Cliente propietario:", cmbOwner)
                .add("Nombre:", txtName)
                .add("N.º de serie:", txtSerial)
                .add("Ubicación:", txtLocation)
                .add("Estado:", cmbStatus)
                .add("Código QR:", lblQr)
                .build();
    }

    @Override
    protected void fillForm(Equipment equipment) {
        lblId.setText(String.valueOf(equipment.getEquipmentId()));
        Client owner = controller.findOwner(equipment.getEquipmentId());
        if (owner != null) {
            ComboItem.select(cmbOwner, owner.getClientId());
        }
        txtName.setText(equipment.getName());
        txtSerial.setText(equipment.getSerialNumber());
        txtLocation.setText(equipment.getLocation());
        cmbStatus.setSelectedItem(equipment.getStatus());
        lblQr.setText(equipment.hasQrCode() ? equipment.getQrCode().getGenerateUrl() : "Se genera al guardar");
    }

    @Override
    protected void clearFields() {
        lblId.setText("(automático)");
        txtName.setText("");
        txtSerial.setText("");
        txtLocation.setText("");
        cmbStatus.setSelectedIndex(0);
        lblQr.setText("Se genera al guardar");
    }

    @Override
    protected Callable<Equipment> createAction() {
        int owner = ComboItem.selectedId(cmbOwner);
        String name = txtName.getText();
        String serial = txtSerial.getText();
        String location = txtLocation.getText();
        String status = (String) cmbStatus.getSelectedItem();
        return () -> controller.create(name, serial, location, status, owner);
    }

    @Override
    protected Callable<Equipment> updateAction(Object key) {
        int owner = ComboItem.selectedId(cmbOwner);
        String name = txtName.getText();
        String serial = txtSerial.getText();
        String location = txtLocation.getText();
        String status = (String) cmbStatus.getSelectedItem();
        return () -> controller.update((Integer) key, name, serial, location, status, owner);
    }

    @Override
    protected Callable<Void> deleteAction(Object key) {
        return () -> {
            controller.delete((Integer) key);
            return null;
        };
    }

    @Override
    protected String describe(Equipment equipment) {
        return "equipo #" + equipment.getEquipmentId() + " (" + equipment.getName() + ")";
    }

    @Override
    protected boolean canCreate() {
        return context.can(Permission.MANAGE_EQUIPMENT);
    }

    @Override
    protected boolean canUpdate() {
        return context.can(Permission.MANAGE_EQUIPMENT);
    }

    @Override
    protected boolean canDelete() {
        return context.can(Permission.DELETE_RECORDS);
    }
}
