package ec.edu.espe.electromechanicalmaintenancemanagementsystem.model;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marks a getter that must NOT become a column of the legacy CSV export (CsvExporter),
 * so the CSV format used by the console version stays exactly the same.
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface CsvIgnore {
}
