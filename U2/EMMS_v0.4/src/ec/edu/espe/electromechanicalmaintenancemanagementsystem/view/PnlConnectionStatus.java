package ec.edu.espe.electromechanicalmaintenancemanagementsystem.view;

import ec.edu.espe.electromechanicalmaintenancemanagementsystem.controller.*;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.*;
import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.util.List;
import java.util.regex.Pattern;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;

import java.util.Map;

/** Status of the connection with MongoDB Atlas (no user names or passwords are shown). */
public class PnlConnectionStatus extends ModulePanel {
    private final ConnectionController controller;
    private final JLabel lblStatus = new JLabel("Sin verificar");
    private final JLabel lblLatency = UiKit.label("-");
    private final JLabel lblChecked = UiKit.label("-");
    private final DefaultTableModel model = UiKit.readOnlyModel("Colección", "Documentos");
    private final JButton btnTest = UiKit.button("Probar conexión", UiKit.Kind.SEARCH);
    private final JButton btnReload = UiKit.button("Recargar datos desde Atlas", UiKit.Kind.PRIMARY);

    public PnlConnectionStatus(AppContext context) {
        super(context, "Estado de conexión a MongoDB Atlas", "Verificación de la conexión compartida y del contenido de las colecciones.");
        this.controller = new ConnectionController(context);
        lblStatus.setFont(Theme.FONT_SECTION);
        JPanel info = new UiKit.FormBuilder()
                .add("Estado:", lblStatus)
                .add("Clúster:", UiKit.label(controller.clusterHost()))
                .add("Base de datos:", UiKit.label(controller.databaseName()))
                .add("Configuración:", UiKit.label("Variable de entorno " + MongoConnection.ENVIRONMENT_VARIABLE))
                .add("Tiempo de respuesta:", lblLatency)
                .add("Última verificación:", lblChecked)
                .addFull(UiKit.buttonRow(btnTest, btnReload))
                .build();
        JPanel left = UiKit.card();
        left.add(UiKit.sectionTitle("Conexión"), BorderLayout.NORTH);
        left.add(info, BorderLayout.CENTER);
        JPanel right = UiKit.card();
        right.add(UiKit.sectionTitle("Colecciones de maintenance_db"), BorderLayout.NORTH);
        JTable table = UiKit.table(model);
        right.add(UiKit.scroll(table), BorderLayout.CENTER);
        JPanel body = new JPanel(new GridLayout(1, 2, 12, 0));
        body.setOpaque(false);
        body.add(left);
        body.add(right);
        setContent(body);
        btnTest.addActionListener(event -> test());
        btnReload.addActionListener(event -> runTask("Recargando datos desde MongoDB Atlas...", () -> {
            controller.reloadData();
            return null;
        }, ignored -> {
            context.fireDataChanged();
            info("Datos recargados desde MongoDB Atlas.");
        }));
    }

    @Override
    public void onShow() {
        test();
    }

    @Override
    public void refreshData() {
        // the information is read on demand with "Probar conexión"
    }

    private void test() {
        lblStatus.setText("Verificando...");
        lblStatus.setForeground(Theme.TEXT_MUTED);
        BackgroundTask.run(this, "Verificando conexión con MongoDB Atlas...", () -> {
            long latency = controller.ping();
            return new Object[]{latency, controller.countDocuments()};
        }, result -> {
            lblStatus.setText("Conectado");
            lblStatus.setForeground(Theme.GREEN);
            lblLatency.setText(result[0] + " ms");
            lblChecked.setText(java.time.LocalTime.now().withNano(0).toString());
            model.setRowCount(0);
            @SuppressWarnings("unchecked")
            Map<String, Long> counts = (Map<String, Long>) result[1];
            for (Map.Entry<String, Long> entry : counts.entrySet()) {
                model.addRow(new Object[]{entry.getKey(), entry.getValue()});
            }
            setRecordCount(model.getRowCount());
        }, () -> {
            lblStatus.setText("Sin conexión");
            lblStatus.setForeground(Theme.RED);
        });
    }
}
