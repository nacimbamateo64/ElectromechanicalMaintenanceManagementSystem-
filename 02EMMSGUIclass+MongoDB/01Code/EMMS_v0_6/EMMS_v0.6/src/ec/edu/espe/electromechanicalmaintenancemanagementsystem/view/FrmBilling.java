package ec.edu.espe.electromechanicalmaintenancemanagementsystem.view;

import ec.edu.espe.electromechanicalmaintenancemanagementsystem.controller.AppContext;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.controller.BillingController;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.controller.WorkOrderController;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.BillingDocument;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.Client;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.CostSummary;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.PartUsage;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.Permission;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.ReportDocument;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.ReportGenerator;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.Searchable;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.WorkOrder;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.WorkOrderStatus;
import javax.swing.JLabel;
import javax.swing.table.DefaultTableModel;

/**
 * Billing: quotes (proformas) and academic vouchers of the work orders, and the history of
 * every billing document (invoices included) with PDF export, preview and printing.
 * Invoices are issued in FrmInvoices.
 * <p>
 * Screen designed with the NetBeans GUI builder (FrmBilling.form). Every button only calls its
 * method; the logic of the module is in the methods of this class and in the controller.
 *
 * @author Nacimba Mateo, Group5, @ESPE
 */
public class FrmBilling extends ModuleForm {

    private static final String TYPE_VOUCHER = "Comprobante académico";
    private static final String TYPE_QUOTE = "Cotización (proforma)";

    private final BillingController controller;
    private final WorkOrderController orders;
    private DefaultTableModel ordersModel;
    private DefaultTableModel linesModel;
    private DefaultTableModel historyModel;

    public FrmBilling(AppContext context) {
        super(context);
        this.controller = new BillingController(context);
        this.orders = new WorkOrderController(context);
        initComponents();
        configureComponents();
    }

