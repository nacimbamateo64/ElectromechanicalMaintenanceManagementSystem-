package ec.edu.espe.electromechanicalmaintenancemanagementsystem.model;

/**
 * ABSTRACTION: contract for loading and saving the whole system state.
 * MongoDataStore implements it with the collections of maintenance_db in MongoDB Atlas;
 * the unit tests use in-memory implementations, so the controllers never depend on the
 * concrete database.
 */
public interface PersistenceStore {
    /** Reads every record and rebuilds the relations between them. Never returns null. */
    SystemState load();

    /** Writes every record of the given state. */
    void save(SystemState state);
}
