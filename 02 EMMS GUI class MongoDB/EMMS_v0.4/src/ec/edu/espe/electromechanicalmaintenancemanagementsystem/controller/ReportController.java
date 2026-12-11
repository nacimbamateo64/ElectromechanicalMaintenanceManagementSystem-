package ec.edu.espe.electromechanicalmaintenancemanagementsystem.controller;

import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.*;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import java.time.LocalDate;

/** Generates the reports (with permissions) and records every exported report in MongoDB. */
public class ReportController extends BaseController {

    public ReportController(AppContext context) {
        super(context);
    }

    public boolean canView(ReportType type) {
        return context.can(type.isFinancial() ? Permission.VIEW_FINANCIAL_REPORTS : Permission.VIEW_OPERATIONAL_REPORTS);
    }

    public List<ReportType> getAvailableReports() {
        List<ReportType> types = new ArrayList<>();
        for (ReportType type : ReportType.values()) {
            if (canView(type)) {
                types.add(type);
            }
        }
        return types;
    }

    public ReportDocument generate(ReportType type, ReportFilter filter) {
        if (!canView(type)) {
            throw new PermissionDeniedException(type.isFinancial() ? Permission.VIEW_FINANCIAL_REPORTS
                    : Permission.VIEW_OPERATIONAL_REPORTS);
        }
        ReportDocument document = new ReportGenerator(state()).generate(type, filter);
        document.setGeneratedBy(context.getCurrentUser().getDisplayName());
        document.setDocumentNumber("RPT-" + BillingController.timestamp());
        return document;
    }

    /** Saves a record of the exported/printed report in the "reports" collection. */
    public void registerReport(ReportDocument document, String action) {
        Report report = new Report(state().nextReportId(), document.getTitle(), LocalDate.now().toString(),
                action + " " + document.getDocumentNumber() + " por " + document.getGeneratedBy() + " - "
                + document.getRows().size() + " registros. " + document.getFilterDescription());
        state().reports.add(report);
        persist(() -> store().saveReport(report, 0));
    }
}
