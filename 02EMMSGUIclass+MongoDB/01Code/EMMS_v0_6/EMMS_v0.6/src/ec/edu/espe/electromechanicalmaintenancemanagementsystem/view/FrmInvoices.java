package ec.edu.espe.electromechanicalmaintenancemanagementsystem.view;

import ec.edu.espe.electromechanicalmaintenancemanagementsystem.controller.AppContext;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.controller.BillingController;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.controller.BillingService;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.BillingDocument;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.BillingLine;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.Client;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.CostSummary;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.Equipment;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.ReportGenerator;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.WorkOrder;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JLabel;
import javax.swing.table.DefaultTableModel;

/**
 * Invoices with VAT: the user chooses a client, ticks one or more completed orders that were
 * never charged and issues the invoice FAC-000001. The totals shown here are calculated by the
 * controller (BillingService / BillingCalculator); this window only reads the screen and shows
 * the result. Issued invoices appear in the history of FrmBilling (view, PDF and print).
 * <p>
 * Screen designed with the NetBeans GUI builder (FrmInvoices.form).
 *
 * @author Nacimba Mateo, Group5, @ESPE
 */
public class FrmInvoices extends ModuleForm {

    private final BillingController controller;
    private final Navigator navigator;
    private DefaultTableModel ordersModel;
    private DefaultTableModel linesModel;
    private boolean loading;

    public FrmInvoices(AppContext context, Navigator navigator) {
        super(context);
        this.controller = new BillingController(context);
        this.navigator = navigator;
        initComponents();
        configureComponents();
    }

    /** Style and behaviour that the designer cannot express (renderers, listeners). */
    private void configureComponents() {
        UiKit.styleButton(btnReload, UiKit.Kind.NEUTRAL);
        UiKit.styleButton(btnSelectAll, UiKit.Kind.NEW);
        UiKit.styleButton(btnSelectNone, UiKit.Kind.NEUTRAL);
        UiKit.styleButton(btnIssue, UiKit.Kind.SAVE);
        UiKit.styleButton(btnHistory, UiKit.Kind.PRIMARY);
        ordersModel = UiKit.prepareCheckTable(tblOrders);
        UiKit.setWidths(tblOrders, 65, 60, 90, 150, 220, 95);
        UiKit.alignRight(tblOrders, 5);
        linesModel = UiKit.prepareTable(tblLines);
        UiKit.setWidths(tblLines, 330, 70, 110, 100);
        UiKit.alignRight(tblLines, 1, 2, 3);
        ordersModel.addTableModelListener(event -> {
            if (!loading && event.getColumn() == 0) {
                updatePreview();
            }
        });
    }

    @Override
    public void refreshData() {
        lblVatRate.setText("IVA vigente: " + controller.getVatRate().stripTrailingZeros().toPlainString() + " %");
        Integer selected = cmbClient.getSelectedItem() == null ? null : ComboItem.selectedId(cmbClient);
        loading = true;
        cmbClient.removeAllItems();
        for (Client client : controller.getClientsToInvoice()) {
            cmbClient.addItem(new ComboItem(client.getClientId(), client.getName()
                    + (client.getIdentification().isEmpty() ? "" : " - " + client.getIdentification())));
        }
        if (selected != null) {
            for (int i = 0; i < cmbClient.getItemCount(); i++) {
                if (cmbClient.getItemAt(i).getId() == selected) {
                    cmbClient.setSelectedIndex(i);
                }
            }
        }
        loading = false;
        loadOrdersOfSelectedClient();
    }

    private void loadOrdersOfSelectedClient() {
        if (loading) {
            return;
        }
        loading = true;
        ordersModel.setRowCount(0);
        if (cmbClient.getSelectedItem() != null) {
            for (WorkOrder order : controller.getInvoiceableOrders(ComboItem.selectedId(cmbClient))) {
                Equipment equipment = context.getState().findEquipment(order.getEquipmentId());
                ordersModel.addRow(new Object[]{Boolean.TRUE, order.getWorkOrderId(),
                    order.getCompletedDate().isEmpty() ? order.getCreationDate() : order.getCompletedDate(),
                    equipment == null ? "-" : equipment.getName(),
                    order.getServiceName().isEmpty() ? order.getDescription() : order.getServiceName(),
                    ReportGenerator.money(order.calculateBillableTotal())});
            }
        }
        loading = false;
        lblOrdersTitle.setText(cmbClient.getItemCount() == 0
                ? "No hay órdenes completadas pendientes de facturar"
                : "Órdenes completadas pendientes de facturar (" + ordersModel.getRowCount() + ")");
        updatePreview();
    }

