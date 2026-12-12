package ec.edu.espe.electromechanicalmaintenancemanagementsystem.controller;

import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.AppUser;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.Client;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.ClientValidator;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.MongoDataStore;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.Permission;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.PersistenceStore;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.Searchable;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.SystemState;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.UserStore;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * CRUD of clients (Wednesday requirement): Create, Read All, Find, Update and Delete.
 * The window only calls these methods and shows the result; data is saved in MongoDB Atlas.
 */
public class ClientController extends BaseController {

    public ClientController(AppContext context) {
        super(context);
    }

    /** Compatibility constructor used by the older FrmClient window. */
    public ClientController(SystemState state, PersistenceStore dataStore, AppUser currentUser) {
        super(new AppContext(state, new MongoDataStore(), new UserStore(Path.of("data")), currentUser));
    }

    /** READ ALL: copy of the list so the window cannot modify the original by accident. */
    public List<Client> getAllClients() {
        require(Permission.VIEW_CLIENTS);
        return new ArrayList<>(state().clients);
    }

    /** FIND: blank term returns everyone; otherwise ID, name or contact must match. */
    public List<Client> findClients(String term) {
        require(Permission.VIEW_CLIENTS);
        if (term == null || term.trim().isEmpty()) {
            return getAllClients();
        }
        return Searchable.filter(state().clients, term.trim());
    }

    public Client findById(int clientId) {
        require(Permission.VIEW_CLIENTS);
        return state().findClient(clientId);
    }

    /** CREATE: validates, rejects duplicated phones, assigns the next free ID and saves in MongoDB. */
    public Client createClient(String name, String contactInfo, String address) {
        require(Permission.MANAGE_CLIENTS);
        ClientValidator.validate(name, contactInfo, address);
        rejectDuplicatedContact(contactInfo.trim(), -1);
        Client client = new Client(state().nextClientId(), name.trim(), contactInfo.trim(), address.trim());
        state().clients.add(client);
        try {
            persist(() -> store().saveClient(client));
        } catch (RuntimeException exception) {
            state().clients.remove(client);
            throw exception;
        }
        return client;
    }

    /** UPDATE: validates and changes name, contact and address of the selected client. */
    public Client updateClient(int clientId, String name, String contactInfo, String address) {
        require(Permission.MANAGE_CLIENTS);
        Client client = state().findClient(clientId);
        if (client == null) {
            throw new IllegalArgumentException("El cliente seleccionado ya no existe.");
        }
        ClientValidator.validate(name, contactInfo, address);
        rejectDuplicatedContact(contactInfo.trim(), clientId);
        client.updateContactDetails(name.trim(), contactInfo.trim(), address.trim());
        persist(() -> store().saveClient(client));
        return client;
    }

    /** DELETE: only with the delete permission, and never a client with equipment or orders. */
    public void deleteClient(int clientId) {
        require(Permission.DELETE_RECORDS);
        Client client = state().findClient(clientId);
        if (client == null) {
            throw new IllegalArgumentException("El cliente seleccionado ya no existe.");
        }
        if (client.hasEquipment()) {
            throw new IllegalArgumentException("No se puede eliminar: el cliente tiene equipos asociados.");
        }
        if (!state().findOrdersByClient(clientId).isEmpty()) {
            throw new IllegalArgumentException("No se puede eliminar: el cliente tiene órdenes registradas.");
        }
        persist(() -> store().deleteClient(clientId));
        state().clients.remove(client);
    }

    private void rejectDuplicatedContact(String contactInfo, int ignoredClientId) {
        for (Client other : state().clients) {
            if (other.getClientId() != ignoredClientId && contactInfo.equals(other.getContactInfo())) {
                throw new IllegalArgumentException("Ya existe un cliente con el teléfono " + contactInfo
                        + " (ID " + other.getClientId() + ": " + other.getName() + ").");
            }
        }
    }
}
