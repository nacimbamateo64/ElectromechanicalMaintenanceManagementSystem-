package ec.edu.espe.electromechanicalmaintenancemanagementsystem.utils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.Year;
import java.time.format.DateTimeParseException;
import java.util.regex.Pattern;

/**
 * Checks of the data typed by the user. Every method throws IllegalArgumentException with a
 * Spanish message ready to be shown on screen, so the windows and controllers only call them.
 * This class has no dependencies on the model, the controllers or Swing.
 */
public final class InputValidator {
    /** Letters (with accents and ñ), spaces, dots, apostrophes and hyphens. */
    private static final Pattern PERSON_NAME = Pattern.compile("\\p{L}[\\p{L} .'-]*");
    /** Ecuadorian phone: 10 digits starting with 0 (mobile 09..., landline 02..07...). */
    private static final Pattern PHONE = Pattern.compile("0\\d{9}");
    /** Practical e-mail check: local part, one @, domain with at least one dot and a 2+ letter TLD. */
    private static final Pattern EMAIL = Pattern.compile(
            "[A-Za-z0-9](?:[A-Za-z0-9._%+-]{0,62}[A-Za-z0-9])?@(?:[A-Za-z0-9](?:[A-Za-z0-9-]{0,61}[A-Za-z0-9])?\\.)+[A-Za-z]{2,24}");
    private static final Pattern USERNAME = Pattern.compile("[a-z0-9._-]{3,20}");
    private static final Pattern DIGITS = Pattern.compile("\\d+");
    private static final int NUMBER_OF_PROVINCES = 24;
    private static final int FOREIGN_RESIDENTS_PROVINCE = 30;
    private static final BigDecimal ONE_HUNDRED = new BigDecimal("100");

    private InputValidator() {
    }

    // ------------------------------------------------------------------ text

