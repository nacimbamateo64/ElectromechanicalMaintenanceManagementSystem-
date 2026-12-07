package ec.edu.espe.electromechanicalmaintenancemanagementsystem.view;

import ec.edu.espe.electromechanicalmaintenancemanagementsystem.controller.AppContext;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.controller.BillingController;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.controller.WorkOrderController;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.BillingDocument;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.BillingService;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.Client;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.CostSummary;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.PartUsage;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.Permission;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.ReportDocument;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.ReportGenerator;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.Searchable;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.WorkOrder;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.WorkOrderStatus;
import java.awt.BorderLayout;
import java.awt.GridLayout;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;

/**
 * Billing: quotes (proformas) and academic vouchers of the work orders, with history,
 * PDF export, preview and printing. Not an electronic invoice authorised by the SRI.
 */
public class PnlBilling extends ModulePanel {
    private static final String TYPE_VOUCHER = "Comprobante académico";
    private static final String TYPE_QUOTE = "Cotización (proforma)";

    private final BillingController controller;
    private final WorkOrderController orders;
    private final JTabbedPane tabs = new JTabbedPane();

    // generation
    private final DefaultTableModel ordersModel = UiKit.readOnlyModel("Orden", "Cliente", "Estado", "Total", "Comprobante");
    private final JTable tblOrders = UiKit.table(ordersModel);
    private final JComboBox<String> cmbOrderFilter = new JComboBox<>(new String[]{"Completadas sin comprobante",
        "Órdenes abiertas", "Todas"});
    private final JComboBox<String> cmbType = new JComboBox<>(new String[]{TYPE_VOUCHER, TYPE_QUOTE});
    private final JComboBox<String> cmbPayment = new JComboBox<>(BillingService.PAYMENT_METHODS);
    private final JLabel lblNumber = UiKit.label("-");
    private final JLabel lblClient = UiKit.label("-");
    private final JLabel lblContact = UiKit.label("-");
    private final JLabel lblAddress = UiKit.label("-");
    private final JLabel lblEquipment = UiKit.label("-");
    private final DefaultTableModel linesModel = UiKit.readOnlyModel("Descripción", "Cantidad", "Precio unitario", "Total");
    private final JTable tblLines = UiKit.table(linesModel);
    private final JLabel lblSubtotal = UiKit.label("$0.00");
    private final JLabel lblDiscount = UiKit.label("$0.00");
    private final JLabel lblBase = UiKit.label("$0.00");
    private final JLabel lblTax = UiKit.label("$0.00");
    private final JLabel lblTotal = new JLabel("$0.00");
    private final JButton btnGenerate = UiKit.button("Generar documento", UiKit.Kind.SAVE);

    // history
    private final DefaultTableModel historyModel = UiKit.readOnlyModel("ID", "Número", "Tipo", "Fecha", "Cliente", "Orden",
            "Forma de pago", "Total", "Emitido por");
    private final JTable tblHistory = UiKit.table(historyModel);
    private final JTextField txtSearch = UiKit.textField(16);
    private final JComboBox<String> cmbHistoryType = new JComboBox<>(new String[]{"Todos", TYPE_VOUCHER, TYPE_QUOTE});
    private final JButton btnPreview = UiKit.button("Vista previa", UiKit.Kind.PRIMARY);
    private final JButton btnPrint = UiKit.button("Imprimir", UiKit.Kind.EXPORT);
    private final JButton btnPdf = UiKit.button("Exportar PDF", UiKit.Kind.SAVE);

    public PnlBilling(AppContext context) {
        super(context, "Facturación y comprobantes", "Cotizaciones y comprobantes académicos (proforma). No constituyen factura electrónica del SRI.");
        this.controller = new BillingController(context);
        this.orders = new WorkOrderController(context);
        lblTotal.setFont(Theme.FONT_MODULE_TITLE);
        lblTotal.setForeground(Theme.NAVY);
        tabs.setFont(Theme.FONT_UI_BOLD);
        tabs.addTab("Generar documento", buildGenerateTab());
        tabs.addTab("Historial de comprobantes", buildHistoryTab());
        setContent(tabs);
        wire();
    }

