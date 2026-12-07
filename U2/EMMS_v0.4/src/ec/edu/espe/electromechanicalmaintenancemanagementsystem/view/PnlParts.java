package ec.edu.espe.electromechanicalmaintenancemanagementsystem.view;

import ec.edu.espe.electromechanicalmaintenancemanagementsystem.controller.*;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.*;
import java.awt.BorderLayout;
import java.util.List;
import java.util.concurrent.Callable;
import javax.swing.*;

/**
 * Inventory module: spare parts CRUD, stock control (entries and exits) and low-stock view.
 * Stock only changes through movements or when a work order is completed.
 */
public class PnlParts extends AbstractCrudPanel<Part> {
    private final PartController controller;
    private final JLabel lblId = UiKit.label("(automático)");
    private final JTextField txtName = UiKit.textField(18);
    private final JTextField txtSupplier = UiKit.textField(18);
    private final JTextField txtUnitCost = UiKit.textField(10);
    private final JSpinner spnStock = new JSpinner(new SpinnerNumberModel(0, 0, 100000, 1));
    private final JSpinner spnMinimum = new JSpinner(new SpinnerNumberModel(Part.DEFAULT_MINIMUM_STOCK, 0, 100000, 1));
    private final JComboBox<String> cmbMovement = new JComboBox<>(new String[]{"Entrada (compra)", "Salida (baja/daño)"});
    private final JSpinner spnMovement = new JSpinner(new SpinnerNumberModel(1, 1, 100000, 1));
    private final JTextField txtReason = UiKit.textField(18);
    private final JButton btnMovement = UiKit.button("Registrar movimiento", UiKit.Kind.UPDATE);
    private JPanel movementCard;

    public PnlParts(AppContext context) {
        super(context, "Inventario de repuestos", "Gestión de repuestos, control de existencias y alertas de stock bajo.");
        this.controller = new PartController(context);
        btnMovement.addActionListener(event -> registerMovement());
        buildLayout();
    }

    @Override
    protected String[] columns() {
        return new String[]{"ID", "Código", "Repuesto", "Proveedor", "Disponible", "Mínimo", "Reservado",
            "Precio unitario", "Valor existencias", "Estado de stock"};
    }

    @Override
    protected Object[] toRow(Part part) {
        return new Object[]{part.getPartId(), ReportGenerator.partCode(part), part.getName(), part.getSupplier(),
            part.getStockQuantity(), part.getMinimumStock(), controller.reservedUnits(part.getPartId()),
            ReportGenerator.money(part.getUnitPrice()), ReportGenerator.money(part.calculatePrice()),
            part.describeStockLevel()};
    }

    @Override
    protected void configureTable(JTable table) {
        UiKit.setWidths(table, 40, 75, 170, 140, 75, 65, 75, 95, 110, 105);
        UiKit.alignRight(table, 7, 8);
        UiKit.numericSorting(table, 7);
        UiKit.numericSorting(table, 8);
        UiKit.statusColumn(table, 9);
    }

    @Override
    protected String[] filterOptions() {
        return new String[]{"Todos", "Disponible", "Stock bajo", "Agotado"};
    }

    @Override
    protected int filterColumn() {
        return 9;
    }

    @Override
    protected Object keyOf(Part part) {
        return part.getPartId();
    }

    @Override
    protected Part findByKey(Object key) {
        return context.getState().findPart((Integer) key);
    }

    @Override
    protected List<Part> loadAll() {
        return controller.getAll();
    }

    @Override
    protected List<Part> search(String term) {
        return controller.find(term);
    }

    @Override
    protected String formTitle() {
        return "Datos del repuesto";
    }

    @Override
    protected JPanel buildForm() {
        return new UiKit.FormBuilder()
                .add("ID:", lblId)
                .add("Nombre:", txtName)
                .add("Proveedor:", txtSupplier)
                .add("Precio unitario (USD):", txtUnitCost)
                .add("Stock inicial:", spnStock)
                .add("Stock mínimo:", spnMinimum)
                .build();
    }

