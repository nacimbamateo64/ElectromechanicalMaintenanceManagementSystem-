package ec.edu.espe.electromechanicalmaintenancemanagementsystem.controller;

import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.Client;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.Identifiable;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.MaintenanceHistory;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.PersistenceStore;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.Report;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.SystemState;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.WorkOrder;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class ReportController {

    public static final String TYPE_ORDERS = "Órdenes de trabajo";
    public static final String TYPE_MAINTENANCE = "Mantenimiento";
    public static final String TYPE_CLIENTS = "Clientes";
    public static final String[] TYPES = {TYPE_ORDERS, TYPE_MAINTENANCE, TYPE_CLIENTS};

  
    public static final class ReportData {
        private final String[] header;
        private final List<String[]> rows;

        ReportData(String[] header, List<String[]> rows) {
            this.header = header;
            this.rows = rows;
        }

        public String[] getHeader() {
            return header;
        }

        public List<String[]> getRows() {
            return rows;
        }
    }

  
    private static final Pattern CONTENT = Pattern.compile("Periodo: (\\S+) a (\\S+) \\| Registros: (\\d+)");
    private static final String NO_LIMIT = "-";

    private final SystemState state;
    private final PersistenceStore dataStore;

    public ReportController(SystemState state, PersistenceStore dataStore) {
        this.state = state;
        this.dataStore = dataStore;
    }

    /** CREATE: valida, genera el reporte con los datos actuales y lo guarda. */
    public Report createReport(String type, String fromText, String toText) {
        LocalDate[] range = validate(type, fromText, toText);
        Report report = new Report(state.nextReportId(), type, LocalDate.now().toString(),
                buildContent(type, range[0], range[1]));
        state.reports.add(report);
        dataStore.save(state);
        return report;
    }

    /** UPDATE: vuelve a generar el reporte con el nuevo tipo y periodo (mantiene el ID). */
    public Report updateReport(int reportId, String type, String fromText, String toText) {
        Report report = findReport(reportId);
        LocalDate[] range = validate(type, fromText, toText);
        report.setReportType(type);
        report.setGeneratedDate(LocalDate.now().toString());
        report.setDataContent(buildContent(type, range[0], range[1]));
        dataStore.save(state);
        return report;
    }

    /** DELETE: quita el reporte guardado (no borra ningún dato de origen). */
    public void deleteReport(int reportId) {
        state.reports.remove(findReport(reportId));
        dataStore.save(state);
    }

    public List<Report> getAllReports() {
        return new ArrayList<>(state.reports);
    }

    /** FIND: vacío devuelve todos; si no, busca por ID, tipo, fecha o contenido. */
    public List<Report> findReports(String term) {
        if (term == null || term.trim().isEmpty()) {
            return getAllReports();
        }
        String normalized = term.trim();
        List<Report> found = new ArrayList<>();
        for (Report report : state.reports) {
            if (String.valueOf(report.getReportId()).equals(normalized)
                    || containsIgnoreCase(report.getReportType(), normalized)
                    || containsIgnoreCase(report.getGeneratedDate(), normalized)
                    || report.contentMentions(normalized)) {
                found.add(report);
            }
        }
        return found;
    }

    public String fromOf(Report report) {
        return boundOf(report, 1);
    }

    public String toOf(Report report) {
        return boundOf(report, 2);
    }

    /** true si el reporte lo generó esta pantalla; los antiguos (p. ej. "Work order") no tienen periodo ni conteo. */
    public boolean isGenerated(Report report) {
        return CONTENT.matcher(report.getDataContent() == null ? "" : report.getDataContent()).find();
    }

    public String periodOf(Report report) {
        if (!isGenerated(report)) {
            return "Generado el " + report.getGeneratedDate();
        }
        String from = fromOf(report);
        String to = toOf(report);
        if (from.isEmpty() && to.isEmpty()) {
            return "Todo el historial";
        }
        return (from.isEmpty() ? "…" : from) + " a " + (to.isEmpty() ? "…" : to);
    }

    public int recordsOf(Report report) {
        Matcher matcher = CONTENT.matcher(report.getDataContent() == null ? "" : report.getDataContent());
        return matcher.find() ? Integer.parseInt(matcher.group(3)) : 0;
    }

    /** Datos del reporte, calculados otra vez con la información actual del sistema. */
    public ReportData dataFor(Report report) {
        if (!isGenerated(report)) { // reporte antiguo: se muestra tal cual está guardado
            List<String[]> rows = new ArrayList<>();
            rows.add(new String[]{String.valueOf(report.getReportId()), nullToEmpty(report.getReportType()),
                nullToEmpty(report.getGeneratedDate()), nullToEmpty(report.getDataContent())});
            return new ReportData(new String[]{"ID", "Tipo", "Fecha de generación", "Contenido"}, rows);
        }
        return buildData(report.getReportType(), parseDate(fromOf(report)), parseDate(toOf(report)));
    }

    /** Exporta a CSV o TXT (UTF-8 con BOM para que Excel respete las tildes). */
    public void export(Report report, Path target, String format) throws IOException {
        ReportData data = dataFor(report);
        boolean csv = "CSV".equalsIgnoreCase(format);
        StringBuilder out = new StringBuilder("\uFEFF");
        appendLine(out, data.getHeader(), csv);
        for (String[] row : data.getRows()) {
            appendLine(out, row, csv);
        }
        Files.write(target, out.toString().getBytes(StandardCharsets.UTF_8));
    }

    // ------------------------------------------------------------ ayudas internas

    private Report findReport(int reportId) {
        return Identifiable.findById(state.reports, reportId)
                .orElseThrow(() -> new IllegalArgumentException("El reporte seleccionado ya no existe."));
    }

    private LocalDate[] validate(String type, String fromText, String toText) {
        boolean known = false;
        for (String knownType : TYPES) {
            known |= knownType.equals(type);
        }
        if (!known) {
            throw new IllegalArgumentException("Seleccione un tipo de reporte.");
        }
        LocalDate from = parseDate(fromText);
        LocalDate to = parseDate(toText);
        if (from != null && to != null && from.isAfter(to)) {
            throw new IllegalArgumentException("La fecha inicial no puede ser posterior a la fecha final.");
        }
        return new LocalDate[]{from, to};
    }

    /** Vacío o "-" significa sin límite; cualquier otro texto debe ser AAAA-MM-DD. */
    private static LocalDate parseDate(String text) {
        if (text == null || text.trim().isEmpty() || NO_LIMIT.equals(text.trim())) {
            return null;
        }
        try {
            return LocalDate.parse(text.trim());
        } catch (DateTimeParseException exception) {
            throw new IllegalArgumentException("Fecha inválida «" + text.trim()
                    + "». Use el formato AAAA-MM-DD (ejemplo: 2026-11-30).");
        }
    }

    private String buildContent(String type, LocalDate from, LocalDate to) {
        int records = buildData(type, from, to).getRows().size();
        return "Periodo: " + (from == null ? NO_LIMIT : from) + " a " + (to == null ? NO_LIMIT : to)
                + " | Registros: " + records;
    }

    private String boundOf(Report report, int group) {
        Matcher matcher = CONTENT.matcher(report.getDataContent() == null ? "" : report.getDataContent());
        if (!matcher.find()) {
            return "";
        }
        String value = matcher.group(group);
        return NO_LIMIT.equals(value) ? "" : value;
    }

    private ReportData buildData(String type, LocalDate from, LocalDate to) {
        List<String[]> rows = new ArrayList<>();
        if (TYPE_ORDERS.equals(type)) {
            for (WorkOrder order : state.orders) {
                if (inRange(order.getCreationDate(), from, to)) {
                    rows.add(new String[]{String.valueOf(order.getWorkOrderId()), nullToEmpty(order.getDescription()),
                        nullToEmpty(order.getPriority()), nullToEmpty(order.getStatus()),
                        nullToEmpty(order.getCreationDate()), String.format(Locale.US, "%.2f", order.getPrice())});
                }
            }
            return new ReportData(new String[]{"ID", "Descripción", "Prioridad", "Estado", "Fecha", "Precio"}, rows);
        }
        if (TYPE_MAINTENANCE.equals(type)) {
            for (MaintenanceHistory history : state.histories) {
                if (inRange(history.getMaintenanceDate(), from, to)) {
                    rows.add(new String[]{String.valueOf(history.getHistoryId()), nullToEmpty(history.getMaintenanceDate()),
                        nullToEmpty(history.getMaintenanceType()), nullToEmpty(history.getDescription())});
                }
            }
            return new ReportData(new String[]{"ID", "Fecha", "Tipo", "Descripción"}, rows);
        }
        // Los clientes no tienen fecha, por eso el periodo no los filtra.
        for (Client client : state.clients) {
            rows.add(new String[]{String.valueOf(client.getClientId()), nullToEmpty(client.getName()),
                nullToEmpty(client.getContactInfo()), nullToEmpty(client.getAddress()),
                String.valueOf(client.countEquipment())});
        }
        return new ReportData(new String[]{"ID", "Nombre", "Contacto", "Dirección", "Equipos"}, rows);
    }

    private static boolean inRange(String dateText, LocalDate from, LocalDate to) {
        if (from == null && to == null) {
            return true;
        }
        try {
            LocalDate date = LocalDate.parse(dateText);
            return (from == null || !date.isBefore(from)) && (to == null || !date.isAfter(to));
        } catch (DateTimeParseException | NullPointerException exception) {
            return false;
        }
    }

    private static void appendLine(StringBuilder out, String[] cells, boolean csv) {
        for (int i = 0; i < cells.length; i++) {
            if (i > 0) {
                out.append(csv ? "," : "\t");
            }
            out.append(csv ? "\"" + cells[i].replace("\"", "\"\"") + "\"" : cells[i].replace('\t', ' ').replace('\n', ' '));
        }
        out.append("\r\n");
    }

    private static String nullToEmpty(String value) {
        return value == null ? "" : value;
    }

    private static boolean containsIgnoreCase(String text, String term) {
        return text != null && text.toLowerCase(Locale.ROOT).contains(term.toLowerCase(Locale.ROOT));
    }
}
