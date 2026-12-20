package ec.edu.espe.electromechanicalmaintenancemanagementsystem.model;

import com.mongodb.MongoException;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.ReplaceOptions;
import com.mongodb.client.model.Sorts;
import java.util.ArrayList;
import java.util.List;
import org.bson.Document;

/**
 * Generic access to one MongoDB collection whose documents use the numeric ID
 * of the entity as _id. Every write is an upsert of ONE document, so existing
 * data is never replaced in bulk.
 */
public class MongoRepository {
    private final String collectionName;

    public MongoRepository(String collectionName) {
        this.collectionName = collectionName;
    }

    public String getCollectionName() {
        return collectionName;
    }

    private MongoCollection<Document> collection() {
        return MongoConnection.getDatabase().getCollection(collectionName);
    }

    public List<Document> findAll() {
        try {
            return collection().find().sort(Sorts.ascending("_id")).into(new ArrayList<>());
        } catch (MongoException exception) {
            throw failure("leer", exception);
        }
    }

    public Document findById(int id) {
        try {
            return collection().find(Filters.eq("_id", id)).first();
        } catch (MongoException exception) {
            throw failure("leer", exception);
        }
    }

    /** Inserts or replaces the document with the given _id. */
    public void save(int id, Document document) {
        document.put("_id", id);
        try {
            collection().replaceOne(Filters.eq("_id", id), document, new ReplaceOptions().upsert(true));
        } catch (MongoException exception) {
            throw failure("guardar", exception);
        }
    }

    public void delete(int id) {
        try {
            collection().deleteOne(Filters.eq("_id", id));
        } catch (MongoException exception) {
            throw failure("eliminar", exception);
        }
    }

    public long count() {
        try {
            return collection().countDocuments();
        } catch (MongoException exception) {
            throw failure("contar", exception);
        }
    }

    private DataAccessException failure(String action, MongoException exception) {
        return new DataAccessException("No se pudo " + action + " en la colección '" + collectionName
                + "' de MongoDB Atlas. Verifique su conexión a internet. Detalle: " + exception.getMessage(), exception);
    }
}
