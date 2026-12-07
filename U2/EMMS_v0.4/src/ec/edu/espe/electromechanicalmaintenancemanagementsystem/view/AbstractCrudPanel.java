package ec.edu.espe.electromechanicalmaintenancemanagementsystem.view;

import ec.edu.espe.electromechanicalmaintenancemanagementsystem.controller.AppContext;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.regex.Pattern;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.RowFilter;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;

/**
 * TEMPLATE METHOD for the CRUD screens: the layout (search bar, filter, table, form and
 * action buttons) and the flow of Create, Read All, Find, Update and Delete are written once;
 * each module only says which columns, fields and controller methods it uses.
 *
 * @param <T> type of the records shown in the table
 */
public abstract class AbstractCrudPanel<T> extends ModulePanel {
    protected DefaultTableModel model;
    protected JTable table;
    protected final JTextField txtSearch = UiKit.textField(18);
    protected JComboBox<String> cmbFilter;
    protected final JButton btnNew = UiKit.button("Nuevo", UiKit.Kind.NEW);
    protected final JButton btnSave = UiKit.button("Guardar", UiKit.Kind.SAVE);
    protected final JButton btnUpdate = UiKit.button("Actualizar", UiKit.Kind.UPDATE);
    protected final JButton btnDelete = UiKit.button("Eliminar", UiKit.Kind.DELETE);
    protected final JButton btnClear = UiKit.button("Limpiar", UiKit.Kind.NEUTRAL);
    protected final JButton btnSearch = UiKit.button("Buscar", UiKit.Kind.SEARCH);
    protected final JButton btnShowAll = UiKit.button("Mostrar todos", UiKit.Kind.NEUTRAL);
    protected final JButton btnRefresh = UiKit.button("Refrescar", UiKit.Kind.PRIMARY);
    protected final JLabel lblMode = new JLabel();
    private Object selectedKey;
    private boolean searching;

    protected AbstractCrudPanel(AppContext context, String title, String description) {
        super(context, title, description);
    }

    // ---------------------------------------------------------------- hooks of each module

    protected abstract String[] columns();

    protected abstract Object[] toRow(T item);

    protected abstract Object keyOf(T item);

    protected abstract T findByKey(Object key);

    /** READ ALL. */
    protected abstract List<T> loadAll();

    /** FIND by ID, name or other attributes. */
    protected abstract List<T> search(String term);

    protected abstract String formTitle();

    protected abstract JPanel buildForm();

    protected abstract void fillForm(T item);

    protected abstract void clearFields();

    /** Reads the form on the EDT and returns the CREATE operation to run in the background. */
    protected abstract Callable<T> createAction();

    /** Reads the form on the EDT and returns the UPDATE operation to run in the background. */
    protected abstract Callable<T> updateAction(Object key);

    /** Returns the DELETE operation to run in the background. */
    protected abstract Callable<Void> deleteAction(Object key);

    protected abstract String describe(T item);

    protected boolean canCreate() {
        return true;
    }

    protected boolean canUpdate() {
        return true;
    }

    protected boolean canDelete() {
        return true;
    }

    /** Options of the filter combo (first = all) or null for no filter. */
    protected String[] filterOptions() {
        return null;
    }

    /** Model column compared with the selected filter option. */
    protected int filterColumn() {
        return -1;
    }

    protected void configureTable(JTable table) {
    }

    /** Extra components added under the form buttons (for example stock movements). */
    protected JPanel extraPanel() {
        return null;
    }

    protected void onSelectionChanged(T item) {
    }

    // ---------------------------------------------------------------- construction

