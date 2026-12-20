package ec.edu.espe.electromechanicalmaintenancemanagementsystem.view;

import ec.edu.espe.electromechanicalmaintenancemanagementsystem.controller.AuthController;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.controller.ConnectionSetupController;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.UserStore;
import javax.swing.JOptionPane;
import javax.swing.SwingWorker;
import javax.swing.Timer;

/**
 * Start-up screen. While the progress bar moves it checks the MongoDB connection in the
 * background: if no connection string is configured it opens DlgConnectionSetup; if Atlas
 * does not answer it offers to retry, change the connection or exit. It also creates the
 * initial administrator in the "users" collection when the collection is empty.
 *
 * @author Nacimba Mateo, Group5, @ESPE
 */
public class FrmSplash extends javax.swing.JFrame {

    private static final java.util.logging.Logger logger = java.util.logging.Logger.getLogger(FrmSplash.class.getName());
    private static final int TICK_MILLISECONDS = 30;

    private final ConnectionSetupController setup = new ConnectionSetupController();
    private final UserStore userStore = new UserStore();
    private Timer timer;
    private boolean databaseReady;

    public FrmSplash() {
        initComponents();
        getContentPane().setBackground(Theme.NAVY);
        getRootPane().setBorder(javax.swing.BorderFactory.createLineBorder(Theme.ACCENT, 1));
        progressBar.setForeground(Theme.ACCENT);
        progressBar.setBackground(Theme.NAVY_LIGHT);
        progressBar.setBorderPainted(false);
        progressBar.setStringPainted(false);
        lblStatus.setForeground(Theme.MUTED);
        pack();
        setLocationRelativeTo(null);
    }

    public void start() {
        setVisible(true);
        timer = new Timer(TICK_MILLISECONDS, event -> advance());
        timer.start();
        prepareDatabase();
    }

    /** The bar stops at 90 % until MongoDB answers, then finishes and opens the login. */
    private void advance() {
        int value = progressBar.getValue();
        if (value < 90 || databaseReady) {
            progressBar.setValue(value + 1);
        }
        if (progressBar.getValue() >= 100) {
            timer.stop();
            openLogin();
        }
    }

    private void prepareDatabase() {
        if (!setup.isConfigured()) {
            askForConnection("No se encontró la cadena de conexión (variable de entorno MONGODB_URI). "
                    + "Ingrésela para continuar.");
            return;
        }
        lblStatus.setText("Conectando con MongoDB Atlas...");
        new SwingWorker<Boolean, Void>() {
            @Override
            protected Boolean doInBackground() {
                return setup.prepareDatabase(userStore);
            }

            @Override
            protected void done() {
                try {
                    boolean adminCreated = get();
                    lblStatus.setText(adminCreated ? "Usuario administrador inicial creado (admin)." : "Listo");
                    databaseReady = true;
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                } catch (java.util.concurrent.ExecutionException exception) {
                    logger.log(java.util.logging.Level.WARNING, "MongoDB no disponible", exception.getCause());
                    offerRetry(exception.getCause().getMessage());
                }
            }
        }.execute();
    }

    private void askForConnection(String reason) {
        timer.stop();
        if (DlgConnectionSetup.ask(this, reason)) {
            timer.start();
            prepareDatabase();
        } else {
            exit();
        }
    }

    /** MongoDB did not answer: retry, change the connection string or exit. */
    private void offerRetry(String message) {
        timer.stop();
        String[] options = {"Reintentar", "Cambiar conexión", "Salir"};
        int choice = JOptionPane.showOptionDialog(this, "<html><p style='width:380px'>No se pudo conectar con "
                + "MongoDB Atlas.<br><br>" + message + "<br><br>Verifique su conexión a internet y que su IP esté "
                + "autorizada en Network Access de Atlas.</p></html>", "Sin conexión con la base de datos",
                JOptionPane.DEFAULT_OPTION, JOptionPane.WARNING_MESSAGE, null, options, options[0]);
        if (choice == 0) {
            timer.start();
            prepareDatabase();
        } else if (choice == 1) {
            askForConnection(null);
        } else {
            exit();
        }
    }

    private void exit() {
        dispose();
        System.exit(0);
    }

    private void openLogin() {
        dispose();
        new FrmLogin(new AuthController(userStore)).setVisible(true);
    }

    /**
     * This method is called from within the constructor to initialize the form.
     * WARNING: Do NOT modify this code. The content of this method is always
     * regenerated by the Form Editor.
     */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        lblTitle = new javax.swing.JLabel();
        progressBar = new javax.swing.JProgressBar();
        lblStatus = new javax.swing.JLabel();

        setDefaultCloseOperation(javax.swing.WindowConstants.EXIT_ON_CLOSE);
        setUndecorated(true);
        setResizable(false);

        lblTitle.setFont(new java.awt.Font("Segoe UI", 1, 18)); // NOI18N
        lblTitle.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        lblTitle.setIcon(new javax.swing.ImageIcon(getClass().getResource("/ec/edu/espe/electromechanicalmaintenancemanagementsystem/resources/logo_emms.png"))); // NOI18N

        progressBar.setStringPainted(true);

        lblStatus.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        lblStatus.setText("Iniciando...");

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(lblStatus, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addContainerGap())
            .addComponent(lblTitle, javax.swing.GroupLayout.DEFAULT_SIZE, 684, Short.MAX_VALUE)
            .addGroup(layout.createSequentialGroup()
                .addGap(39, 39, 39)
                .addComponent(progressBar, javax.swing.GroupLayout.PREFERRED_SIZE, 594, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addComponent(lblTitle, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addGap(18, 18, 18)
                .addComponent(progressBar, javax.swing.GroupLayout.PREFERRED_SIZE, 22, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(18, 18, 18)
                .addComponent(lblStatus, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addGap(18, 18, 18))
        );

        pack();
    }// </editor-fold>//GEN-END:initComponents

   

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JLabel lblStatus;
    private javax.swing.JLabel lblTitle;
    private javax.swing.JProgressBar progressBar;
    // End of variables declaration//GEN-END:variables
}
