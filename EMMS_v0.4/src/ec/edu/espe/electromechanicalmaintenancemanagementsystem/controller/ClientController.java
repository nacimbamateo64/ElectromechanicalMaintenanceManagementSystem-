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
}
