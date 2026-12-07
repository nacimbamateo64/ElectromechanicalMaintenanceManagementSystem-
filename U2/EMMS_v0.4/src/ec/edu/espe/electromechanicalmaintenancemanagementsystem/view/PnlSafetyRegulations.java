package ec.edu.espe.electromechanicalmaintenancemanagementsystem.view;

import ec.edu.espe.electromechanicalmaintenancemanagementsystem.controller.*;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.*;
import java.awt.BorderLayout;
import java.util.List;
import java.util.concurrent.Callable;
import javax.swing.*;

/** Safety regulations that technicians must apply in the maintenance tasks. */
public class PnlSafetyRegulations extends AbstractCrudPanel<SafetyRegulation> {
    private final SafetyRegulationController controller;
    private final JLabel lblId = UiKit.label("(automático)");
    private final JTextField txtTitle = UiKit.textField(18);
    private final JTextArea txtDescription = new JTextArea(4, 18);
    private final JComboBox<ComboItem> cmbRisk = new JComboBox<>();

    public PnlSafetyRegulations(AppContext context) {
        super(context, "Normas de seguridad", "Procedimientos obligatorios antes y durante el mantenimiento.");
        this.controller = new SafetyRegulationController(context);
        for (String risk : SafetyRegulationController.RISK_LEVELS) {
            cmbRisk.addItem(new ComboItem(0, risk, SafetyRegulationController.describeRisk(risk)));
        }
        txtDescription.setLineWrap(true);
        txtDescription.setWrapStyleWord(true);
        txtDescription.setFont(Theme.FONT_UI);
        buildLayout();
    }

    @Override
    protected String[] columns() {
        return new String[]{"ID", "Título", "Descripción", "Riesgo"};
    }

    @Override
    protected Object[] toRow(SafetyRegulation regulation) {
        return new Object[]{regulation.getRegulationId(), regulation.getTitle(), regulation.getDescription(),
            SafetyRegulationController.describeRisk(regulation.getRiskLevel())};
    }

    @Override
    protected void configureTable(JTable table) {
        UiKit.setWidths(table, 50, 200, 420, 90);
        UiKit.statusColumn(table, 3);
    }

    @Override
    protected String[] filterOptions() {
        return new String[]{"Todos", "Alto", "Medio", "Bajo"};
    }

    @Override
    protected int filterColumn() {
        return 3;
    }

    @Override
    protected Object keyOf(SafetyRegulation regulation) {
        return regulation.getRegulationId();
    }

    @Override
    protected SafetyRegulation findByKey(Object key) {
        return context.getState().findRegulation((Integer) key);
    }

    @Override
    protected List<SafetyRegulation> loadAll() {
        return controller.getAll();
    }

    @Override
    protected List<SafetyRegulation> search(String term) {
        List<SafetyRegulation> result = new java.util.ArrayList<>();
        for (SafetyRegulation regulation : controller.getAll()) {
            if (Searchable.containsIgnoreCase(regulation.getTitle(), term)
                    || Searchable.containsIgnoreCase(regulation.getDescription(), term)
                    || String.valueOf(regulation.getRegulationId()).equals(term)) {
                result.add(regulation);
            }
        }
        return result;
    }

    @Override
    protected String formTitle() {
        return "Datos de la norma";
    }

    @Override
    protected JPanel buildForm() {
        JScrollPane description = new JScrollPane(txtDescription);
        description.setBorder(BorderFactory.createLineBorder(Theme.BORDER));
        return new UiKit.FormBuilder()
                .add("ID:", lblId)
                .add("Título:", txtTitle)
                .add("Descripción:", description)
                .add("Nivel de riesgo:", cmbRisk)
                .build();
    }

    @Override
    protected void fillForm(SafetyRegulation regulation) {
        lblId.setText(String.valueOf(regulation.getRegulationId()));
        txtTitle.setText(regulation.getTitle());
        txtDescription.setText(regulation.getDescription());
        ComboItem.selectCode(cmbRisk, regulation.getRiskLevel());
    }

    @Override
    protected void clearFields() {
        lblId.setText("(automático)");
        txtTitle.setText("");
        txtDescription.setText("");
        cmbRisk.setSelectedIndex(1);
    }

    @Override
    protected Callable<SafetyRegulation> createAction() {
        String title = txtTitle.getText();
        String description = txtDescription.getText();
        String risk = ComboItem.selectedCode(cmbRisk);
        return () -> controller.create(title, description, risk);
    }

    @Override
    protected Callable<SafetyRegulation> updateAction(Object key) {
        String title = txtTitle.getText();
        String description = txtDescription.getText();
        String risk = ComboItem.selectedCode(cmbRisk);
        return () -> controller.update((Integer) key, title, description, risk);
    }

    @Override
    protected Callable<Void> deleteAction(Object key) {
        return () -> {
            controller.delete((Integer) key);
            return null;
        };
    }

    @Override
    protected String describe(SafetyRegulation regulation) {
        return "norma #" + regulation.getRegulationId() + " (" + regulation.getTitle() + ")";
    }

    @Override
    protected boolean canCreate() {
        return context.can(Permission.MANAGE_SAFETY);
    }

    @Override
    protected boolean canUpdate() {
        return context.can(Permission.MANAGE_SAFETY);
    }

    @Override
    protected boolean canDelete() {
        return context.can(Permission.DELETE_RECORDS);
    }
}
