package ec.edu.espe.electromechanicalmaintenancemanagementsystem.controller;

import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.*;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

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

    public String databaseName() {
        return MongoConnection.DATABASE_NAME;
    }

    /** Reads all the data again from Atlas. */
    public void reloadData() {
        context.reload();
    }
}
