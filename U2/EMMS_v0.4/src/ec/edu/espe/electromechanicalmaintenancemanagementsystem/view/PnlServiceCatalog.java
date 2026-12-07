package ec.edu.espe.electromechanicalmaintenancemanagementsystem.view;

import ec.edu.espe.electromechanicalmaintenancemanagementsystem.controller.*;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.*;
import java.awt.BorderLayout;
import java.util.List;
import java.util.concurrent.Callable;
import javax.swing.*;

/**
 * Service catalogue: prices in USD stored in MongoDB. A new price only applies to NEW orders;
 * existing orders keep the price copied when they were created.
 */
public class PnlServiceCatalog extends AbstractCrudPanel<MaintenanceService> {
    private final CatalogController controller;
    private final JLabel lblId = UiKit.label("(automático)");
    private final JComboBox<ComboItem> cmbType = new JComboBox<>();
    private final JTextField txtName = UiKit.textField(18);
    private final JTextField txtPrice = UiKit.textField(10);
    private final JCheckBox chkActive = new JCheckBox("Activo (disponible para nuevas órdenes)", true);
    private final JLabel lblUsage = UiKit.label(" ");

    public PnlServiceCatalog(AppContext context) {
        super(context, "Catálogo de servicios", "Precios de referencia en USD. Los cambios no alteran órdenes ya registradas.");
        this.controller = new CatalogController(context);
        for (String type : CatalogController.TYPES) {
            cmbType.addItem(new ComboItem(0, type, CatalogController.describeType(type)));
        }
        chkActive.setOpaque(false);
        buildLayout();
        btnDelete.setVisible(false);
    }

    @Override
    protected String[] columns() {
        return new String[]{"ID", "Servicio", "Categoría", "Precio USD", "Prioridad", "Estado", "Órdenes"};
    }

    @Override
    protected Object[] toRow(MaintenanceService service) {
        return new Object[]{service.getServiceId(), service.getServiceName(), service.getCategory(),
            ReportGenerator.money(service.calculatePrice()), WorkOrderService.describePriority(service.getDefaultPriority()),
            service.isActive() ? "Activo" : "Inactivo", controller.countOrdersUsing(service.getServiceId())};
    }

    @Override
    protected void configureTable(JTable table) {
        UiKit.setWidths(table, 45, 300, 110, 95, 85, 85, 70);
        UiKit.alignRight(table, 3);
        UiKit.statusColumn(table, 4);
        UiKit.statusColumn(table, 5);
    }

    @Override
    protected String[] filterOptions() {
        return new String[]{"Todas", "Preventivo", "Correctivo", "Diagnóstico", "Emergencia"};
    }

    @Override
    protected int filterColumn() {
        return 2;
    }

    @Override
    protected Object keyOf(MaintenanceService service) {
        return service.getServiceId();
    }

    @Override
    protected MaintenanceService findByKey(Object key) {
        return MaintenancePriceCatalog.findById((Integer) key);
    }

    @Override
    protected List<MaintenanceService> loadAll() {
        return controller.getAll();
    }

    @Override
    protected List<MaintenanceService> search(String term) {
        List<MaintenanceService> result = new java.util.ArrayList<>();
        for (MaintenanceService service : controller.getAll()) {
            if (Searchable.containsIgnoreCase(service.getServiceName(), term)
                    || Searchable.containsIgnoreCase(service.getCategory(), term)
                    || String.valueOf(service.getServiceId()).equals(term)) {
                result.add(service);
            }
        }
        return result;
    }

    @Override
    protected String formTitle() {
        return "Datos del servicio";
    }

    @Override
    protected JPanel buildForm() {
        return new UiKit.FormBuilder()
                .add("ID:", lblId)
                .add("Tipo (clase):", cmbType)
                .add("Nombre:", txtName)
                .add("Precio (USD):", txtPrice)
                .add("Estado:", chkActive)
                .addFull(lblUsage)
                .build();
    }

    @Override
    protected void fillForm(MaintenanceService service) {
        lblId.setText(String.valueOf(service.getServiceId()));
        ComboItem.selectCode(cmbType, service.getClass().getSimpleName());
        cmbType.setEnabled(false);
        txtName.setText(service.getServiceName());
        txtPrice.setText(service.calculatePrice().toPlainString());
        chkActive.setSelected(service.isActive());
        int orders = controller.countOrdersUsing(service.getServiceId());
        lblUsage.setText("<html>Usado en " + orders + " órdenes. Esas órdenes conservan su precio histórico.</html>");
    }

    @Override
    protected void clearFields() {
        lblId.setText("(automático)");
        cmbType.setEnabled(true);
        cmbType.setSelectedIndex(0);
        txtName.setText("");
        txtPrice.setText("");
        chkActive.setSelected(true);
        lblUsage.setText(" ");
    }

    @Override
    protected Callable<MaintenanceService> createAction() {
        String type = ComboItem.selectedCode(cmbType);
        String name = txtName.getText();
        String price = txtPrice.getText();
        CostCalculator.parseAmount(price, "El precio");
        return () -> controller.create(type, name, price);
    }

    @Override
    protected Callable<MaintenanceService> updateAction(Object key) {
        String name = txtName.getText();
        String price = txtPrice.getText();
        boolean active = chkActive.isSelected();
        CostCalculator.parseAmount(price, "El precio");
        return () -> controller.update((Integer) key, name, price, active);
    }

    @Override
    protected Callable<Void> deleteAction(Object key) {
        return () -> {
            throw new IllegalStateException("Los servicios no se eliminan: desactívelos para conservar el historial.");
        };
    }

    @Override
    protected String describe(MaintenanceService service) {
        return "servicio #" + service.getServiceId() + " (" + service.getServiceName() + ")";
    }

    @Override
    protected boolean canCreate() {
        return context.can(Permission.MANAGE_PRICES);
    }

    @Override
    protected boolean canUpdate() {
        return context.can(Permission.MANAGE_PRICES);
    }

    @Override
    protected boolean canDelete() {
        return false;
    }
}
