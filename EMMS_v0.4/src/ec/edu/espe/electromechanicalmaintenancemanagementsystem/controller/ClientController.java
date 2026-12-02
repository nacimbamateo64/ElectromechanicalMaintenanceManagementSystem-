/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package ec.edu.espe.electromechanicalmaintenancemanagementsystem.controller;

/**
 *
 * @author Nacimba Mateo, Group5, @ESPE
 */
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.Client;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.ClientValidator;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.PersistenceStore;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.SystemState;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.Searchable;
import java.util.ArrayList;
import java.util.List;

/** CRUD logic for clients. The window only calls these methods and shows the result. */
public class ClientController {
    private final SystemState state;
    private final PersistenceStore dataStore;

    public ClientController(SystemState state, PersistenceStore dataStore) {
        this.state = state;
        this.dataStore = dataStore;
    }

    /** CREATE: validates, adds the client with the next free ID and saves to disk. */
    public Client createClient(String name, String contactInfo, String address) {
        ClientValidator.validate(name, contactInfo, address);
        Client client = new Client(state.nextClientId(), name.trim(), contactInfo.trim(), address.trim());
        state.clients.add(client);
        dataStore.save(state);
        return client;
    }

    /** READ ALL: returns a copy of the list so the window cannot modify the original by accident. */
    public List<Client> getAllClients() {
        return new ArrayList<>(state.clients);
    }
        /** FIND: blank term returns everyone; otherwise keeps the clients whose ID, name or contact match. */
    public List<Client> findClients(String term) {
        if (term == null || term.trim().isEmpty()) {
            return getAllClients();
        }
        return Searchable.filter(state.clients, term.trim());
    }

    /** UPDATE: validates, changes name, contact and address of the client and saves to disk. */
    public Client updateClient(int clientId, String name, String contactInfo, String address) {
        Client client = state.findClient(clientId);
        if (client == null) {
            throw new IllegalArgumentException("El cliente seleccionado ya no existe.");
        }
        ClientValidator.validate(name, contactInfo, address);
        client.updateContactDetails(name.trim(), contactInfo.trim(), address.trim());
        dataStore.save(state);
        return client;
    }

    /** DELETE: refuses to delete a client that still has equipment or orders, so no record is left orphaned. */
    public void deleteClient(int clientId) {
        Client client = state.findClient(clientId);
        if (client == null) {
            throw new IllegalArgumentException("El cliente seleccionado ya no existe.");
        }
        if (client.hasEquipment()) {
            throw new IllegalArgumentException("No se puede eliminar: el cliente tiene equipos asociados.");
        }
        if (!state.findOrdersByClient(clientId).isEmpty()) {
            throw new IllegalArgumentException("No se puede eliminar: el cliente tiene órdenes registradas.");
        }
        state.clients.remove(client);
        dataStore.save(state);
    }
}