    /** Style and behaviour that the designer cannot express (hover colours, renderers, listeners). */
    private void configureComponents() {
        UiKit.styleButton(btnGenerateDocument, UiKit.Kind.SAVE);
        UiKit.styleButton(btnPreview, UiKit.Kind.PRIMARY);
        UiKit.styleButton(btnPrint, UiKit.Kind.EXPORT);
        UiKit.styleButton(btnExportPdf, UiKit.Kind.SAVE);
        ordersModel = UiKit.prepareTable(tblBillableOrders);
        UiKit.setWidths(tblBillableOrders, 50, 190, 95, 80, 100);
        UiKit.statusColumn(tblBillableOrders, 2);
        UiKit.alignRight(tblBillableOrders, 3);
        linesModel = UiKit.prepareTable(tblLines);
        UiKit.setWidths(tblLines, 250, 70, 100, 90);
        UiKit.alignRight(tblLines, 2, 3);
        historyModel = UiKit.prepareTable(tblHistory);
        UiKit.setWidths(tblHistory, 40, 100, 160, 85, 170, 55, 110, 85, 130);
        UiKit.statusColumn(tblHistory, 2);
        UiKit.alignRight(tblHistory, 7);
        tblBillableOrders.getSelectionModel().addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting()) {
                showSelectedOrder();
            }
        });
        txtSearch.getDocument().addDocumentListener(SimpleDocumentListener.of(this::loadHistory));
        tblHistory.getSelectionModel().addListSelectionListener(event -> updateHistoryButtons());
    }

    /** "quotes", "vouchers" or "history" (chosen from the Billing menu). */
    public void showMode(String mode) {
        switch (mode) {
            case "quotes":
                tabBilling.setSelectedIndex(0);
                cmbDocumentType.setSelectedItem(TYPE_QUOTE);
                cmbOrderFilter.setSelectedItem("Órdenes abiertas");
                break;
            case "history":
                tabBilling.setSelectedIndex(1);
                break;
            default:
                tabBilling.setSelectedIndex(0);
                cmbDocumentType.setSelectedItem(TYPE_VOUCHER);
                cmbOrderFilter.setSelectedItem("Completadas sin comprobante");
                break;
        }
    }

    @Override
    public void refreshData() {
        loadBillableOrders();
        loadHistory();
    }

    // ---------------------------------------------------------------- generation tab

    private void loadBillableOrders() {
        Object selected = selectedOrderId();
        ordersModel.setRowCount(0);
        String filter = (String) cmbOrderFilter.getSelectedItem();
        for (WorkOrder order : controller.getBillableOrders()) {
            boolean completed = order.getStatusType() == WorkOrderStatus.COMPLETED;
            if ("Completadas sin comprobante".equals(filter) && (!completed || order.isCharged())
                    || "Órdenes abiertas".equals(filter) && !order.canBeModified()) {
                continue;
            }
            ordersModel.addRow(new Object[]{order.getWorkOrderId(), controller.clientNameOf(order),
                order.getStatusType().getLabel(),
                ReportGenerator.money(order.calculateBillableTotal()), chargedWith(order)});
        }
        showRecordCount(lblRecordCount, ordersModel.getRowCount());
        if (selected == null && ordersModel.getRowCount() > 0) {
            selected = ordersModel.getValueAt(tblBillableOrders.convertRowIndexToModel(0), 0);
        }
        if (selected != null) {
            for (int row = 0; row < ordersModel.getRowCount(); row++) {
                if (selected.equals(ordersModel.getValueAt(row, 0))) {
                    int view = tblBillableOrders.convertRowIndexToView(row);
                    tblBillableOrders.setRowSelectionInterval(view, view);
                }
            }
        }
        showSelectedOrder();
    }

    /** Voucher or invoice that already charged the order, or "-". */
    private static String chargedWith(WorkOrder order) {
        if (order.isInvoiced()) {
            return order.getInvoiceNumber();
        }
        return order.hasVoucher() ? order.getVoucherNumber() : "-";
    }

    private Integer selectedOrderId() {
        int row = tblBillableOrders.getSelectedRow();
        return row < 0 ? null : (Integer) ordersModel.getValueAt(tblBillableOrders.convertRowIndexToModel(row), 0);
    }

    /** Loads client data, service, parts and totals of the selected order automatically. */
    private void showSelectedOrder() {
        Integer orderId = selectedOrderId();
        linesModel.setRowCount(0);
        boolean voucher = TYPE_VOUCHER.equals(cmbDocumentType.getSelectedItem());
        cmbPayment.setEnabled(voucher);
        lblNumberValue.setText(controller.nextNumber(voucher ? BillingDocument.TYPE_VOUCHER
                : BillingDocument.TYPE_QUOTE) + " (se asigna al generar)");
        if (orderId == null) {
            for (JLabel label : new JLabel[]{lblClientNameValue, lblClientPhoneValue, lblClientAddressValue, lblEquipmentValue}) {
                label.setText("-");
            }
            showTotals(null);
            btnGenerateDocument.setEnabled(false);
            return;
        }
        WorkOrder order = context.getState().findOrder(orderId);
        Client client = context.getState().findClient(order.getClientId());
        lblClientNameValue.setText(client == null ? "-" : client.getName());
        lblClientPhoneValue.setText(client == null ? "-" : client.getContactInfo());
        lblClientAddressValue.setText(client == null ? "-" : client.getAddress());
        lblEquipmentValue.setText(orders.equipmentName(order.getEquipmentId()));
        loadDocumentLines(order);
        showTotals(order.getCostSummary());
        boolean allowed = voucher ? context.can(Permission.GENERATE_VOUCHERS) : context.can(Permission.CREATE_QUOTES);
        btnGenerateDocument.setEnabled(allowed);
        btnGenerateDocument.setText(voucher ? "Generar comprobante" : "Generar cotización");
    }

    private void loadDocumentLines(WorkOrder order) {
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
    }

    private void showTotals(CostSummary summary) {
        if (summary == null) {
            for (JLabel label : new JLabel[]{lblSubtotalValue, lblDiscountValue, lblTaxableBaseValue, lblTaxValue, lblTotalValue}) {
                label.setText("$0.00");
            }
            return;
        }
        lblSubtotalValue.setText(ReportGenerator.money(summary.getSubtotal()));
        lblDiscountValue.setText("-" + ReportGenerator.money(summary.getDiscount()));
        lblTaxableBaseValue.setText(ReportGenerator.money(summary.getTaxableBase()));
        lblTaxValue.setText(ReportGenerator.money(summary.getTax()) + " (" + summary.getTaxRate().stripTrailingZeros().toPlainString() + " %)");
        lblTotalValue.setText(ReportGenerator.money(summary.getTotal()));
    }

    private void generateDocument() {
        Integer orderId = selectedOrderId();
        if (orderId == null) {
            warn("Seleccione una orden de trabajo.");
            return;
        }
        boolean voucher = TYPE_VOUCHER.equals(cmbDocumentType.getSelectedItem());
        String payment = (String) cmbPayment.getSelectedItem();
        if (voucher && !confirm("¿Generar el comprobante de la orden #" + orderId + " con forma de pago " + payment
                + "?\nSolo se permite un comprobante por orden.", "Generar comprobante")) {
            return;
        }
        runTask("Guardando documento en MongoDB Atlas...", () -> voucher ? controller.issueVoucher(orderId, payment)
                : controller.createQuote(orderId), document -> {
                    context.fireDataChanged();
                    refreshData();
                    tabBilling.setSelectedIndex(1);
                    selectHistoryRow(document.getDocumentId());
                    if (confirm(document.describeType() + " " + document.getNumber() + " generado y guardado.\n"
                            + "Total: " + ReportGenerator.money(document.getTotal()) + "\n\n¿Desea exportarlo a PDF ahora?",
                            "Documento generado")) {
                        DocumentOutput.exportPdf(this, controller.toPrintable(document), document.getNumber(), null);
                    }
                });
    }

    // ---------------------------------------------------------------- history tab

    private void loadHistory() {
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
                document.getIssueDate(), document.getClientName(), document.describeOrders(), document.getPaymentMethod(),
                ReportGenerator.money(document.getTotal()), document.getIssuedBy()});
        }
        updateHistoryButtons();
    }

    private void selectHistoryRow(int documentId) {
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
        btnExportPdf.setEnabled(selected);
    }

    /** Preview, print or export to PDF the selected document of the history. */
    private void useSelectedDocument(String action) {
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

    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {
        java.awt.GridBagConstraints gridBagConstraints;

        pnlHeader = new javax.swing.JPanel();
        pnlTitles = new javax.swing.JPanel();
        lblTitle = new javax.swing.JLabel();
        lblDescription = new javax.swing.JLabel();
        pnlRecordCountHolder = new javax.swing.JPanel();
        lblRecordCount = new javax.swing.JLabel();
        tabBilling = new javax.swing.JTabbedPane();
        pnlGenerateTab = new javax.swing.JPanel();
        splGenerate = new javax.swing.JSplitPane();
        pnlBillableOrdersCard = new javax.swing.JPanel();
        pnlOrderFilter = new javax.swing.JPanel();
        lblShowOrders = new javax.swing.JLabel();
        cmbOrderFilter = new javax.swing.JComboBox<>();
        scrBillableOrders = new javax.swing.JScrollPane();
        tblBillableOrders = new javax.swing.JTable();
        pnlDocumentCard = new javax.swing.JPanel();
        pnlDocumentData = new javax.swing.JPanel();
        pnlClientData = new javax.swing.JPanel();
        lblClientData = new javax.swing.JLabel();
        lblClientName = new javax.swing.JLabel();
        lblClientNameValue = new javax.swing.JLabel();
        lblClientPhone = new javax.swing.JLabel();
        lblClientPhoneValue = new javax.swing.JLabel();
        lblClientAddress = new javax.swing.JLabel();
        lblClientAddressValue = new javax.swing.JLabel();
        lblClientDataFiller = new javax.swing.JLabel();
        pnlDocumentFields = new javax.swing.JPanel();
        lblDocument = new javax.swing.JLabel();
        lblDocumentType = new javax.swing.JLabel();
        cmbDocumentType = new javax.swing.JComboBox<>();
        lblNumber = new javax.swing.JLabel();
        lblNumberValue = new javax.swing.JLabel();
        lblPayment = new javax.swing.JLabel();
        cmbPayment = new javax.swing.JComboBox<>();
        lblEquipment = new javax.swing.JLabel();
        lblEquipmentValue = new javax.swing.JLabel();
        lblDocumentFieldsFiller = new javax.swing.JLabel();
        scrLines = new javax.swing.JScrollPane();
        tblLines = new javax.swing.JTable();
        pnlDocumentBottom = new javax.swing.JPanel();
        pnlTotals = new javax.swing.JPanel();
        lblSubtotal = new javax.swing.JLabel();
        lblSubtotalValue = new javax.swing.JLabel();
        lblDiscount = new javax.swing.JLabel();
        lblDiscountValue = new javax.swing.JLabel();
        lblTaxableBase = new javax.swing.JLabel();
        lblTaxableBaseValue = new javax.swing.JLabel();
        lblTax = new javax.swing.JLabel();
        lblTaxValue = new javax.swing.JLabel();
        lblTotal = new javax.swing.JLabel();
        lblTotalValue = new javax.swing.JLabel();
        lblTotalsFiller = new javax.swing.JLabel();
        pnlGenerateButtons = new javax.swing.JPanel();
        btnGenerateDocument = new javax.swing.JButton();
        pnlHistoryTab = new javax.swing.JPanel();
        pnlHistoryCard = new javax.swing.JPanel();
        pnlHistoryToolbar = new javax.swing.JPanel();
        lblSearch = new javax.swing.JLabel();
        txtSearch = new javax.swing.JTextField();
        lblHistoryType = new javax.swing.JLabel();
        cmbHistoryType = new javax.swing.JComboBox<>();
        btnPreview = new javax.swing.JButton();
        btnPrint = new javax.swing.JButton();
        btnExportPdf = new javax.swing.JButton();
        scrHistory = new javax.swing.JScrollPane();
        tblHistory = new javax.swing.JTable();

        setBackground(new java.awt.Color(244, 245, 247));
        setBorder(javax.swing.BorderFactory.createEmptyBorder(14, 18, 14, 18));
        setLayout(new java.awt.BorderLayout(0, 12));

        pnlHeader.setOpaque(false);
        pnlHeader.setLayout(new java.awt.BorderLayout());

        pnlTitles.setOpaque(false);
        pnlTitles.setLayout(new javax.swing.BoxLayout(pnlTitles, javax.swing.BoxLayout.Y_AXIS));

        lblTitle.setFont(new java.awt.Font("Segoe UI", 1, 20)); // NOI18N
        lblTitle.setForeground(new java.awt.Color(30, 43, 60));
        lblTitle.setText("Facturación y comprobantes");
        pnlTitles.add(lblTitle);

        lblDescription.setForeground(new java.awt.Color(96, 106, 120));
        lblDescription.setText("Cotizaciones, comprobantes académicos e historial de facturas. Documentos académicos, no electrónicos del SRI.");
        pnlTitles.add(lblDescription);

        pnlHeader.add(pnlTitles, java.awt.BorderLayout.LINE_START);

        pnlRecordCountHolder.setOpaque(false);
        pnlRecordCountHolder.setLayout(new java.awt.BorderLayout());

        lblRecordCount.setBackground(new java.awt.Color(236, 239, 243));
        lblRecordCount.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        lblRecordCount.setForeground(new java.awt.Color(30, 43, 60));
        lblRecordCount.setText("0 registros");
        lblRecordCount.setBorder(javax.swing.BorderFactory.createEmptyBorder(4, 10, 4, 10));
        lblRecordCount.setOpaque(true);
        lblRecordCount.setVisible(false);
        pnlRecordCountHolder.add(lblRecordCount, java.awt.BorderLayout.PAGE_END);

        pnlHeader.add(pnlRecordCountHolder, java.awt.BorderLayout.LINE_END);

        add(pnlHeader, java.awt.BorderLayout.PAGE_START);

        tabBilling.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N

        pnlGenerateTab.setBackground(new java.awt.Color(244, 245, 247));
        pnlGenerateTab.setBorder(javax.swing.BorderFactory.createEmptyBorder(8, 0, 0, 0));
        pnlGenerateTab.setLayout(new java.awt.BorderLayout());

        splGenerate.setBorder(javax.swing.BorderFactory.createEmptyBorder(0, 0, 0, 0));
        splGenerate.setDividerSize(8);
        splGenerate.setResizeWeight(0.45);

        pnlBillableOrdersCard.setBackground(new java.awt.Color(255, 255, 255));
        pnlBillableOrdersCard.setBorder(javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(221, 225, 230)), javax.swing.BorderFactory.createEmptyBorder(12, 14, 12, 14)));
        pnlBillableOrdersCard.setLayout(new java.awt.BorderLayout(0, 8));

        pnlOrderFilter.setOpaque(false);
        pnlOrderFilter.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 6, 0));

        lblShowOrders.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblShowOrders.setForeground(new java.awt.Color(96, 106, 120));
        lblShowOrders.setText("Mostrar:");
        pnlOrderFilter.add(lblShowOrders);

        cmbOrderFilter.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Completadas sin comprobante", "Órdenes abiertas", "Todas" }));
        cmbOrderFilter.addActionListener(this::cmbOrderFilterActionPerformed);
        pnlOrderFilter.add(cmbOrderFilter);

        pnlBillableOrdersCard.add(pnlOrderFilter, java.awt.BorderLayout.PAGE_START);

        scrBillableOrders.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(221, 225, 230)));

        tblBillableOrders.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Orden", "Cliente", "Estado", "Total", "Cobrada con"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        scrBillableOrders.setViewportView(tblBillableOrders);

        pnlBillableOrdersCard.add(scrBillableOrders, java.awt.BorderLayout.CENTER);

        splGenerate.setLeftComponent(pnlBillableOrdersCard);

        pnlDocumentCard.setBackground(new java.awt.Color(255, 255, 255));
        pnlDocumentCard.setBorder(javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(221, 225, 230)), javax.swing.BorderFactory.createEmptyBorder(12, 14, 12, 14)));
        pnlDocumentCard.setLayout(new java.awt.BorderLayout(0, 8));

        pnlDocumentData.setOpaque(false);
        pnlDocumentData.setLayout(new java.awt.GridLayout(1, 2, 12, 0));

        pnlClientData.setOpaque(false);
        pnlClientData.setLayout(new java.awt.GridBagLayout());

        lblClientData.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        lblClientData.setForeground(new java.awt.Color(30, 43, 60));
        lblClientData.setText("Datos del cliente");
        lblClientData.setBorder(javax.swing.BorderFactory.createEmptyBorder(0, 0, 6, 0));
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.gridwidth = 2;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(6, 0, 4, 0);
        pnlClientData.add(lblClientData, gridBagConstraints);

        lblClientName.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblClientName.setForeground(new java.awt.Color(96, 106, 120));
        lblClientName.setText("Nombre:");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 4, 10);
        pnlClientData.add(lblClientName, gridBagConstraints);

        lblClientNameValue.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblClientNameValue.setForeground(new java.awt.Color(96, 106, 120));
        lblClientNameValue.setText("-");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 4, 0);
        pnlClientData.add(lblClientNameValue, gridBagConstraints);

        lblClientPhone.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblClientPhone.setForeground(new java.awt.Color(96, 106, 120));
        lblClientPhone.setText("Teléfono:");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 2;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 4, 10);
        pnlClientData.add(lblClientPhone, gridBagConstraints);

        lblClientPhoneValue.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblClientPhoneValue.setForeground(new java.awt.Color(96, 106, 120));
        lblClientPhoneValue.setText("-");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 2;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 4, 0);
        pnlClientData.add(lblClientPhoneValue, gridBagConstraints);

        lblClientAddress.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblClientAddress.setForeground(new java.awt.Color(96, 106, 120));
        lblClientAddress.setText("Dirección:");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 3;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 4, 10);
        pnlClientData.add(lblClientAddress, gridBagConstraints);

        lblClientAddressValue.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblClientAddressValue.setForeground(new java.awt.Color(96, 106, 120));
        lblClientAddressValue.setText("-");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 3;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 4, 0);
        pnlClientData.add(lblClientAddressValue, gridBagConstraints);
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 4;
        gridBagConstraints.weighty = 1.0;
        pnlClientData.add(lblClientDataFiller, gridBagConstraints);

        pnlDocumentData.add(pnlClientData);

        pnlDocumentFields.setOpaque(false);
        pnlDocumentFields.setLayout(new java.awt.GridBagLayout());

        lblDocument.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        lblDocument.setForeground(new java.awt.Color(30, 43, 60));
        lblDocument.setText("Documento");
        lblDocument.setBorder(javax.swing.BorderFactory.createEmptyBorder(0, 0, 6, 0));
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.gridwidth = 2;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(6, 0, 4, 0);
        pnlDocumentFields.add(lblDocument, gridBagConstraints);

        lblDocumentType.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblDocumentType.setForeground(new java.awt.Color(96, 106, 120));
        lblDocumentType.setText("Tipo:");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 4, 10);
        pnlDocumentFields.add(lblDocumentType, gridBagConstraints);

        cmbDocumentType.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Comprobante académico", "Cotización (proforma)" }));
        cmbDocumentType.addActionListener(this::cmbDocumentTypeActionPerformed);
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 4, 0);
        pnlDocumentFields.add(cmbDocumentType, gridBagConstraints);

        lblNumber.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblNumber.setForeground(new java.awt.Color(96, 106, 120));
        lblNumber.setText("Número:");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 2;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 4, 10);
        pnlDocumentFields.add(lblNumber, gridBagConstraints);

        lblNumberValue.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblNumberValue.setForeground(new java.awt.Color(96, 106, 120));
        lblNumberValue.setText("-");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 2;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 4, 0);
        pnlDocumentFields.add(lblNumberValue, gridBagConstraints);

        lblPayment.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblPayment.setForeground(new java.awt.Color(96, 106, 120));
        lblPayment.setText("Forma de pago:");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 3;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 4, 10);
        pnlDocumentFields.add(lblPayment, gridBagConstraints);

        cmbPayment.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Efectivo", "Transferencia", "Tarjeta de débito", "Tarjeta de crédito", "Cheque" }));
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 3;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 4, 0);
        pnlDocumentFields.add(cmbPayment, gridBagConstraints);

        lblEquipment.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblEquipment.setForeground(new java.awt.Color(96, 106, 120));
        lblEquipment.setText("Equipo:");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 4;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 4, 10);
        pnlDocumentFields.add(lblEquipment, gridBagConstraints);

        lblEquipmentValue.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblEquipmentValue.setForeground(new java.awt.Color(96, 106, 120));
        lblEquipmentValue.setText("-");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 4;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 4, 0);
        pnlDocumentFields.add(lblEquipmentValue, gridBagConstraints);
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 5;
        gridBagConstraints.weighty = 1.0;
        pnlDocumentFields.add(lblDocumentFieldsFiller, gridBagConstraints);

        pnlDocumentData.add(pnlDocumentFields);

        pnlDocumentCard.add(pnlDocumentData, java.awt.BorderLayout.PAGE_START);

        scrLines.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(221, 225, 230)));
        scrLines.setPreferredSize(new java.awt.Dimension(300, 150));

        tblLines.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Descripción", "Cantidad", "Precio unitario", "Total"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        scrLines.setViewportView(tblLines);

        pnlDocumentCard.add(scrLines, java.awt.BorderLayout.CENTER);

        pnlDocumentBottom.setOpaque(false);
        pnlDocumentBottom.setLayout(new java.awt.BorderLayout());

        pnlTotals.setOpaque(false);
        pnlTotals.setLayout(new java.awt.GridBagLayout());

        lblSubtotal.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblSubtotal.setForeground(new java.awt.Color(96, 106, 120));
        lblSubtotal.setText("Subtotal:");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 4, 10);
        pnlTotals.add(lblSubtotal, gridBagConstraints);

        lblSubtotalValue.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblSubtotalValue.setForeground(new java.awt.Color(96, 106, 120));
        lblSubtotalValue.setText("$0.00");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 4, 0);
        pnlTotals.add(lblSubtotalValue, gridBagConstraints);

        lblDiscount.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblDiscount.setForeground(new java.awt.Color(96, 106, 120));
        lblDiscount.setText("Descuento:");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 4, 10);
        pnlTotals.add(lblDiscount, gridBagConstraints);

        lblDiscountValue.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblDiscountValue.setForeground(new java.awt.Color(96, 106, 120));
        lblDiscountValue.setText("$0.00");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 4, 0);
        pnlTotals.add(lblDiscountValue, gridBagConstraints);

        lblTaxableBase.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblTaxableBase.setForeground(new java.awt.Color(96, 106, 120));
        lblTaxableBase.setText("Base imponible:");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 2;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 4, 10);
        pnlTotals.add(lblTaxableBase, gridBagConstraints);

        lblTaxableBaseValue.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblTaxableBaseValue.setForeground(new java.awt.Color(96, 106, 120));
        lblTaxableBaseValue.setText("$0.00");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 2;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 4, 0);
        pnlTotals.add(lblTaxableBaseValue, gridBagConstraints);

        lblTax.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblTax.setForeground(new java.awt.Color(96, 106, 120));
        lblTax.setText("Impuesto:");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 3;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 4, 10);
        pnlTotals.add(lblTax, gridBagConstraints);

        lblTaxValue.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblTaxValue.setForeground(new java.awt.Color(96, 106, 120));
        lblTaxValue.setText("$0.00");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 3;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 4, 0);
        pnlTotals.add(lblTaxValue, gridBagConstraints);

        lblTotal.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblTotal.setForeground(new java.awt.Color(96, 106, 120));
        lblTotal.setText("TOTAL:");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 4;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 4, 10);
        pnlTotals.add(lblTotal, gridBagConstraints);

        lblTotalValue.setFont(new java.awt.Font("Segoe UI", 1, 20)); // NOI18N
        lblTotalValue.setForeground(new java.awt.Color(30, 43, 60));
        lblTotalValue.setText("$0.00");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 4;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 4, 0);
        pnlTotals.add(lblTotalValue, gridBagConstraints);
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 5;
        gridBagConstraints.weighty = 1.0;
        pnlTotals.add(lblTotalsFiller, gridBagConstraints);

        pnlDocumentBottom.add(pnlTotals, java.awt.BorderLayout.LINE_END);

        pnlGenerateButtons.setOpaque(false);
        pnlGenerateButtons.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 6, 0));

        btnGenerateDocument.setBackground(new java.awt.Color(78, 122, 98));
        btnGenerateDocument.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        btnGenerateDocument.setForeground(new java.awt.Color(255, 255, 255));
        btnGenerateDocument.setText("Generar documento");
        btnGenerateDocument.setBorder(javax.swing.BorderFactory.createEmptyBorder(7, 14, 7, 14));
        btnGenerateDocument.setBorderPainted(false);
        btnGenerateDocument.setContentAreaFilled(false);
        btnGenerateDocument.setFocusPainted(false);
        btnGenerateDocument.setOpaque(true);
        btnGenerateDocument.addActionListener(this::btnGenerateDocumentActionPerformed);
        pnlGenerateButtons.add(btnGenerateDocument);

        pnlDocumentBottom.add(pnlGenerateButtons, java.awt.BorderLayout.LINE_START);

        pnlDocumentCard.add(pnlDocumentBottom, java.awt.BorderLayout.PAGE_END);

        splGenerate.setRightComponent(pnlDocumentCard);

        pnlGenerateTab.add(splGenerate, java.awt.BorderLayout.CENTER);

        tabBilling.addTab("Generar documento", pnlGenerateTab);

        pnlHistoryTab.setBackground(new java.awt.Color(244, 245, 247));
        pnlHistoryTab.setBorder(javax.swing.BorderFactory.createEmptyBorder(8, 0, 0, 0));
        pnlHistoryTab.setLayout(new java.awt.BorderLayout());

        pnlHistoryCard.setBackground(new java.awt.Color(255, 255, 255));
        pnlHistoryCard.setBorder(javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(221, 225, 230)), javax.swing.BorderFactory.createEmptyBorder(12, 14, 12, 14)));
        pnlHistoryCard.setLayout(new java.awt.BorderLayout(0, 8));

        pnlHistoryToolbar.setOpaque(false);
        pnlHistoryToolbar.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 6, 0));

        lblSearch.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblSearch.setForeground(new java.awt.Color(96, 106, 120));
        lblSearch.setText("Buscar:");
        pnlHistoryToolbar.add(lblSearch);

        txtSearch.setColumns(16);
        txtSearch.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        txtSearch.setForeground(new java.awt.Color(43, 47, 54));
        txtSearch.setBorder(javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(221, 225, 230)), javax.swing.BorderFactory.createEmptyBorder(5, 8, 5, 8)));
        pnlHistoryToolbar.add(txtSearch);

        lblHistoryType.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblHistoryType.setForeground(new java.awt.Color(96, 106, 120));
        lblHistoryType.setText("  Tipo:");
        pnlHistoryToolbar.add(lblHistoryType);

        cmbHistoryType.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Todos", "Factura", "Comprobante académico", "Cotización (proforma)" }));
        cmbHistoryType.addActionListener(this::cmbHistoryTypeActionPerformed);
        pnlHistoryToolbar.add(cmbHistoryType);

        btnPreview.setBackground(new java.awt.Color(43, 58, 78));
        btnPreview.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        btnPreview.setForeground(new java.awt.Color(255, 255, 255));
        btnPreview.setText("Vista previa");
        btnPreview.setBorder(javax.swing.BorderFactory.createEmptyBorder(7, 14, 7, 14));
        btnPreview.setBorderPainted(false);
        btnPreview.setContentAreaFilled(false);
        btnPreview.setFocusPainted(false);
        btnPreview.setOpaque(true);
        btnPreview.addActionListener(this::btnPreviewActionPerformed);
        pnlHistoryToolbar.add(btnPreview);

        btnPrint.setBackground(new java.awt.Color(30, 43, 60));
        btnPrint.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        btnPrint.setForeground(new java.awt.Color(255, 255, 255));
        btnPrint.setText("Imprimir");
        btnPrint.setBorder(javax.swing.BorderFactory.createEmptyBorder(7, 14, 7, 14));
        btnPrint.setBorderPainted(false);
        btnPrint.setContentAreaFilled(false);
        btnPrint.setFocusPainted(false);
        btnPrint.setOpaque(true);
        btnPrint.addActionListener(this::btnPrintActionPerformed);
        pnlHistoryToolbar.add(btnPrint);

        btnExportPdf.setBackground(new java.awt.Color(78, 122, 98));
        btnExportPdf.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        btnExportPdf.setForeground(new java.awt.Color(255, 255, 255));
        btnExportPdf.setText("Exportar PDF");
        btnExportPdf.setBorder(javax.swing.BorderFactory.createEmptyBorder(7, 14, 7, 14));
        btnExportPdf.setBorderPainted(false);
        btnExportPdf.setContentAreaFilled(false);
        btnExportPdf.setFocusPainted(false);
        btnExportPdf.setOpaque(true);
        btnExportPdf.addActionListener(this::btnExportPdfActionPerformed);
        pnlHistoryToolbar.add(btnExportPdf);

        pnlHistoryCard.add(pnlHistoryToolbar, java.awt.BorderLayout.PAGE_START);

        scrHistory.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(221, 225, 230)));

        tblHistory.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "ID", "Número", "Tipo", "Fecha", "Cliente", "Órdenes", "Forma de pago", "Total", "Emitido por"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false, false, false, false, false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        scrHistory.setViewportView(tblHistory);

        pnlHistoryCard.add(scrHistory, java.awt.BorderLayout.CENTER);

        pnlHistoryTab.add(pnlHistoryCard, java.awt.BorderLayout.CENTER);

        tabBilling.addTab("Historial de comprobantes", pnlHistoryTab);

        add(tabBilling, java.awt.BorderLayout.CENTER);
    }// </editor-fold>//GEN-END:initComponents

    private void cmbOrderFilterActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_cmbOrderFilterActionPerformed
        loadBillableOrders();
    }//GEN-LAST:event_cmbOrderFilterActionPerformed

    private void cmbDocumentTypeActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_cmbDocumentTypeActionPerformed
        showSelectedOrder();
    }//GEN-LAST:event_cmbDocumentTypeActionPerformed

    private void btnGenerateDocumentActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnGenerateDocumentActionPerformed
        generateDocument();
    }//GEN-LAST:event_btnGenerateDocumentActionPerformed

    private void cmbHistoryTypeActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_cmbHistoryTypeActionPerformed
        loadHistory();
    }//GEN-LAST:event_cmbHistoryTypeActionPerformed

    private void btnPreviewActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnPreviewActionPerformed
        useSelectedDocument("preview");
    }//GEN-LAST:event_btnPreviewActionPerformed

    private void btnPrintActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnPrintActionPerformed
        useSelectedDocument("print");
    }//GEN-LAST:event_btnPrintActionPerformed

    private void btnExportPdfActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnExportPdfActionPerformed
        useSelectedDocument("pdf");
    }//GEN-LAST:event_btnExportPdfActionPerformed

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnExportPdf;
    private javax.swing.JButton btnGenerateDocument;
    private javax.swing.JButton btnPreview;
    private javax.swing.JButton btnPrint;
    private javax.swing.JComboBox<String> cmbDocumentType;
    private javax.swing.JComboBox<String> cmbHistoryType;
    private javax.swing.JComboBox<String> cmbOrderFilter;
    private javax.swing.JComboBox<String> cmbPayment;
    private javax.swing.JLabel lblClientAddress;
    private javax.swing.JLabel lblClientAddressValue;
    private javax.swing.JLabel lblClientData;
    private javax.swing.JLabel lblClientDataFiller;
    private javax.swing.JLabel lblClientName;
    private javax.swing.JLabel lblClientNameValue;
    private javax.swing.JLabel lblClientPhone;
    private javax.swing.JLabel lblClientPhoneValue;
    private javax.swing.JLabel lblDescription;
    private javax.swing.JLabel lblDiscount;
    private javax.swing.JLabel lblDiscountValue;
    private javax.swing.JLabel lblDocument;
    private javax.swing.JLabel lblDocumentFieldsFiller;
    private javax.swing.JLabel lblDocumentType;
    private javax.swing.JLabel lblEquipment;
    private javax.swing.JLabel lblEquipmentValue;
    private javax.swing.JLabel lblHistoryType;
    private javax.swing.JLabel lblNumber;
    private javax.swing.JLabel lblNumberValue;
    private javax.swing.JLabel lblPayment;
    private javax.swing.JLabel lblRecordCount;
    private javax.swing.JLabel lblSearch;
    private javax.swing.JLabel lblShowOrders;
    private javax.swing.JLabel lblSubtotal;
    private javax.swing.JLabel lblSubtotalValue;
    private javax.swing.JLabel lblTax;
    private javax.swing.JLabel lblTaxValue;
    private javax.swing.JLabel lblTaxableBase;
    private javax.swing.JLabel lblTaxableBaseValue;
    private javax.swing.JLabel lblTitle;
    private javax.swing.JLabel lblTotal;
    private javax.swing.JLabel lblTotalValue;
    private javax.swing.JLabel lblTotalsFiller;
    private javax.swing.JPanel pnlBillableOrdersCard;
    private javax.swing.JPanel pnlClientData;
    private javax.swing.JPanel pnlDocumentBottom;
    private javax.swing.JPanel pnlDocumentCard;
    private javax.swing.JPanel pnlDocumentData;
    private javax.swing.JPanel pnlDocumentFields;
    private javax.swing.JPanel pnlGenerateButtons;
    private javax.swing.JPanel pnlGenerateTab;
    private javax.swing.JPanel pnlHeader;
    private javax.swing.JPanel pnlHistoryCard;
    private javax.swing.JPanel pnlHistoryTab;
    private javax.swing.JPanel pnlHistoryToolbar;
    private javax.swing.JPanel pnlOrderFilter;
    private javax.swing.JPanel pnlRecordCountHolder;
    private javax.swing.JPanel pnlTitles;
    private javax.swing.JPanel pnlTotals;
    private javax.swing.JScrollPane scrBillableOrders;
    private javax.swing.JScrollPane scrHistory;
    private javax.swing.JScrollPane scrLines;
    private javax.swing.JSplitPane splGenerate;
    private javax.swing.JTabbedPane tabBilling;
    private javax.swing.JTable tblBillableOrders;
    private javax.swing.JTable tblHistory;
    private javax.swing.JTable tblLines;
    private javax.swing.JTextField txtSearch;
    // End of variables declaration//GEN-END:variables
}