    /** The text is mandatory; returns it trimmed. */
    public static String requireText(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " no puede estar vacío.");
        }
        return value.trim();
    }

    /** Mandatory text with a maximum length. */
    public static String requireText(String value, String field, int maxLength) {
        String text = requireText(value, field);
        if (text.length() > maxLength) {
            throw new IllegalArgumentException(field + " no puede tener más de " + maxLength + " caracteres.");
        }
        return text;
    }

    /** Name of a person: only letters, spaces, accents, apostrophes and hyphens. */
    public static String validatePersonName(String value, String field) {
        String name = requireText(value, field, 100);
        if (!PERSON_NAME.matcher(name).matches()) {
            throw new IllegalArgumentException(field + ": use solo letras. Se permiten espacios, tildes, apóstrofes y guiones.");
        }
        return name;
    }

    // ------------------------------------------------------------------ contact data

    public static String validatePhone(String value) {
        String phone = requireText(value, "El teléfono");
        if (!PHONE.matcher(phone).matches()) {
            throw new IllegalArgumentException("El teléfono debe tener exactamente 10 dígitos y empezar con 0.");
        }
        return phone;
    }

    public static boolean isValidEmail(String value) {
        return value != null && value.trim().length() <= 254 && EMAIL.matcher(value.trim()).matches()
                && !value.contains("..");
    }

    /** Mandatory e-mail address; returns it trimmed and in lower case. */
    public static String validateEmail(String value) {
        String email = requireText(value, "El correo electrónico");
        if (!isValidEmail(email)) {
            throw new IllegalArgumentException("El correo electrónico no es válido (ejemplo: nombre@dominio.com).");
        }
        return email.toLowerCase();
    }

    /** Optional e-mail: blank returns "", otherwise it must be valid. */
    public static String validateOptionalEmail(String value) {
        return value == null || value.isBlank() ? "" : validateEmail(value);
    }

    // ------------------------------------------------------------------ Ecuadorian identification

    /**
     * Ecuadorian cédula: 10 digits, province 01-24 (or 30 for foreigners), third digit 0-5
     * and the "módulo 10" check digit.
     */
    public static boolean isValidCedula(String value) {
        if (value == null) {
            return false;
        }
        String id = value.trim();
        if (id.length() != 10 || !DIGITS.matcher(id).matches()) {
            return false;
        }
        int province = Integer.parseInt(id.substring(0, 2));
        if ((province < 1 || province > NUMBER_OF_PROVINCES) && province != FOREIGN_RESIDENTS_PROVINCE) {
            return false;
        }
        if (id.charAt(2) - '0' > 5) {
            return false;
        }
        int sum = 0;
        for (int i = 0; i < 9; i++) {
            int digit = id.charAt(i) - '0';
            int product = i % 2 == 0 ? digit * 2 : digit;
            sum += product > 9 ? product - 9 : product;
        }
        int checkDigit = (10 - sum % 10) % 10;
        return checkDigit == id.charAt(9) - '0';
    }

    public static String validateCedula(String value) {
        String id = requireText(value, "La cédula");
        if (!isValidCedula(id)) {
            throw new IllegalArgumentException("La cédula no es válida: debe tener 10 dígitos y un dígito verificador correcto.");
        }
        return id;
    }

    /**
     * RUC: 13 digits ending in 001 or higher. Natural persons (third digit 0-5) use a valid cédula;
     * companies (third digit 6 = public, 9 = private) use the "módulo 11" check digit.
     */
    public static boolean isValidRuc(String value) {
        if (value == null) {
            return false;
        }
        String ruc = value.trim();
        if (ruc.length() != 13 || !DIGITS.matcher(ruc).matches()) {
            return false;
        }
        int third = ruc.charAt(2) - '0';
        if (third <= 5) {
            return isValidCedula(ruc.substring(0, 10)) && Integer.parseInt(ruc.substring(10)) > 0;
        }
        int province = Integer.parseInt(ruc.substring(0, 2));
        if (province < 1 || province > NUMBER_OF_PROVINCES) {
            return false;
        }
        if (third == 9) {
            return Integer.parseInt(ruc.substring(10)) > 0
                    && moduloElevenCheck(ruc, new int[] {4, 3, 2, 7, 6, 5, 4, 3, 2}, 9);
        }
        if (third == 6) {
            return Integer.parseInt(ruc.substring(9)) > 0
                    && moduloElevenCheck(ruc, new int[] {3, 2, 7, 6, 5, 4, 3, 2}, 8);
        }
        return false;
    }

    private static boolean moduloElevenCheck(String ruc, int[] weights, int checkPosition) {
        int sum = 0;
        for (int i = 0; i < weights.length; i++) {
            sum += (ruc.charAt(i) - '0') * weights[i];
        }
        int remainder = sum % 11;
        int checkDigit = remainder == 0 ? 0 : 11 - remainder;
        return checkDigit < 10 && checkDigit == ruc.charAt(checkPosition) - '0';
    }

    /** Optional cédula (10 digits) or RUC (13 digits): blank returns "". */
    public static String validateOptionalIdentification(String value) {
        if (value == null || value.isBlank()) {
            return "";
        }
        String id = value.trim();
        if (id.length() == 10 && isValidCedula(id)) {
            return id;
        }
        if (id.length() == 13 && isValidRuc(id)) {
            return id;
        }
        throw new IllegalArgumentException("La identificación debe ser una cédula (10 dígitos) o un RUC (13 dígitos) válidos.");
    }

    // ------------------------------------------------------------------ numbers and dates

    /** Whole number typed by the user, between min and max (both included). */
    public static int parseInteger(String value, String field, int min, int max) {
        String text = requireText(value, field);
        int number;
        try {
            number = Integer.parseInt(text);
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException(field + " debe ser un número entero.");
        }
        if (number < min || number > max) {
            throw new IllegalArgumentException(field + " debe estar entre " + min + " y " + max + ".");
        }
        return number;
    }

    /**
     * Year of birth of a person who must be between minAge and maxAge years old this year
     * (for example 18 and 75 for a technician).
     */
    public static int validateBirthYear(String value, int minAge, int maxAge) {
        return validateBirthYear(value, minAge, maxAge, Year.now().getValue());
    }

    /** Same rule with an explicit current year (used by the unit tests). */
    public static int validateBirthYear(String value, int minAge, int maxAge, int currentYear) {
        String text = requireText(value, "El año de nacimiento");
        if (!DIGITS.matcher(text).matches() || text.length() != 4) {
            throw new IllegalArgumentException("El año de nacimiento debe tener 4 dígitos (ejemplo: 1995).");
        }
        int year = Integer.parseInt(text);
        if (year > currentYear) {
            throw new IllegalArgumentException("El año de nacimiento no puede ser posterior a " + currentYear + ".");
        }
        int age = currentYear - year;
        if (age < minAge || age > maxAge) {
            throw new IllegalArgumentException("El año de nacimiento debe estar entre " + (currentYear - maxAge)
                    + " y " + (currentYear - minAge) + " (edad de " + minAge + " a " + maxAge + " años).");
        }
        return year;
    }

    /** Date in yyyy-MM-dd format. */
    public static LocalDate parseDate(String value, String field) {
        String text = requireText(value, field);
        try {
            return LocalDate.parse(text);
        } catch (DateTimeParseException exception) {
            throw new IllegalArgumentException(field + " debe tener el formato AAAA-MM-DD (ejemplo: 2026-12-31).");
        }
    }

    /** Date that cannot be in the past (for example the date of a scheduled maintenance). */
    public static LocalDate parseFutureOrTodayDate(String value, String field) {
        LocalDate date = parseDate(value, field);
        if (date.isBefore(LocalDate.now())) {
            throw new IllegalArgumentException(field + " no puede ser una fecha pasada.");
        }
        return date;
    }

    /** Amount of money typed by the user ("12.5" or "12,5"); blank means 0.00. Never negative. */
    public static BigDecimal parseMoney(String value, String field) {
        if (value == null || value.isBlank()) {
            return MoneyUtils.ZERO;
        }
        BigDecimal amount;
        try {
            amount = new BigDecimal(value.trim().replace(',', '.'));
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException(field + " debe ser un número válido (ejemplo: 12.50).");
        }
        if (amount.signum() < 0) {
            throw new IllegalArgumentException(field + " no puede ser negativo.");
        }
        if (amount.stripTrailingZeros().scale() > 2) {
            throw new IllegalArgumentException(field + " admite como máximo 2 decimales.");
        }
        return MoneyUtils.round(amount);
    }

    /** Percentage between 0 and 100 (for example the VAT rate). */
    public static BigDecimal parsePercentage(String value, String field) {
        BigDecimal rate = parseMoney(value, field);
        if (rate.compareTo(ONE_HUNDRED) > 0) {
            throw new IllegalArgumentException(field + " no puede ser mayor que 100 %.");
        }
        return rate;
    }

    // ------------------------------------------------------------------ accounts

    public static String validateUsername(String value) {
        String name = requireText(value, "El usuario").toLowerCase();
        if (!USERNAME.matcher(name).matches()) {
            throw new IllegalArgumentException("El usuario debe tener de 3 a 20 caracteres: letras minúsculas, números, punto, guion o guion bajo.");
        }
        return name;
    }

    /** At least 8 characters combining letters and digits (same rule as v0.4). */
    public static char[] validatePasswordStrength(char[] password) {
        if (password == null || password.length < 8) {
            throw new IllegalArgumentException("La contraseña debe tener al menos 8 caracteres.");
        }
        boolean letter = false;
        boolean digit = false;
        for (char character : password) {
            letter |= Character.isLetter(character);
            digit |= Character.isDigit(character);
        }
        if (!letter || !digit) {
            throw new IllegalArgumentException("La contraseña debe combinar letras y números.");
        }
        return password;
    }
}