    /** Must be called at the end of the constructor of the subclass. */
    protected final void buildLayout() {
        model = UiKit.readOnlyModel(columns());
        table = UiKit.table(model);
        configureTable(table);
        table.getSelectionModel().addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting()) {
                selectionChanged();
            }
        });

        JPanel toolbar = new JPanel(new BorderLayout());
        toolbar.setOpaque(false);
        JPanel left = UiKit.buttonRow(UiKit.label("Buscar:"), txtSearch, btnSearch, btnShowAll);
        String[] options = filterOptions();
        if (options != null) {
            cmbFilter = new JComboBox<>(options);
            cmbFilter.setFont(Theme.FONT_UI);
            cmbFilter.addActionListener(event -> applyFilter());
            left.add(UiKit.label("  Filtro:"));
            left.add(cmbFilter);
        }
        toolbar.add(left, BorderLayout.WEST);
        toolbar.add(UiKit.buttonRow(btnRefresh), BorderLayout.EAST);

        JPanel tableCard = UiKit.card();
        tableCard.add(toolbar, BorderLayout.NORTH);
        tableCard.add(UiKit.scroll(table), BorderLayout.CENTER);

        JPanel formCard = UiKit.card();
        JPanel formHeader = new JPanel(new GridLayout(2, 1));
        formHeader.setOpaque(false);
        formHeader.add(UiKit.sectionTitle(formTitle()));
        lblMode.setFont(Theme.FONT_SMALL);
        lblMode.setForeground(Theme.TEXT_MUTED);
        formHeader.add(lblMode);
        formCard.add(formHeader, BorderLayout.NORTH);
        JPanel stack = new JPanel(new BorderLayout(0, 10));
        stack.setOpaque(false);
        stack.add(buildForm(), BorderLayout.NORTH);
        JPanel buttons = new JPanel(new GridLayout(0, 3, 6, 6));
        buttons.setOpaque(false);
        buttons.add(btnNew);
        buttons.add(btnSave);
        buttons.add(btnUpdate);
        buttons.add(btnDelete);
        buttons.add(btnClear);
        JPanel south = new JPanel(new BorderLayout(0, 10));
        south.setOpaque(false);
        south.add(buttons, BorderLayout.NORTH);
        JPanel extra = extraPanel();
        if (extra != null) {
            south.add(extra, BorderLayout.CENTER);
        }
        JPanel below = new JPanel(new BorderLayout());
        below.setOpaque(false);
        below.add(south, BorderLayout.NORTH);
        stack.add(below, BorderLayout.CENTER);
        formCard.add(stack, BorderLayout.CENTER);
        JScrollPane formScroll = ScrollablePanel.wrap(formCard);
        formScroll.setPreferredSize(new Dimension(380, 10));

        JPanel body = new JPanel(new BorderLayout(12, 0));
        body.setOpaque(false);
        body.add(tableCard, BorderLayout.CENTER);
        body.add(formScroll, BorderLayout.EAST);
        setContent(body);

        btnNew.addActionListener(event -> startNew());
        btnClear.addActionListener(event -> startNew());
        btnSave.addActionListener(event -> create());
        btnUpdate.addActionListener(event -> update());
        btnDelete.addActionListener(event -> delete());
        btnSearch.addActionListener(event -> find());
        txtSearch.addActionListener(event -> find());
        btnShowAll.addActionListener(event -> showAll());
        btnRefresh.addActionListener(event -> reloadFromDatabase());
        btnNew.setToolTipText("Preparar el formulario para un nuevo registro");
        btnSave.setToolTipText("Registrar un nuevo " + formTitle().toLowerCase());
        btnUpdate.setToolTipText("Guardar los cambios del registro seleccionado");
        btnDelete.setToolTipText("Eliminar el registro seleccionado");
        btnRefresh.setToolTipText("Volver a leer los datos desde MongoDB Atlas");
        startNew();
    }

    // ---------------------------------------------------------------- CRUD flow

    @Override
    public void refreshData() {
        if (model == null) {
            return;
        }
        Object keep = selectedKey;
        String term = txtSearch.getText().trim();
        fillTable(searching && !term.isEmpty() ? search(term) : loadAll());
        selectKey(keep);
    }

    protected void fillTable(List<T> items) {
        model.setRowCount(0);
        for (T item : items) {
            model.addRow(toRow(item));
        }
        applyFilter();
    }

    private void applyFilter() {
        @SuppressWarnings("unchecked")
        TableRowSorter<DefaultTableModel> sorter = (TableRowSorter<DefaultTableModel>) table.getRowSorter();
        if (cmbFilter == null || cmbFilter.getSelectedIndex() <= 0 || filterColumn() < 0) {
            sorter.setRowFilter(null);
        } else {
            String value = String.valueOf(cmbFilter.getSelectedItem());
            sorter.setRowFilter(RowFilter.regexFilter("^" + Pattern.quote(value) + "$", filterColumn()));
        }
        setRecordCount(table.getRowCount());
    }

    /** Selects a filter option by its text (used by menus such as "Alertas de stock"). */
    public void selectFilter(String option) {
        if (cmbFilter != null) {
            cmbFilter.setSelectedItem(option);
        }
    }

    private void find() {
        String term = txtSearch.getText().trim();
        searching = !term.isEmpty();
        List<T> results = searching ? search(term) : loadAll();
        fillTable(results);
        if (results.isEmpty()) {
            warn("No se encontraron registros que coincidan con \"" + term + "\".");
        }
    }

    private void showAll() {
        txtSearch.setText("");
        searching = false;
        if (cmbFilter != null) {
            cmbFilter.setSelectedIndex(0);
        }
        fillTable(loadAll());
    }

    private void reloadFromDatabase() {
        runTask("Leyendo datos desde MongoDB Atlas...", () -> {
            context.reload();
            return null;
        }, ignored -> {
            context.fireDataChanged();
            refreshData();
        });
    }

    protected void startNew() {
        table.clearSelection();
        selectedKey = null;
        clearFields();
        lblMode.setText("Nuevo registro (el ID se genera automáticamente)");
        updateButtons();
    }

    private void create() {
        Callable<T> action;
        try {
            action = createAction();
        } catch (IllegalArgumentException exception) {
            BackgroundTask.showError(this, exception);
            return;
        }
        runTask("Guardando en MongoDB Atlas...", action, created -> {
            context.fireDataChanged();
            refreshData();
            selectKey(keyOf(created));
            info("Registro creado correctamente: " + describe(created) + ".");
        });
    }

    private void update() {
        if (selectedKey == null) {
            warn("Seleccione un registro de la tabla.");
            return;
        }
        Callable<T> action;
        try {
            action = updateAction(selectedKey);
        } catch (IllegalArgumentException exception) {
            BackgroundTask.showError(this, exception);
            return;
        }
        Object key = selectedKey;
        runTask("Actualizando en MongoDB Atlas...", action, updated -> {
            context.fireDataChanged();
            refreshData();
            selectKey(key);
            info("Registro actualizado correctamente: " + describe(updated) + ".");
        });
    }

    private void delete() {
        if (selectedKey == null) {
            warn("Seleccione un registro de la tabla.");
            return;
        }
        T item = findByKey(selectedKey);
        String name = item == null ? String.valueOf(selectedKey) : describe(item);
        if (!confirm("¿Desea eliminar " + name + "?\nEsta acción no se puede deshacer.", "Confirmar eliminación")) {
            return;
        }
        Object key = selectedKey;
        runTask("Eliminando en MongoDB Atlas...", deleteAction(key), ignored -> {
            startNew();
            context.fireDataChanged();
            refreshData();
            info("Registro eliminado: " + name + ".");
        });
    }

    private void selectionChanged() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) {
            selectedKey = null;
            updateButtons();
            onSelectionChanged(null);
            return;
        }
        selectedKey = model.getValueAt(table.convertRowIndexToModel(viewRow), 0);
        T item = findByKey(selectedKey);
        if (item != null) {
            fillForm(item);
            lblMode.setText("Editando: " + describe(item));
        }
        updateButtons();
        onSelectionChanged(item);
    }

    protected Object getSelectedKey() {
        return selectedKey;
    }

    protected void selectKey(Object key) {
        if (key == null) {
            return;
        }
        for (int row = 0; row < model.getRowCount(); row++) {
            if (key.equals(model.getValueAt(row, 0))) {
                int viewRow = table.convertRowIndexToView(row);
                if (viewRow >= 0) {
                    table.setRowSelectionInterval(viewRow, viewRow);
                    table.scrollRectToVisible(table.getCellRect(viewRow, 0, true));
                }
                return;
            }
        }
    }

    /** Edit and delete buttons are only enabled with a selected row and the right permission. */
    protected void updateButtons() {
        boolean selected = selectedKey != null;
        btnNew.setEnabled(canCreate());
        btnSave.setEnabled(canCreate() && !selected);
        btnUpdate.setEnabled(canUpdate() && selected);
        btnDelete.setEnabled(canDelete() && selected);
    }
}
