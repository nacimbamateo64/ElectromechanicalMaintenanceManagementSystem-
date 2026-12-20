package ec.edu.espe.electromechanicalmaintenancemanagementsystem.controller;

import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.BillingDocument;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.Client;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.utils.ClientValidator;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.utils.InputValidator;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.Permission;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.Searchable;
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

    /** CREATE without identification and e-mail (both optional). */
    public Client createClient(String name, String contactInfo, String address) {
        return createClient(name, contactInfo, address, "", "");
    }

    /**
     * CREATE: validates (utils.ClientValidator), rejects duplicated phones and identifications,
     * assigns the next free ID and saves in MongoDB.
     */
    public Client createClient(String name, String contactInfo, String address, String identification, String email) {
        require(Permission.MANAGE_CLIENTS);
        ClientValidator.validate(name, contactInfo, address, identification, email);
        String id = InputValidator.validateOptionalIdentification(identification);
        rejectDuplicatedContact(contactInfo.trim(), -1);
        rejectDuplicatedIdentification(id, -1);
        Client client = new Client(state().nextClientId(), name.trim(), contactInfo.trim(), address.trim());
        client.setIdentification(id);
        client.setEmail(InputValidator.validateOptionalEmail(email));
        state().clients.add(client);
        try {
            persist(() -> store().saveClient(client));
        } catch (RuntimeException exception) {
            state().clients.remove(client);
            throw exception;
        }
        return client;
    }

    /** UPDATE keeping the identification and e-mail already stored. */
    public Client updateClient(int clientId, String name, String contactInfo, String address) {
        Client client = state().findClient(clientId);
        return updateClient(clientId, name, contactInfo, address,
                client == null ? "" : client.getIdentification(), client == null ? "" : client.getEmail());
    }

    /** UPDATE: validates and changes the data of the selected client. */
    public Client updateClient(int clientId, String name, String contactInfo, String address, String identification,
            String email) {
        require(Permission.MANAGE_CLIENTS);
        Client client = requireClient(clientId);
        ClientValidator.validate(name, contactInfo, address, identification, email);
        String id = InputValidator.validateOptionalIdentification(identification);
        rejectDuplicatedContact(contactInfo.trim(), clientId);
        rejectDuplicatedIdentification(id, clientId);
        client.updateContactDetails(name.trim(), contactInfo.trim(), address.trim());
        client.setIdentification(id);
        client.setEmail(InputValidator.validateOptionalEmail(email));
        persist(() -> store().saveClient(client));
        return client;
    }

    /** DELETE: only with the delete permission, and never a client with equipment, orders or billing documents. */
    public void deleteClient(int clientId) {
        require(Permission.DELETE_RECORDS);
        Client client = requireClient(clientId);
        if (client.hasEquipment()) {
            throw new IllegalArgumentException("No se puede eliminar: el cliente tiene equipos asociados.");
        }
        if (!state().findOrdersByClient(clientId).isEmpty()) {
            throw new IllegalArgumentException("No se puede eliminar: el cliente tiene órdenes registradas.");
        }
        int documents = countBillingDocuments(clientId);
        if (documents > 0) {
            throw new IllegalArgumentException("No se puede eliminar: el cliente tiene " + documents
                    + " documento(s) de facturación (cotizaciones, comprobantes o facturas).");
        }
        persist(() -> store().deleteClient(clientId));
        state().clients.remove(client);
    }

    private Client requireClient(int clientId) {
        return requireFound(state().findClient(clientId), "El cliente seleccionado ya no existe.");
    }

    /** Quotes, vouchers and invoices of the client (they would be left orphaned if it were deleted). */
    private int countBillingDocuments(int clientId) {
        int documents = 0;
        for (BillingDocument document : state().billingDocuments) {
            if (document.getClientId() == clientId) {
                documents++;
            }
        }
        return documents;
    }

    private void rejectDuplicatedIdentification(String identification, int ignoredClientId) {
        if (identification.isEmpty()) {
            return;
        }
        for (Client other : state().clients) {
            if (other.getClientId() != ignoredClientId && identification.equals(other.getIdentification())) {
                throw new IllegalArgumentException("Ya existe un cliente con la identificación " + identification
                        + " (ID " + other.getClientId() + ": " + other.getName() + ").");
            }
        }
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
