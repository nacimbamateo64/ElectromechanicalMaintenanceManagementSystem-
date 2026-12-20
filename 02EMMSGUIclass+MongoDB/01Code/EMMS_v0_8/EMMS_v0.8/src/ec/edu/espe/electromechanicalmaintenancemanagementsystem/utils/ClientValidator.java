package ec.edu.espe.electromechanicalmaintenancemanagementsystem.utils;

/**
 * Checks of the data of a client (and of the names of technicians). Each method throws
 * IllegalArgumentException with a message ready to show on screen; the individual checks
 * live in InputValidator.
 *
 * @author Nacimba Mateo, Group5, @ESPE
 */
public final class ClientValidator {

    private ClientValidator() {
    }

    /** Mandatory data of a client: name, phone and address. */
    public static void validate(String name, String contactInfo, String address) {
        validateName(name);
        validatePhone(contactInfo);
        validateAddress(address);
    }

    /** Mandatory data plus the optional identification (cédula/RUC) and e-mail used on invoices. */
    public static void validate(String name, String contactInfo, String address, String identification, String email) {
        validate(name, contactInfo, address);
        InputValidator.validateOptionalIdentification(identification);
        InputValidator.validateOptionalEmail(email);
    }

    public static void validateName(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("El nombre no puede estar vacío.");
        }
        InputValidator.validatePersonName(name, "El nombre");
    }

    public static void validatePhone(String contactInfo) {
        if (contactInfo == null || contactInfo.isBlank()) {
            throw new IllegalArgumentException("El contacto no puede estar vacío.");
        }
        InputValidator.validatePhone(contactInfo);
    }

    public static void validateAddress(String address) {
        InputValidator.requireText(address, "La dirección", 200);
    }
}
