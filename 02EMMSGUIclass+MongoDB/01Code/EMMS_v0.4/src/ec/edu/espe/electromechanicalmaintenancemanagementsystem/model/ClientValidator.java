/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package ec.edu.espe.electromechanicalmaintenancemanagementsystem.model;

/**
 *
 * @author Nacimba Mateo, Group5, @ESPE
 */
/** Validation rules for client data. Each method throws IllegalArgumentException with a message ready to show on screen. */
public final class ClientValidator {
    private static final String NAME_PATTERN = "[\\p{L}][\\p{L} .'-]*";
    private static final String PHONE_PATTERN = "0[0-9]{9}";

    private ClientValidator() {
    }

    public static void validate(String name, String contactInfo, String address) {
        validateName(name);
        validatePhone(contactInfo);
        validateAddress(address);
    }

    public static void validateName(String name) {
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("El nombre no puede estar vacío.");
        }
        if (!name.trim().matches(NAME_PATTERN)) {
            throw new IllegalArgumentException("Use solo letras. Se permiten espacios, tildes, apóstrofes y guiones.");
        }
    }

    public static void validatePhone(String contactInfo) {
        if (contactInfo == null || contactInfo.trim().isEmpty()) {
            throw new IllegalArgumentException("El contacto no puede estar vacío.");
        }
        if (!contactInfo.trim().matches(PHONE_PATTERN)) {
            throw new IllegalArgumentException("El teléfono debe tener exactamente 10 dígitos y empezar con 0.");
        }
    }

    public static void validateAddress(String address) {
        if (address == null || address.trim().isEmpty()) {
            throw new IllegalArgumentException("La dirección no puede estar vacía.");
        }
    }
}