    private void selectAllOrders(boolean selected) {
        loading = true;
        for (int row = 0; row < ordersModel.getRowCount(); row++) {
            ordersModel.setValueAt(selected, row, 0);
        }
        loading = false;
        updatePreview();
    }

    /** Ticked orders, in the order of the table. */
    private List<Integer> selectedOrderIds() {
        List<Integer> ids = new ArrayList<>();
        for (int row = 0; row < ordersModel.getRowCount(); row++) {
            if (Boolean.TRUE.equals(ordersModel.getValueAt(row, 0))) {
                ids.add((Integer) ordersModel.getValueAt(row, 1));
            }
        }
        return ids;
    }

    /** Asks the controller for the lines and totals of the ticked orders (nothing is saved). */
    private void updatePreview() {
        linesModel.setRowCount(0);
        List<Integer> ids = selectedOrderIds();
        lblNumberValue.setText(controller.nextNumber(BillingDocument.TYPE_INVOICE));
        lblDateValue.setText(LocalDate.now().toString());
        if (cmbClient.getSelectedItem() == null || ids.isEmpty()) {
            showClient(null, ids);
            showTotals(null);
            btnIssue.setEnabled(false);
            return;
        }
        BillingService.InvoicePreview preview = controller.previewInvoice(ComboItem.selectedId(cmbClient), ids);
        for (BillingLine line : preview.getLines()) {
            linesModel.addRow(new Object[]{line.getDescription(), line.getQuantity(),
                ReportGenerator.money(line.getUnitPrice()), ReportGenerator.money(line.calculatePrice())});
        }
        showClient(preview.getClient(), ids);
        showTotals(preview.getTotals());
        btnIssue.setEnabled(true);
    }

    private void showClient(Client client, List<Integer> ids) {
        lblClientValue.setText(client == null ? "-" : client.getName());
        lblIdentificationValue.setText(client == null || client.getIdentification().isEmpty() ? "-" : client.getIdentification());
        StringBuilder orders = new StringBuilder();
        for (Integer id : ids) {
            orders.append(orders.length() == 0 ? "#" : ", #").append(id);
        }
        lblOrdersValue.setText(orders.length() == 0 ? "-" : orders.toString());
    }

    private void showTotals(CostSummary totals) {
        if (totals == null) {
            for (JLabel label : new JLabel[]{lblSubtotalValue, lblDiscountValue, lblWithoutTaxesValue, lblTaxedValue,
                lblZeroRateValue, lblVatValue, lblTotalValue}) {
                label.setText("$0.00");
            }
            return;
        }
        String rate = totals.getTaxRate().stripTrailingZeros().toPlainString();
        lblSubtotalValue.setText(ReportGenerator.money(totals.getSubtotal()));
        lblDiscountValue.setText(totals.hasDiscount() ? "-" + ReportGenerator.money(totals.getDiscount()) : "$0.00");
        lblWithoutTaxesValue.setText(ReportGenerator.money(totals.getSubtotalWithoutTaxes()));
        lblTaxedCaption.setText("Subtotal gravado IVA " + rate + " %:");
        lblTaxedValue.setText(ReportGenerator.money(totals.getTaxedSubtotal()));
        lblZeroRateValue.setText(ReportGenerator.money(totals.getZeroRateSubtotal()));
        lblVatCaption.setText("IVA " + rate + " %:");
        lblVatValue.setText(ReportGenerator.money(totals.getTax()));
        lblTotalValue.setText(ReportGenerator.money(totals.getTotal()));
    }

    private void issueInvoice() {
        if (cmbClient.getSelectedItem() == null) {
            warn("Seleccione un cliente con órdenes pendientes de facturar.");
            return;
        }
        int clientId = ComboItem.selectedId(cmbClient);
        List<Integer> ids = selectedOrderIds();
        String payment = (String) cmbPayment.getSelectedItem();
        if (!confirm("¿Emitir la factura de " + lblClientValue.getText() + " por " + lblTotalValue.getText()
                + "?\nÓrdenes: " + lblOrdersValue.getText() + "   Forma de pago: " + payment
                + "\n\nLas órdenes quedarán marcadas como facturadas.", "Emitir factura")) {
            return;
        }
        runTask("Guardando la factura en MongoDB Atlas...", () -> controller.issueInvoice(clientId, ids, payment),
                this::invoiceIssued);
    }

