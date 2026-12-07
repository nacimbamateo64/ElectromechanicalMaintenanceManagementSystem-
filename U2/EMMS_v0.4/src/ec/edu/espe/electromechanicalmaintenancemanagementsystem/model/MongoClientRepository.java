package ec.edu.espe.electromechanicalmaintenancemanagementsystem.model;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.ReplaceOptions;
import com.mongodb.client.model.Sorts;
import java.util.ArrayList;
import java.util.List;
import org.bson.Document;

/**
 * CRUD of the "clients" collection in MongoDB.
 * Uses the same document format as mongodb/clients.json:
 * _id = clientId, name, contactInfo, address, equipmentIds.
 */
public class MongoClientRepository {
    private final MongoCollection<Document> collection;

    public MongoClientRepository() {
        this.collection = MongoConnection.getDatabase().getCollection("clients");
    }

    /** Reads every client. Equipment is linked using the equipments already loaded in the state. */
    public List<Client> findAll(SystemState state) {
        List<Client> clients = new ArrayList<>();
        for (Document document : collection.find().sort(Sorts.ascending("_id"))) {
            clients.add(toClient(document, state));
        }
        return clients;
    }

    /** Inserts or replaces the client (same _id = same client). */
    public void save(Client client) {
        collection.replaceOne(Filters.eq("_id", client.getClientId()), toDocument(client),
                new ReplaceOptions().upsert(true));
    }

    public void delete(int clientId) {
        collection.deleteOne(Filters.eq("_id", clientId));
    }

    private static Client toClient(Document document, SystemState state) {
        int clientId = number(document.get("clientId"), number(document.get("_id"), 0));
        Client client = new Client(clientId, document.getString("name"),
                document.getString("contactInfo"), document.getString("address"));
        List<?> equipmentIds = document.getList("equipmentIds", Object.class, new ArrayList<>());
        for (Object id : equipmentIds) {
            Equipment equipment = state == null ? null : state.findEquipment(number(id, -1));
            if (equipment != null) {
                client.addEquipment(equipment);
            }
        }
        return client;
    }

    private static Document toDocument(Client client) {
        List<Integer> equipmentIds = new ArrayList<>();
        for (Equipment equipment : client.getEquipmentList()) {
            equipmentIds.add(equipment.getEquipmentId());
        }
        return new Document("_id", client.getClientId())
                .append("_class", "Client")
                .append("parentClass", "Person")
                .append("clientId", client.getClientId())
                .append("role", client.getRole())
                .append("name", client.getName())
                .append("contactInfo", client.getContactInfo())
                .append("address", client.getAddress())
                .append("equipmentIds", equipmentIds);
    }

    /** mongoimport may store numbers as Int32, Int64 or Double, so accept any Number. */
    private static int number(Object value, int defaultValue) {
        return value instanceof Number number ? number.intValue() : defaultValue;
    }
}
