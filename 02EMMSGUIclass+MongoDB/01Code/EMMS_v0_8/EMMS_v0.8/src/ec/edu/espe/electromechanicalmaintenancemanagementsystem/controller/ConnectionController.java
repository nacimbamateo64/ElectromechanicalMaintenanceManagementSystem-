package ec.edu.espe.electromechanicalmaintenancemanagementsystem.controller;

import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.*;

import java.util.Map;

/** Information for the "MongoDB Atlas connection status" screen (no credentials are shown). */
public class ConnectionController extends BaseController {

    public ConnectionController(AppContext context) {
        super(context);
    }

    public long ping() {
        require(Permission.VIEW_CONNECTION);
        return MongoConnection.ping();
    }

    public Map<String, Long> countDocuments() {
        require(Permission.VIEW_CONNECTION);
        return store().countDocuments();
    }

    public String clusterHost() {
        return MongoConnection.describeCluster();
    }

    /** Where the connection string comes from (environment variable, JVM option or user file). */
    public String configurationSource() {
        return ConnectionSettings.resolveSource().getLabel();
    }

    public String databaseName() {
        return MongoConnection.DATABASE_NAME;
    }

    /** Reads all the data again from Atlas. */
    public void reloadData() {
        context.reload();
    }
}