    private void invoiceIssued(BillingDocument invoice) {
        context.fireDataChanged();
        refreshData();
        if (confirm("Factura " + invoice.getNumber() + " emitida y guardada.\nTotal: "
                + ReportGenerator.money(invoice.getTotal()) + "\n\n¿Desea ver la vista previa para exportarla a PDF o imprimirla?",
                "Factura emitida")) {
            DocumentOutput.preview(this, controller.toPrintable(invoice), invoice.getNumber(), null);
        }
    }

    private void openHistory() {
        if (navigator != null) {
            navigator.open("voucherHistory");
        }
    }

    /**
     * This method is called from within the constructor to initialize the form.
     * WARNING: Do NOT modify this code. The content of this method is always
     * regenerated by the Form Editor.
     */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {
        java.awt.GridBagConstraints gridBagConstraints;

        pnlHeader = new javax.swing.JPanel();
        pnlTitles = new javax.swing.JPanel();
        lblTitle = new javax.swing.JLabel();
        lblDescription = new javax.swing.JLabel();
        lblVatRate = new javax.swing.JLabel();
        pnlBody = new javax.swing.JPanel();
        pnlMain = new javax.swing.JPanel();
        pnlClientBar = new javax.swing.JPanel();
        lblClient = new javax.swing.JLabel();
        cmbClient = new javax.swing.JComboBox<>();
        btnReload = new javax.swing.JButton();
        pnlOrdersCard = new javax.swing.JPanel();
        lblOrdersTitle = new javax.swing.JLabel();
        scrOrders = new javax.swing.JScrollPane();
        tblOrders = new javax.swing.JTable();
        pnlOrderButtons = new javax.swing.JPanel();
        btnSelectAll = new javax.swing.JButton();
        btnSelectNone = new javax.swing.JButton();
        pnlLinesCard = new javax.swing.JPanel();
        lblLinesTitle = new javax.swing.JLabel();
        scrLines = new javax.swing.JScrollPane();
        tblLines = new javax.swing.JTable();
        pnlSummary = new javax.swing.JPanel();
        lblSummaryTitle = new javax.swing.JLabel();
        lblNumberCaption = new javax.swing.JLabel();
        lblNumberValue = new javax.swing.JLabel();
        lblDateCaption = new javax.swing.JLabel();
        lblDateValue = new javax.swing.JLabel();
        lblClientCaption = new javax.swing.JLabel();
        lblClientValue = new javax.swing.JLabel();
        lblIdentificationCaption = new javax.swing.JLabel();
        lblIdentificationValue = new javax.swing.JLabel();
        lblOrdersCaption = new javax.swing.JLabel();
        lblOrdersValue = new javax.swing.JLabel();
        sepTotals = new javax.swing.JSeparator();
        lblSubtotalCaption = new javax.swing.JLabel();
        lblSubtotalValue = new javax.swing.JLabel();
        lblDiscountCaption = new javax.swing.JLabel();
        lblDiscountValue = new javax.swing.JLabel();
        lblWithoutTaxesCaption = new javax.swing.JLabel();
        lblWithoutTaxesValue = new javax.swing.JLabel();
        lblTaxedCaption = new javax.swing.JLabel();
        lblTaxedValue = new javax.swing.JLabel();
        lblZeroRateCaption = new javax.swing.JLabel();
        lblZeroRateValue = new javax.swing.JLabel();
        lblVatCaption = new javax.swing.JLabel();
        lblVatValue = new javax.swing.JLabel();
        lblTotalCaption = new javax.swing.JLabel();
        lblTotalValue = new javax.swing.JLabel();
        lblPaymentCaption = new javax.swing.JLabel();
        cmbPayment = new javax.swing.JComboBox<>();
        btnIssue = new javax.swing.JButton();
        btnHistory = new javax.swing.JButton();
        lblLegalNote = new javax.swing.JLabel();

        setBackground(new java.awt.Color(244, 245, 247));
        setBorder(javax.swing.BorderFactory.createEmptyBorder(14, 18, 14, 18));
        setLayout(new java.awt.BorderLayout(0, 12));

        pnlHeader.setOpaque(false);
        pnlHeader.setLayout(new java.awt.BorderLayout());
        pnlTitles.setOpaque(false);
        pnlTitles.setLayout(new javax.swing.BoxLayout(pnlTitles, javax.swing.BoxLayout.PAGE_AXIS));
        lblTitle.setFont(new java.awt.Font("Segoe UI", 1, 20)); // NOI18N
        lblTitle.setForeground(new java.awt.Color(43, 47, 54));
        lblTitle.setText("Facturas con IVA");
        pnlTitles.add(lblTitle);

        lblDescription.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblDescription.setForeground(new java.awt.Color(96, 106, 120));
        lblDescription.setText("Seleccione un cliente y marque las órdenes completadas que aún no se han cobrado.");
        pnlTitles.add(lblDescription);

        pnlHeader.add(pnlTitles, java.awt.BorderLayout.CENTER);

        lblVatRate.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        lblVatRate.setForeground(new java.awt.Color(43, 47, 54));
        lblVatRate.setText("IVA vigente: 15 %");
        pnlHeader.add(lblVatRate, java.awt.BorderLayout.LINE_END);

        add(pnlHeader, java.awt.BorderLayout.PAGE_START);

        pnlBody.setOpaque(false);
        pnlBody.setLayout(new java.awt.BorderLayout(12, 0));
        pnlMain.setOpaque(false);
        pnlMain.setLayout(new java.awt.BorderLayout(0, 10));
        pnlClientBar.setOpaque(false);
        pnlClientBar.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 6, 0));
        lblClient.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        lblClient.setForeground(new java.awt.Color(43, 47, 54));
        lblClient.setText("Cliente:");
        pnlClientBar.add(lblClient);

        cmbClient.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        cmbClient.setPreferredSize(new java.awt.Dimension(320, 30));
        cmbClient.setToolTipText("Solo aparecen clientes con órdenes completadas sin cobrar");
        cmbClient.addActionListener(this::cmbClientActionPerformed);
        pnlClientBar.add(cmbClient);

        btnReload.setBackground(new java.awt.Color(115, 123, 135));
        btnReload.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        btnReload.setForeground(new java.awt.Color(255, 255, 255));
        btnReload.setText("Actualizar lista");
        btnReload.setToolTipText("Vuelve a leer las órdenes pendientes de facturar");
        btnReload.setBorder(javax.swing.BorderFactory.createEmptyBorder(7, 14, 7, 14));
        btnReload.setBorderPainted(false);
        btnReload.setContentAreaFilled(false);
        btnReload.setFocusPainted(false);
        btnReload.setOpaque(true);
        btnReload.addActionListener(this::btnReloadActionPerformed);
        pnlClientBar.add(btnReload);

        pnlMain.add(pnlClientBar, java.awt.BorderLayout.PAGE_START);

        pnlOrdersCard.setBackground(new java.awt.Color(255, 255, 255));
        pnlOrdersCard.setBorder(javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(221, 225, 230)), javax.swing.BorderFactory.createEmptyBorder(12, 14, 12, 14)));
        pnlOrdersCard.setLayout(new java.awt.BorderLayout(0, 8));
        lblOrdersTitle.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        lblOrdersTitle.setForeground(new java.awt.Color(43, 47, 54));
        lblOrdersTitle.setText("Órdenes completadas pendientes de facturar");
        pnlOrdersCard.add(lblOrdersTitle, java.awt.BorderLayout.PAGE_START);

        scrOrders.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(221, 225, 230)));
        tblOrders.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Facturar", "Orden", "Fecha", "Equipo", "Servicio", "Total orden"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false, false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });

        scrOrders.setViewportView(tblOrders);
        pnlOrdersCard.add(scrOrders, java.awt.BorderLayout.CENTER);

        pnlOrderButtons.setOpaque(false);
        pnlOrderButtons.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 6, 0));
        btnSelectAll.setBackground(new java.awt.Color(74, 103, 133));
        btnSelectAll.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        btnSelectAll.setForeground(new java.awt.Color(255, 255, 255));
        btnSelectAll.setText("Seleccionar todas");
        btnSelectAll.setToolTipText("Marca todas las órdenes del cliente");
        btnSelectAll.setBorder(javax.swing.BorderFactory.createEmptyBorder(7, 14, 7, 14));
        btnSelectAll.setBorderPainted(false);
        btnSelectAll.setContentAreaFilled(false);
        btnSelectAll.setFocusPainted(false);
        btnSelectAll.setOpaque(true);
        btnSelectAll.addActionListener(this::btnSelectAllActionPerformed);
        pnlOrderButtons.add(btnSelectAll);

        btnSelectNone.setBackground(new java.awt.Color(115, 123, 135));
        btnSelectNone.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        btnSelectNone.setForeground(new java.awt.Color(255, 255, 255));
        btnSelectNone.setText("Quitar selección");
        btnSelectNone.setToolTipText("Desmarca todas las órdenes");
        btnSelectNone.setBorder(javax.swing.BorderFactory.createEmptyBorder(7, 14, 7, 14));
        btnSelectNone.setBorderPainted(false);
        btnSelectNone.setContentAreaFilled(false);
        btnSelectNone.setFocusPainted(false);
        btnSelectNone.setOpaque(true);
        btnSelectNone.addActionListener(this::btnSelectNoneActionPerformed);
        pnlOrderButtons.add(btnSelectNone);

        pnlOrdersCard.add(pnlOrderButtons, java.awt.BorderLayout.PAGE_END);

        pnlMain.add(pnlOrdersCard, java.awt.BorderLayout.CENTER);

        pnlLinesCard.setBackground(new java.awt.Color(255, 255, 255));
        pnlLinesCard.setBorder(javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(221, 225, 230)), javax.swing.BorderFactory.createEmptyBorder(12, 14, 12, 14)));
        pnlLinesCard.setLayout(new java.awt.BorderLayout(0, 8));
        lblLinesTitle.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        lblLinesTitle.setForeground(new java.awt.Color(43, 47, 54));
        lblLinesTitle.setText("Detalle (una línea por servicio, mano de obra y repuesto)");
        pnlLinesCard.add(lblLinesTitle, java.awt.BorderLayout.PAGE_START);

        scrLines.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(221, 225, 230)));
        scrLines.setPreferredSize(new java.awt.Dimension(400, 190));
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
        pnlLinesCard.add(scrLines, java.awt.BorderLayout.CENTER);

        pnlMain.add(pnlLinesCard, java.awt.BorderLayout.PAGE_END);

        pnlBody.add(pnlMain, java.awt.BorderLayout.CENTER);

        pnlSummary.setBackground(new java.awt.Color(255, 255, 255));
        pnlSummary.setBorder(javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(221, 225, 230)), javax.swing.BorderFactory.createEmptyBorder(12, 14, 12, 14)));
        pnlSummary.setPreferredSize(new java.awt.Dimension(330, 400));
        pnlSummary.setLayout(new java.awt.GridBagLayout());
        lblSummaryTitle.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        lblSummaryTitle.setForeground(new java.awt.Color(43, 47, 54));
        lblSummaryTitle.setText("Resumen de la factura");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.gridwidth = 2;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 10, 0);
        pnlSummary.add(lblSummaryTitle, gridBagConstraints);

        lblNumberCaption.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblNumberCaption.setForeground(new java.awt.Color(96, 106, 120));
        lblNumberCaption.setText("Número:");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.insets = new java.awt.Insets(3, 0, 3, 10);
        pnlSummary.add(lblNumberCaption, gridBagConstraints);

        lblNumberValue.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblNumberValue.setForeground(new java.awt.Color(43, 47, 54));
        lblNumberValue.setText("FAC-000000");
        lblNumberValue.setHorizontalAlignment(javax.swing.SwingConstants.RIGHT);
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.EAST;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(3, 0, 3, 0);
        pnlSummary.add(lblNumberValue, gridBagConstraints);

        lblDateCaption.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblDateCaption.setForeground(new java.awt.Color(96, 106, 120));
        lblDateCaption.setText("Fecha:");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 2;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.insets = new java.awt.Insets(3, 0, 3, 10);
        pnlSummary.add(lblDateCaption, gridBagConstraints);

        lblDateValue.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblDateValue.setForeground(new java.awt.Color(43, 47, 54));
        lblDateValue.setText("-");
        lblDateValue.setHorizontalAlignment(javax.swing.SwingConstants.RIGHT);
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 2;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.EAST;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(3, 0, 3, 0);
        pnlSummary.add(lblDateValue, gridBagConstraints);

        lblClientCaption.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblClientCaption.setForeground(new java.awt.Color(96, 106, 120));
        lblClientCaption.setText("Cliente:");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 3;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.insets = new java.awt.Insets(3, 0, 3, 10);
        pnlSummary.add(lblClientCaption, gridBagConstraints);

        lblClientValue.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblClientValue.setForeground(new java.awt.Color(43, 47, 54));
        lblClientValue.setText("-");
        lblClientValue.setHorizontalAlignment(javax.swing.SwingConstants.RIGHT);
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 3;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.EAST;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(3, 0, 3, 0);
        pnlSummary.add(lblClientValue, gridBagConstraints);

        lblIdentificationCaption.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblIdentificationCaption.setForeground(new java.awt.Color(96, 106, 120));
        lblIdentificationCaption.setText("Cédula / RUC:");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 4;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.insets = new java.awt.Insets(3, 0, 3, 10);
        pnlSummary.add(lblIdentificationCaption, gridBagConstraints);

        lblIdentificationValue.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblIdentificationValue.setForeground(new java.awt.Color(43, 47, 54));
        lblIdentificationValue.setText("-");
        lblIdentificationValue.setHorizontalAlignment(javax.swing.SwingConstants.RIGHT);
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 4;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.EAST;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(3, 0, 3, 0);
        pnlSummary.add(lblIdentificationValue, gridBagConstraints);

        lblOrdersCaption.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblOrdersCaption.setForeground(new java.awt.Color(96, 106, 120));
        lblOrdersCaption.setText("Órdenes:");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 5;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.insets = new java.awt.Insets(3, 0, 3, 10);
        pnlSummary.add(lblOrdersCaption, gridBagConstraints);

        lblOrdersValue.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblOrdersValue.setForeground(new java.awt.Color(43, 47, 54));
        lblOrdersValue.setText("-");
        lblOrdersValue.setHorizontalAlignment(javax.swing.SwingConstants.RIGHT);
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 5;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.EAST;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(3, 0, 3, 0);
        pnlSummary.add(lblOrdersValue, gridBagConstraints);

        sepTotals.setForeground(new java.awt.Color(221, 225, 230));
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 6;
        gridBagConstraints.gridwidth = 2;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.insets = new java.awt.Insets(8, 0, 8, 0);
        pnlSummary.add(sepTotals, gridBagConstraints);

        lblSubtotalCaption.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblSubtotalCaption.setForeground(new java.awt.Color(96, 106, 120));
        lblSubtotalCaption.setText("Subtotal sin IVA:");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 7;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.insets = new java.awt.Insets(3, 0, 3, 10);
        pnlSummary.add(lblSubtotalCaption, gridBagConstraints);

        lblSubtotalValue.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblSubtotalValue.setForeground(new java.awt.Color(43, 47, 54));
        lblSubtotalValue.setText("$0.00");
        lblSubtotalValue.setHorizontalAlignment(javax.swing.SwingConstants.RIGHT);
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 7;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.EAST;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(3, 0, 3, 0);
        pnlSummary.add(lblSubtotalValue, gridBagConstraints);

        lblDiscountCaption.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblDiscountCaption.setForeground(new java.awt.Color(96, 106, 120));
        lblDiscountCaption.setText("Descuento:");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 8;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.insets = new java.awt.Insets(3, 0, 3, 10);
        pnlSummary.add(lblDiscountCaption, gridBagConstraints);

        lblDiscountValue.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblDiscountValue.setForeground(new java.awt.Color(43, 47, 54));
        lblDiscountValue.setText("$0.00");
        lblDiscountValue.setHorizontalAlignment(javax.swing.SwingConstants.RIGHT);
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 8;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.EAST;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(3, 0, 3, 0);
        pnlSummary.add(lblDiscountValue, gridBagConstraints);

        lblWithoutTaxesCaption.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblWithoutTaxesCaption.setForeground(new java.awt.Color(96, 106, 120));
        lblWithoutTaxesCaption.setText("Subtotal sin impuestos:");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 9;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.insets = new java.awt.Insets(3, 0, 3, 10);
        pnlSummary.add(lblWithoutTaxesCaption, gridBagConstraints);

        lblWithoutTaxesValue.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblWithoutTaxesValue.setForeground(new java.awt.Color(43, 47, 54));
        lblWithoutTaxesValue.setText("$0.00");
        lblWithoutTaxesValue.setHorizontalAlignment(javax.swing.SwingConstants.RIGHT);
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 9;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.EAST;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(3, 0, 3, 0);
        pnlSummary.add(lblWithoutTaxesValue, gridBagConstraints);

        lblTaxedCaption.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblTaxedCaption.setForeground(new java.awt.Color(96, 106, 120));
        lblTaxedCaption.setText("Subtotal gravado IVA:");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 10;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.insets = new java.awt.Insets(3, 0, 3, 10);
        pnlSummary.add(lblTaxedCaption, gridBagConstraints);

        lblTaxedValue.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblTaxedValue.setForeground(new java.awt.Color(43, 47, 54));
        lblTaxedValue.setText("$0.00");
        lblTaxedValue.setHorizontalAlignment(javax.swing.SwingConstants.RIGHT);
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 10;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.EAST;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(3, 0, 3, 0);
        pnlSummary.add(lblTaxedValue, gridBagConstraints);

        lblZeroRateCaption.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblZeroRateCaption.setForeground(new java.awt.Color(96, 106, 120));
        lblZeroRateCaption.setText("Subtotal 0 %:");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 11;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.insets = new java.awt.Insets(3, 0, 3, 10);
        pnlSummary.add(lblZeroRateCaption, gridBagConstraints);

        lblZeroRateValue.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblZeroRateValue.setForeground(new java.awt.Color(43, 47, 54));
        lblZeroRateValue.setText("$0.00");
        lblZeroRateValue.setHorizontalAlignment(javax.swing.SwingConstants.RIGHT);
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 11;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.EAST;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(3, 0, 3, 0);
        pnlSummary.add(lblZeroRateValue, gridBagConstraints);

        lblVatCaption.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblVatCaption.setForeground(new java.awt.Color(96, 106, 120));
        lblVatCaption.setText("IVA:");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 12;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.insets = new java.awt.Insets(3, 0, 3, 10);
        pnlSummary.add(lblVatCaption, gridBagConstraints);

        lblVatValue.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblVatValue.setForeground(new java.awt.Color(43, 47, 54));
        lblVatValue.setText("$0.00");
        lblVatValue.setHorizontalAlignment(javax.swing.SwingConstants.RIGHT);
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 12;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.EAST;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(3, 0, 3, 0);
        pnlSummary.add(lblVatValue, gridBagConstraints);

        lblTotalCaption.setFont(new java.awt.Font("Segoe UI", 1, 16)); // NOI18N
        lblTotalCaption.setForeground(new java.awt.Color(43, 47, 54));
        lblTotalCaption.setText("TOTAL:");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 13;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.insets = new java.awt.Insets(8, 0, 8, 10);
        pnlSummary.add(lblTotalCaption, gridBagConstraints);

        lblTotalValue.setFont(new java.awt.Font("Segoe UI", 1, 16)); // NOI18N
        lblTotalValue.setForeground(new java.awt.Color(43, 47, 54));
        lblTotalValue.setText("$0.00");
        lblTotalValue.setHorizontalAlignment(javax.swing.SwingConstants.RIGHT);
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 13;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.EAST;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(8, 0, 8, 0);
        pnlSummary.add(lblTotalValue, gridBagConstraints);

        lblPaymentCaption.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblPaymentCaption.setForeground(new java.awt.Color(96, 106, 120));
        lblPaymentCaption.setText("Forma de pago:");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 14;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.insets = new java.awt.Insets(6, 0, 6, 10);
        pnlSummary.add(lblPaymentCaption, gridBagConstraints);

        cmbPayment.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        cmbPayment.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Efectivo", "Transferencia", "Tarjeta de débito", "Tarjeta de crédito", "Cheque" }));
        cmbPayment.setToolTipText("Forma de pago que se imprime en la factura");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 14;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(6, 0, 6, 0);
        pnlSummary.add(cmbPayment, gridBagConstraints);

        btnIssue.setBackground(new java.awt.Color(78, 122, 98));
        btnIssue.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        btnIssue.setForeground(new java.awt.Color(255, 255, 255));
        btnIssue.setText("Emitir factura");
        btnIssue.setToolTipText("Genera la factura, marca las órdenes como facturadas y la guarda en MongoDB");
        btnIssue.setBorder(javax.swing.BorderFactory.createEmptyBorder(7, 14, 7, 14));
        btnIssue.setBorderPainted(false);
        btnIssue.setContentAreaFilled(false);
        btnIssue.setFocusPainted(false);
        btnIssue.setOpaque(true);
        btnIssue.addActionListener(this::btnIssueActionPerformed);
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 15;
        gridBagConstraints.gridwidth = 2;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.insets = new java.awt.Insets(12, 0, 4, 0);
        pnlSummary.add(btnIssue, gridBagConstraints);

        btnHistory.setBackground(new java.awt.Color(74, 103, 133));
        btnHistory.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        btnHistory.setForeground(new java.awt.Color(255, 255, 255));
        btnHistory.setText("Ver historial de comprobantes");
        btnHistory.setToolTipText("Abre el historial para ver, exportar a PDF o imprimir las facturas emitidas");
        btnHistory.setBorder(javax.swing.BorderFactory.createEmptyBorder(7, 14, 7, 14));
        btnHistory.setBorderPainted(false);
        btnHistory.setContentAreaFilled(false);
        btnHistory.setFocusPainted(false);
        btnHistory.setOpaque(true);
        btnHistory.addActionListener(this::btnHistoryActionPerformed);
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 16;
        gridBagConstraints.gridwidth = 2;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 4, 0);
        pnlSummary.add(btnHistory, gridBagConstraints);

        lblLegalNote.setFont(new java.awt.Font("Segoe UI", 0, 12)); // NOI18N
        lblLegalNote.setForeground(new java.awt.Color(96, 106, 120));
        lblLegalNote.setText("<html>Factura académica: no reemplaza al comprobante electrónico autorizado por el SRI.</html>");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 17;
        gridBagConstraints.gridwidth = 2;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.NORTH;
        gridBagConstraints.weighty = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(10, 0, 0, 0);
        pnlSummary.add(lblLegalNote, gridBagConstraints);

        pnlBody.add(pnlSummary, java.awt.BorderLayout.LINE_END);

        add(pnlBody, java.awt.BorderLayout.CENTER);
    }// </editor-fold>//GEN-END:initComponents

    private void cmbClientActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_cmbClientActionPerformed
        loadOrdersOfSelectedClient();
    }//GEN-LAST:event_cmbClientActionPerformed

    private void btnReloadActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnReloadActionPerformed
        refreshData();
    }//GEN-LAST:event_btnReloadActionPerformed

    private void btnSelectAllActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnSelectAllActionPerformed
        selectAllOrders(true);
    }//GEN-LAST:event_btnSelectAllActionPerformed

    private void btnSelectNoneActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnSelectNoneActionPerformed
        selectAllOrders(false);
    }//GEN-LAST:event_btnSelectNoneActionPerformed

    private void btnIssueActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnIssueActionPerformed
        issueInvoice();
    }//GEN-LAST:event_btnIssueActionPerformed

    private void btnHistoryActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnHistoryActionPerformed
        openHistory();
    }//GEN-LAST:event_btnHistoryActionPerformed

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnHistory;
    private javax.swing.JButton btnIssue;
    private javax.swing.JButton btnReload;
    private javax.swing.JButton btnSelectAll;
    private javax.swing.JButton btnSelectNone;
    private javax.swing.JComboBox<ComboItem> cmbClient;
    private javax.swing.JComboBox<String> cmbPayment;
    private javax.swing.JLabel lblClient;
    private javax.swing.JLabel lblClientCaption;
    private javax.swing.JLabel lblClientValue;
    private javax.swing.JLabel lblDateCaption;
    private javax.swing.JLabel lblDateValue;
    private javax.swing.JLabel lblDescription;
    private javax.swing.JLabel lblDiscountCaption;
    private javax.swing.JLabel lblDiscountValue;
    private javax.swing.JLabel lblIdentificationCaption;
    private javax.swing.JLabel lblIdentificationValue;
    private javax.swing.JLabel lblLegalNote;
    private javax.swing.JLabel lblLinesTitle;
    private javax.swing.JLabel lblNumberCaption;
    private javax.swing.JLabel lblNumberValue;
    private javax.swing.JLabel lblOrdersCaption;
    private javax.swing.JLabel lblOrdersTitle;
    private javax.swing.JLabel lblOrdersValue;
    private javax.swing.JLabel lblPaymentCaption;
    private javax.swing.JLabel lblSubtotalCaption;
    private javax.swing.JLabel lblSubtotalValue;
    private javax.swing.JLabel lblSummaryTitle;
    private javax.swing.JLabel lblTaxedCaption;
    private javax.swing.JLabel lblTaxedValue;
    private javax.swing.JLabel lblTitle;
    private javax.swing.JLabel lblTotalCaption;
    private javax.swing.JLabel lblTotalValue;
    private javax.swing.JLabel lblVatCaption;
    private javax.swing.JLabel lblVatRate;
    private javax.swing.JLabel lblVatValue;
    private javax.swing.JLabel lblWithoutTaxesCaption;
    private javax.swing.JLabel lblWithoutTaxesValue;
    private javax.swing.JLabel lblZeroRateCaption;
    private javax.swing.JLabel lblZeroRateValue;
    private javax.swing.JPanel pnlBody;
    private javax.swing.JPanel pnlClientBar;
    private javax.swing.JPanel pnlHeader;
    private javax.swing.JPanel pnlLinesCard;
    private javax.swing.JPanel pnlMain;
    private javax.swing.JPanel pnlOrderButtons;
    private javax.swing.JPanel pnlOrdersCard;
    private javax.swing.JPanel pnlSummary;
    private javax.swing.JPanel pnlTitles;
    private javax.swing.JScrollPane scrLines;
    private javax.swing.JScrollPane scrOrders;
    private javax.swing.JSeparator sepTotals;
    private javax.swing.JTable tblLines;
    private javax.swing.JTable tblOrders;
    // End of variables declaration//GEN-END:variables
}
