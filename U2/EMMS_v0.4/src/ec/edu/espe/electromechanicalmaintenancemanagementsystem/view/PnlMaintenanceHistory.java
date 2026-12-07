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

/** Read-only maintenance history: every completed order leaves a record here. */
public class PnlMaintenanceHistory extends ModulePanel {
    private final HistoryController controller;
    private final DefaultTableModel model = UiKit.readOnlyModel("ID", "Fecha", "Equipo", "Tipo", "Técnico", "Orden", "Detalle");
    private final JTable table = UiKit.table(model);
    private final JTextField txtSearch = UiKit.textField(20);
    private final JComboBox<String> cmbType = new JComboBox<>(new String[]{"Todos", "Preventivo", "Correctivo",
        "Diagnóstico", "Emergencia", "Preventive", "Corrective"});
    private final JTextArea txtDetail = new JTextArea(4, 40);

    public PnlMaintenanceHistory(AppContext context) {
        super(context, "Historial de mantenimiento", "Registro histórico de solo lectura. Las órdenes cerradas conservan su historial.");
        this.controller = new HistoryController(context);
        UiKit.setWidths(table, 45, 90, 170, 110, 140, 60, 420);
        txtDetail.setEditable(false);
        txtDetail.setLineWrap(true);
        txtDetail.setWrapStyleWord(true);
        txtDetail.setFont(Theme.FONT_UI);
        JButton btnClear = UiKit.button("Limpiar filtros", UiKit.Kind.NEUTRAL);
        JPanel toolbar = UiKit.buttonRow(UiKit.label("Buscar:"), txtSearch, UiKit.label("  Tipo:"), cmbType, btnClear);
        JPanel card = UiKit.card();
        card.add(toolbar, BorderLayout.NORTH);
        card.add(UiKit.scroll(table), BorderLayout.CENTER);
        JScrollPane detail = new JScrollPane(txtDetail);
        detail.setBorder(BorderFactory.createTitledBorder(BorderFactory.createLineBorder(Theme.BORDER), "Detalle del registro"));
        card.add(detail, BorderLayout.SOUTH);
        setContent(card);
        txtSearch.addActionListener(event -> applyFilters());
        txtSearch.getDocument().addDocumentListener(SimpleDocumentListener.of(this::applyFilters));
        cmbType.addActionListener(event -> applyFilters());
        btnClear.addActionListener(event -> {
            txtSearch.setText("");
            cmbType.setSelectedIndex(0);
        });
        table.getSelectionModel().addListSelectionListener(event -> {
            int row = table.getSelectedRow();
            txtDetail.setText(row < 0 ? "" : String.valueOf(model.getValueAt(table.convertRowIndexToModel(row), 6)));
        });
    }

    @Override
    public void refreshData() {
        model.setRowCount(0);
        for (MaintenanceHistory history : controller.getAll()) {
            model.addRow(new Object[]{history.getHistoryId(), history.getMaintenanceDate(), controller.equipmentNameOf(history),
                history.getMaintenanceType(), controller.technicianNameOf(history),
                history.getWorkOrderId() > 0 ? "#" + history.getWorkOrderId() : "-", history.getDescription()});
        }
        applyFilters();
    }

    private void applyFilters() {
        @SuppressWarnings("unchecked")
        TableRowSorter<DefaultTableModel> sorter = (TableRowSorter<DefaultTableModel>) table.getRowSorter();
        List<RowFilter<Object, Object>> filters = new java.util.ArrayList<>();
        if (!txtSearch.getText().isBlank()) {
            filters.add(RowFilter.regexFilter("(?i)" + Pattern.quote(txtSearch.getText().trim())));
        }
        if (cmbType.getSelectedIndex() > 0) {
            filters.add(RowFilter.regexFilter("(?i)^" + Pattern.quote(String.valueOf(cmbType.getSelectedItem())) + "$", 3));
        }
        sorter.setRowFilter(filters.isEmpty() ? null : RowFilter.andFilter(filters));
        setRecordCount(table.getRowCount());
    }
}
