package ec.edu.espe.electromechanicalmaintenancemanagementsystem.view;

import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.MongoConnection;

/**
 * Entry point of EMMS: Splash (connection check) -> Login -> FrmMain.
 * Every record is read from and written to MongoDB Atlas (database maintenance_db).
 *
 * @author Nacimba Mateo, Group5, @ESPE
 */
public class ElectromechanicalMaintenanceManagementSystem {

    public static void main(String[] args) {
        // Opens the shared MongoDB Atlas connection in the background while the splash is shown.
        MongoConnection.warmUpAsync();
        java.awt.EventQueue.invokeLater(() -> new FrmSplash().start());
    }
}
