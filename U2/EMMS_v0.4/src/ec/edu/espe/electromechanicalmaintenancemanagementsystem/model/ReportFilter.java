package ec.edu.espe.electromechanicalmaintenancemanagementsystem.model;

import java.time.LocalDate;
import java.util.Locale;

/** Filters chosen by the user: date range, status and free text. Empty values mean "all". */
public class ReportFilter {
    public static final String ALL = "Todos";

    private final LocalDate from;
    private final LocalDate to;
    private final String status;
    private final String text;

    public ReportFilter(LocalDate from, LocalDate to, String status, String text) {
        if (from != null && to != null && from.isAfter(to)) {
            throw new IllegalArgumentException("La fecha inicial no puede ser posterior a la fecha final.");
        }
        this.from = from;
        this.to = to;
        this.status = status == null || status.isBlank() ? ALL : status;
        this.text = text == null ? "" : text.trim();
    }

    public static ReportFilter none() {
        return new ReportFilter(null, null, ALL, "");
    }

    public LocalDate getFrom() {
        return from;
    }

    public LocalDate getTo() {
        return to;
    }

    public String getStatus() {
        return status;
    }

    public String getText() {
        return text;
    }

    /** ISO date inside the range (an empty or invalid date only passes when there is no range). */
    public boolean acceptsDate(String isoDate) {
        if (from == null && to == null) {
            return true;
        }
        try {
            LocalDate date = LocalDate.parse(isoDate.substring(0, 10));
            return (from == null || !date.isBefore(from)) && (to == null || !date.isAfter(to));
        } catch (RuntimeException exception) {
            return false;
        }
    }

    public boolean acceptsStatus(String value) {
        return ALL.equalsIgnoreCase(status) || status.equalsIgnoreCase(value);
    }

    /** True when any of the values contains the search text (case-insensitive). */
    public boolean acceptsText(Object... values) {
        if (text.isEmpty()) {
            return true;
        }
        String term = text.toLowerCase(Locale.ROOT);
        for (Object value : values) {
            if (value != null && String.valueOf(value).toLowerCase(Locale.ROOT).contains(term)) {
                return true;
            }
        }
        return false;
    }

    /** Human readable description printed in the PDF. */
    public String describe() {
        StringBuilder builder = new StringBuilder();
        builder.append("Desde: ").append(from == null ? "inicio" : from)
                .append("   Hasta: ").append(to == null ? "hoy" : to)
                .append("   Estado: ").append(status)
                .append("   Búsqueda: ").append(text.isEmpty() ? "(ninguna)" : "\"" + text + "\"");
        return builder.toString();
    }
}
