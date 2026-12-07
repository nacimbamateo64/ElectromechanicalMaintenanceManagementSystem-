package ec.edu.espe.electromechanicalmaintenancemanagementsystem.view;

import ec.edu.espe.electromechanicalmaintenancemanagementsystem.controller.*;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.*;
import java.util.List;
import java.util.concurrent.Callable;
import javax.swing.*;

/**
 * Clients module: main CRUD of the Wednesday requirement
 * (Create, Read All, Find, Update, Delete, Clear and Refresh from MongoDB Atlas).
 */
public class PnlClients extends AbstractCrudPanel<Client> {
    private final ClientController controller;
    private final JLabel lblId = UiKit.label("(automático)");
    private final JTextField txtName = UiKit.textField(20);
    private final JTextField txtContact = UiKit.textField(20);
    private final JTextField txtAddress = UiKit.textField(20);

    public PnlClients(AppContext context) {
        super(context, "Clientes", "Registro de clientes y sus datos de contacto. Teléfono: 10 dígitos iniciando con 0.");
        this.controller = new ClientController(context);
        buildLayout();
    }

    @Override
    protected String[] columns() {
        return new String[]{"ID", "Nombre", "Teléfono", "Dirección", "Equipos", "Órdenes"};
    }

    @Override
    protected Object[] toRow(Client client) {
        return new Object[]{client.getClientId(), client.getName(), client.getContactInfo(), client.getAddress(),
            client.countEquipment(), context.getState().findOrdersByClient(client.getClientId()).size()};
    }

    @Override
    protected void configureTable(JTable table) {
        UiKit.setWidths(table, 50, 200, 110, 220, 70, 70);
    }

    @Override
    protected Object keyOf(Client client) {
        return client.getClientId();
    }

    @Override
    protected Client findByKey(Object key) {
        return context.getState().findClient((Integer) key);
    }

    @Override
    protected List<Client> loadAll() {
        return controller.getAllClients();
    }

    @Override
    protected List<Client> search(String term) {
        return controller.findClients(term);
    }

    @Override
    protected String formTitle() {
        return "Datos del cliente";
    }

    @Override
    protected JPanel buildForm() {
        return new UiKit.FormBuilder()
                .add("ID:", lblId)
                .add("Nombre:", txtName)
                .add("Teléfono:", txtContact)
                .add("Dirección:", txtAddress)
                .build();
    }

    @Override
    protected void fillForm(Client client) {
        lblId.setText(String.valueOf(client.getClientId()));
        txtName.setText(client.getName());
        txtContact.setText(client.getContactInfo());
        txtAddress.setText(client.getAddress());
    }

    @Override
    protected void clearFields() {
        lblId.setText("(automático)");
        txtName.setText("");
        txtContact.setText("");
        txtAddress.setText("");
        txtName.requestFocusInWindow();
    }

    @Override
    protected Callable<Client> createAction() {
        String name = txtName.getText();
        String contact = txtContact.getText();
        String address = txtAddress.getText();
        ClientValidator.validate(name, contact, address);
        return () -> controller.createClient(name, contact, address);
    }

    @Override
    protected Callable<Client> updateAction(Object key) {
        String name = txtName.getText();
        String contact = txtContact.getText();
        String address = txtAddress.getText();
        ClientValidator.validate(name, contact, address);
        return () -> controller.updateClient((Integer) key, name, contact, address);
    }

    @Override
    protected Callable<Void> deleteAction(Object key) {
        return () -> {
            controller.deleteClient((Integer) key);
            return null;
        };
    }

    @Override
    protected String describe(Client client) {
        return "cliente #" + client.getClientId() + " (" + client.getName() + ")";
    }

    @Override
    protected boolean canCreate() {
        return context.can(Permission.MANAGE_CLIENTS);
    }

    @Override
    protected boolean canUpdate() {
        return context.can(Permission.MANAGE_CLIENTS);
    }

    @Override
    protected boolean canDelete() {
        return context.can(Permission.DELETE_RECORDS);
    }
}
