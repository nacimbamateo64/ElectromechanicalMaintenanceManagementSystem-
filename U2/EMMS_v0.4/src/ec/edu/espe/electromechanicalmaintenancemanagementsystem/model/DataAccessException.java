package ec.edu.espe.electromechanicalmaintenancemanagementsystem.model;

/**
 * Thrown when MongoDB Atlas cannot be reached or a read/write fails.
 * The message is written in Spanish so the view can show it directly.
 */
public class DataAccessException extends RuntimeException {

    public DataAccessException(String message, Throwable cause) {
        super(message, cause);
    }

    public DataAccessException(String message) {
        super(message);
    }
}
