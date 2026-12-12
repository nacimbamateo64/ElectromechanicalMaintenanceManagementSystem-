package ec.edu.espe.electromechanicalmaintenancemanagementsystem.view;

import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.JsonDataStore;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.MaintenanceMenu;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.MongoConnection;
import java.util.Scanner;

/**
 * Entry point. Without arguments it opens the desktop application (Splash -> Login -> FrmMain);
 * with --console it starts the original console menu that works with the JSON data store.
 */
public class ElectromechanicalMaintenanceManagementSystem {

   public static void main(String[] args) {
    if (args.length > 0 && "--console".equals(args[0])) {
        new MaintenanceMenu(new JsonDataStore("data"), new Scanner(System.in)).run();
        return;
    }
    // Opens the shared MongoDB Atlas connection in the background while the splash is shown.
    MongoConnection.warmUpAsync();
    java.awt.EventQueue.invokeLater(() -> new FrmSplash().start());
}
}