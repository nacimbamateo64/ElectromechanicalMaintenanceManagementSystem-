package ec.edu.espe.electromechanicalmaintenancemanagementsystem.testutils;

import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.MongoRepository;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeMap;
import org.bson.Document;

/** MongoRepository kept in memory, so the unit tests never need MongoDB Atlas. */
public class InMemoryRepository extends MongoRepository {
    private final TreeMap<Integer, Document> documents = new TreeMap<>();

    public InMemoryRepository(String collectionName) {
        super(collectionName);
    }

    @Override
    public List<Document> findAll() {
        List<Document> copies = new ArrayList<>();
        for (Document document : documents.values()) {
            copies.add(new Document(document));
        }
        return copies;
    }

    @Override
    public Document findById(int id) {
        Document document = documents.get(id);
        return document == null ? null : new Document(document);
    }

    @Override
    public void save(int id, Document document) {
        Document copy = new Document(document);
        copy.put("_id", id);
        documents.put(id, copy);
    }

    @Override
    public void delete(int id) {
        documents.remove(id);
    }

    @Override
    public long count() {
        return documents.size();
    }

    /** Raw stored documents (used to check that no plain password is saved). */
    public String dump() {
        return documents.values().toString();
    }
}