    private JPanel buildGenerateTab() {
        UiKit.setWidths(tblOrders, 50, 190, 95, 80, 100);
        UiKit.statusColumn(tblOrders, 2);
        UiKit.alignRight(tblOrders, 3);
        JPanel left = UiKit.card();
        left.add(UiKit.buttonRow(UiKit.label("Mostrar:"), cmbOrderFilter), BorderLayout.NORTH);
        left.add(UiKit.scroll(tblOrders), BorderLayout.CENTER);

        UiKit.setWidths(tblLines, 250, 70, 100, 90);
        UiKit.alignRight(tblLines, 2, 3);
        JPanel data = new JPanel(new GridLayout(1, 2, 12, 0));
        data.setOpaque(false);
        data.add(new UiKit.FormBuilder().addFull(UiKit.sectionTitle("Datos del cliente")).add("Nombre:", lblClient)
                .add("Teléfono:", lblContact).add("Dirección:", lblAddress).build());
        data.add(new UiKit.FormBuilder().addFull(UiKit.sectionTitle("Documento")).add("Tipo:", cmbType)
                .add("Número:", lblNumber).add("Forma de pago:", cmbPayment).add("Equipo:", lblEquipment).build());
        JScrollPane lines = UiKit.scroll(tblLines);
        lines.setPreferredSize(new java.awt.Dimension(300, 150));
        JPanel totals = new UiKit.FormBuilder().add("Subtotal:", lblSubtotal).add("Descuento:", lblDiscount)
                .add("Base imponible:", lblBase).add("Impuesto:", lblTax).add("TOTAL:", lblTotal).build();
        JPanel bottom = new JPanel(new BorderLayout());
        bottom.setOpaque(false);
        bottom.add(totals, BorderLayout.EAST);
        bottom.add(UiKit.buttonRow(btnGenerate), BorderLayout.WEST);
        JPanel right = UiKit.card();
        right.add(data, BorderLayout.NORTH);
        right.add(lines, BorderLayout.CENTER);
        right.add(bottom, BorderLayout.SOUTH);

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, left, right);
        split.setResizeWeight(0.45);
        split.setDividerSize(8);
        split.setBorder(BorderFactory.createEmptyBorder());
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(Theme.BACKGROUND);
        panel.setBorder(BorderFactory.createEmptyBorder(8, 0, 0, 0));
        panel.add(split, BorderLayout.CENTER);
        return panel;
    }

    private JPanel buildHistoryTab() {
        UiKit.setWidths(tblHistory, 40, 100, 160, 85, 170, 55, 110, 85, 130);
        UiKit.statusColumn(tblHistory, 2);
        UiKit.alignRight(tblHistory, 7);
        JPanel card = UiKit.card();
        card.add(UiKit.buttonRow(UiKit.label("Buscar:"), txtSearch, UiKit.label("  Tipo:"), cmbHistoryType,
                btnPreview, btnPrint, btnPdf), BorderLayout.NORTH);
        card.add(UiKit.scroll(tblHistory), BorderLayout.CENTER);
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(Theme.BACKGROUND);
        panel.setBorder(BorderFactory.createEmptyBorder(8, 0, 0, 0));
        panel.add(card, BorderLayout.CENTER);
        return panel;
    }

    private void wire() {
        cmbOrderFilter.addActionListener(event -> fillOrders());
        cmbType.addActionListener(event -> showSelectedOrder());
        tblOrders.getSelectionModel().addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting()) {
                showSelectedOrder();
            }
        });
        btnGenerate.addActionListener(event -> generate());
        txtSearch.getDocument().addDocumentListener(SimpleDocumentListener.of(this::fillHistory));
        cmbHistoryType.addActionListener(event -> fillHistory());
        tblHistory.getSelectionModel().addListSelectionListener(event -> updateHistoryButtons());
        btnPreview.addActionListener(event -> withSelectedDocument("preview"));
        btnPrint.addActionListener(event -> withSelectedDocument("print"));
        btnPdf.addActionListener(event -> withSelectedDocument("pdf"));
    }

    /** "quotes", "vouchers" or "history" (chosen from the Billing menu). */
    public void showMode(String mode) {
        switch (mode) {
            case "quotes":
                tabs.setSelectedIndex(0);
                cmbType.setSelectedItem(TYPE_QUOTE);
                cmbOrderFilter.setSelectedItem("Órdenes abiertas");
                break;
            case "history":
                tabs.setSelectedIndex(1);
                break;
            default:
                tabs.setSelectedIndex(0);
                cmbType.setSelectedItem(TYPE_VOUCHER);
                cmbOrderFilter.setSelectedItem("Completadas sin comprobante");
                break;
        }
    }

    @Override
    public void refreshData() {
        fillOrders();
        fillHistory();
    }

    private void fillOrders() {
        Object selected = selectedOrderId();
        ordersModel.setRowCount(0);
        String filter = (String) cmbOrderFilter.getSelectedItem();
        for (WorkOrder order : controller.getBillableOrders()) {
            boolean completed = order.getStatusType() == WorkOrderStatus.COMPLETED;
            if ("Completadas sin comprobante".equals(filter) && (!completed || order.hasVoucher())
                    || "Órdenes abiertas".equals(filter) && !order.canBeModified()) {
                continue;
            }
            ordersModel.addRow(new Object[]{order.getWorkOrderId(), controller.clientNameOf(order),
                order.getStatusType().getLabel(),
                ReportGenerator.money(order.calculateBillableTotal()), order.hasVoucher() ? order.getVoucherNumber() : "-"});
        }
        setRecordCount(ordersModel.getRowCount());
        if (selected == null && ordersModel.getRowCount() > 0) {
            selected = ordersModel.getValueAt(tblOrders.convertRowIndexToModel(0), 0);
        }
        if (selected != null) {
            for (int row = 0; row < ordersModel.getRowCount(); row++) {
                if (selected.equals(ordersModel.getValueAt(row, 0))) {
                    int view = tblOrders.convertRowIndexToView(row);
                    tblOrders.setRowSelectionInterval(view, view);
                }
            }
        }
        showSelectedOrder();
    }

    private Integer selectedOrderId() {
        int row = tblOrders.getSelectedRow();
        return row < 0 ? null : (Integer) ordersModel.getValueAt(tblOrders.convertRowIndexToModel(row), 0);
    }

    /** Loads client data, service, parts and totals of the selected order automatically. */
    private void showSelectedOrder() {
        Integer orderId = selectedOrderId();
        linesModel.setRowCount(0);
        boolean voucher = TYPE_VOUCHER.equals(cmbType.getSelectedItem());
        cmbPayment.setEnabled(voucher);
        lblNumber.setText(new BillingService(context.getState()).nextNumber(voucher ? BillingDocument.TYPE_VOUCHER
                : BillingDocument.TYPE_QUOTE) + " (se asigna al generar)");
        if (orderId == null) {
            for (JLabel label : new JLabel[]{lblClient, lblContact, lblAddress, lblEquipment}) {
                label.setText("-");
            }
            setTotals(null);
            btnGenerate.setEnabled(false);
            return;
        }
        WorkOrder order = context.getState().findOrder(orderId);
        Client client = context.getState().findClient(order.getClientId());
        lblClient.setText(client == null ? "-" : client.getName());
        lblContact.setText(client == null ? "-" : client.getContactInfo());
        lblAddress.setText(client == null ? "-" : client.getAddress());
        lblEquipment.setText(orders.equipmentName(order.getEquipmentId()));
        linesModel.addRow(new Object[]{"Servicio: " + order.getServiceName(), 1, ReportGenerator.money(order.calculatePrice()),
            ReportGenerator.money(order.calculatePrice())});
        if (order.getAdditionalLabor().signum() > 0) {
            linesModel.addRow(new Object[]{"Mano de obra adicional", 1, ReportGenerator.money(order.getAdditionalLabor()),
                ReportGenerator.money(order.getAdditionalLabor())});
        }
        for (PartUsage usage : order.getPartUsages()) {
            linesModel.addRow(new Object[]{"Repuesto: " + usage.getPartName(), usage.getQuantity(),
                ReportGenerator.money(usage.getUnitPrice()), ReportGenerator.money(usage.calculatePrice())});
        }
        setTotals(order.calculateCostSummary());
        boolean allowed = voucher ? context.can(Permission.GENERATE_VOUCHERS) : context.can(Permission.CREATE_QUOTES);
        btnGenerate.setEnabled(allowed);
        btnGenerate.setText(voucher ? "Generar comprobante" : "Generar cotización");
    }

    private void setTotals(CostSummary summary) {
        if (summary == null) {
            for (JLabel label : new JLabel[]{lblSubtotal, lblDiscount, lblBase, lblTax, lblTotal}) {
                label.setText("$0.00");
            }
            return;
        }
        lblSubtotal.setText(ReportGenerator.money(summary.getSubtotal()));
        lblDiscount.setText("-" + ReportGenerator.money(summary.getDiscount()));
        lblBase.setText(ReportGenerator.money(summary.getTaxableBase()));
        lblTax.setText(ReportGenerator.money(summary.getTax()) + " (" + summary.getTaxRate().stripTrailingZeros().toPlainString() + " %)");
        lblTotal.setText(ReportGenerator.money(summary.getTotal()));
    }

    private void generate() {
        Integer orderId = selectedOrderId();
        if (orderId == null) {
            warn("Seleccione una orden de trabajo.");
            return;
        }
        boolean voucher = TYPE_VOUCHER.equals(cmbType.getSelectedItem());
        String payment = (String) cmbPayment.getSelectedItem();
        if (voucher && !confirm("¿Generar el comprobante de la orden #" + orderId + " con forma de pago " + payment
                + "?\nSolo se permite un comprobante por orden.", "Generar comprobante")) {
            return;
        }
        runTask("Guardando documento en MongoDB Atlas...", () -> voucher ? controller.issueVoucher(orderId, payment)
                : controller.createQuote(orderId), document -> {
                    context.fireDataChanged();
                    refreshData();
                    tabs.setSelectedIndex(1);
                    selectHistory(document.getDocumentId());
                    if (confirm(document.describeType() + " " + document.getNumber() + " generado y guardado.\n"
                            + "Total: " + ReportGenerator.money(document.getTotal()) + "\n\n¿Desea exportarlo a PDF ahora?",
                            "Documento generado")) {
                        DocumentOutput.exportPdf(this, controller.toPrintable(document), document.getNumber(), null);
                    }
                });
    }

    private void fillHistory() {
        historyModel.setRowCount(0);
        String term = txtSearch.getText().trim();
        String type = (String) cmbHistoryType.getSelectedItem();
        for (BillingDocument document : controller.getDocuments()) {
            if (!"Todos".equals(type) && !type.equals(document.describeType())) {
                continue;
            }
            if (!term.isEmpty() && !document.matchesSearchTerm(term) && !Searchable.containsIgnoreCase(document.getIssueDate(), term)) {
                continue;
            }
            historyModel.addRow(new Object[]{document.getDocumentId(), document.getNumber(), document.describeType(),
                document.getIssueDate(), document.getClientName(), document.getWorkOrderId(), document.getPaymentMethod(),
                ReportGenerator.money(document.getTotal()), document.getIssuedBy()});
        }
        updateHistoryButtons();
    }

    private void selectHistory(int documentId) {
        for (int row = 0; row < historyModel.getRowCount(); row++) {
            if (historyModel.getValueAt(row, 0).equals(documentId)) {
                int view = tblHistory.convertRowIndexToView(row);
                tblHistory.setRowSelectionInterval(view, view);
            }
        }
    }

    private void updateHistoryButtons() {
        boolean selected = tblHistory.getSelectedRow() >= 0;
        btnPreview.setEnabled(selected);
        btnPrint.setEnabled(selected);
        btnPdf.setEnabled(selected);
    }

    private void withSelectedDocument(String action) {
        int row = tblHistory.getSelectedRow();
        if (row < 0) {
            warn("Seleccione un documento del historial.");
            return;
        }
        int documentId = (Integer) historyModel.getValueAt(tblHistory.convertRowIndexToModel(row), 0);
        BillingDocument document = context.getState().findBillingDocument(documentId);
        ReportDocument printable = controller.toPrintable(document);
        switch (action) {
            case "preview":
                DocumentOutput.preview(this, printable, document.getNumber(), null);
                break;
            case "print":
                DocumentOutput.print(this, printable, null);
                break;
            default:
                DocumentOutput.exportPdf(this, printable, document.getNumber(), null);
                break;
        }
    }
}