    @Override
    protected JPanel extraPanel() {
        movementCard = new JPanel(new BorderLayout(0, 6));
        movementCard.setOpaque(false);
        movementCard.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, Theme.BORDER));
        JPanel form = new UiKit.FormBuilder()
                .addFull(UiKit.sectionTitle("Control de existencias"))
                .add("Movimiento:", cmbMovement)
                .add("Cantidad:", spnMovement)
                .add("Motivo:", txtReason)
                .addFull(btnMovement)
                .build();
        movementCard.add(form, BorderLayout.CENTER);
        return movementCard;
    }

    /** Called by the menu "Control de existencias": focuses the movement section. */
    public void focusStockControl() {
        txtReason.requestFocusInWindow();
        movementCard.scrollRectToVisible(movementCard.getBounds());
    }

    @Override
    protected void fillForm(Part part) {
        lblId.setText(ReportGenerator.partCode(part));
        txtName.setText(part.getName());
        txtSupplier.setText(part.getSupplier());
        txtUnitCost.setText(part.getUnitPrice().toPlainString());
        spnStock.setValue(part.getStockQuantity());
        spnStock.setEnabled(false);
        spnStock.setToolTipText("El stock de un repuesto existente cambia con \"Registrar movimiento\".");
        spnMinimum.setValue(part.getMinimumStock());
    }

    @Override
    protected void clearFields() {
        lblId.setText("(automático)");
        txtName.setText("");
        txtSupplier.setText("");
        txtUnitCost.setText("");
        spnStock.setValue(0);
        spnStock.setEnabled(true);
        spnMinimum.setValue(Part.DEFAULT_MINIMUM_STOCK);
        txtReason.setText("");
    }

    @Override
    protected void updateButtons() {
        super.updateButtons();
        btnMovement.setEnabled(getSelectedKey() != null && context.can(Permission.MANAGE_INVENTORY));
    }

    @Override
    protected Callable<Part> createAction() {
        String name = txtName.getText();
        String supplier = txtSupplier.getText();
        String cost = txtUnitCost.getText();
        int stock = (Integer) spnStock.getValue();
        int minimum = (Integer) spnMinimum.getValue();
        CostCalculator.parseAmount(cost, "El precio unitario");
        return () -> controller.create(name, stock, cost, supplier, minimum);
    }

    @Override
    protected Callable<Part> updateAction(Object key) {
        String name = txtName.getText();
        String supplier = txtSupplier.getText();
        String cost = txtUnitCost.getText();
        int minimum = (Integer) spnMinimum.getValue();
        CostCalculator.parseAmount(cost, "El precio unitario");
        return () -> controller.update((Integer) key, name, cost, supplier, minimum);
    }

    @Override
    protected Callable<Void> deleteAction(Object key) {
        return () -> {
            controller.delete((Integer) key);
            return null;
        };
    }

    private void registerMovement() {
        Object key = getSelectedKey();
        if (key == null) {
            warn("Seleccione un repuesto de la tabla.");
            return;
        }
        int quantity = (Integer) spnMovement.getValue();
        int signed = cmbMovement.getSelectedIndex() == 0 ? quantity : -quantity;
        String reason = txtReason.getText();
        runTask("Registrando movimiento de inventario...", () -> controller.adjustStock((Integer) key, signed, reason),
                part -> {
                    txtReason.setText("");
                    context.fireDataChanged();
                    refreshData();
                    selectKey(key);
                    info("Movimiento registrado. Stock actual de " + part.getName() + ": " + part.getStockQuantity()
                            + (part.needsRestock() ? "\nAtención: el repuesto está bajo el stock mínimo." : ""));
                });
    }

    @Override
    protected String describe(Part part) {
        return ReportGenerator.partCode(part) + " (" + part.getName() + ")";
    }

    @Override
    protected boolean canCreate() {
        return context.can(Permission.MANAGE_INVENTORY);
    }

    @Override
    protected boolean canUpdate() {
        return context.can(Permission.MANAGE_INVENTORY);
    }

    @Override
    protected boolean canDelete() {
        return context.can(Permission.DELETE_RECORDS);
    }
}
