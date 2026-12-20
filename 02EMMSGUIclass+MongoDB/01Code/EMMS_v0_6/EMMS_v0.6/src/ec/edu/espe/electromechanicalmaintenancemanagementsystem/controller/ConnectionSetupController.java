package ec.edu.espe.electromechanicalmaintenancemanagementsystem.controller;

import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.ConnectionSettings;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.MongoConnection;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.UserStore;

/**
 * Start-up of the application before anybody logs in: checks that a MongoDB connection
 * string exists (MONGODB_URI, -Demms.mongodb.uri or ~/.emms/config.properties), tests it
 * and makes sure the initial administrator exists in the "users" collection.
 */
public class ConnectionSetupController {

    /** True when one of the three sources has a connection string. */
    public boolean isConfigured() {
        return MongoConnection.isConfigured();
    }

    /** Spanish description of where the connection string comes from. */
    public String describeSource() {
        return ConnectionSettings.resolveSource().getLabel();
    }

    public String configFileLocation() {
        return ConnectionSettings.configFile().toString();
    }

    /** Pings the cluster with a string typed by the user, without saving it. Returns milliseconds. */
    public long testConnection(String uri) {
        return MongoConnection.testConnection(uri);
    }

    /**
     * Tests the string and, only if Atlas answers, saves it in the user's configuration file
     * and reopens the shared connection with it.
     */
    public long saveConnection(String uri) {
        long milliseconds = MongoConnection.testConnection(uri);
        ConnectionSettings.saveToUserFile(uri);
        MongoConnection.reconnect();
        return milliseconds;
    }

    /**
     * Connects with the configured string and creates the initial administrator (admin / Admin123*)
     * if the users collection is empty. Returns true when the administrator was created now.
     */
    public boolean prepareDatabase(UserStore userStore) {
        MongoConnection.ping();
        return userStore.ensureInitialAdministrator();
    }
}
