package ec.edu.espe.electromechanicalmaintenancemanagementsystem.model;

/** Reports available in the Reports module. Financial ones need the financial permission. */
public enum ReportType {
    CLIENTS("Reporte de clientes", false, false),
    EQUIPMENT("Reporte de equipos", false, false),
    WORK_ORDERS("Reporte de órdenes de trabajo", false, true),
    MAINTENANCE("Reporte de mantenimiento", false, true),
    INVENTORY("Reporte de inventario", false, false),
    FINANCIAL("Reporte financiero", true, true),
    CLIENT_ANALYSIS("Análisis de clientes", true, true);

    private final String title;
    private final boolean financial;
    private final boolean usesDates;

    ReportType(String title, boolean financial, boolean usesDates) {
        this.title = title;
        this.financial = financial;
        this.usesDates = usesDates;
    }

    public String getTitle() {
        return title;
    }

    public boolean isFinancial() {
        return financial;
    }

    /** True when the date range filter applies to this report. */
    public boolean usesDates() {
        return usesDates;
    }

    @Override
    public String toString() {
        return title;
    }
}
