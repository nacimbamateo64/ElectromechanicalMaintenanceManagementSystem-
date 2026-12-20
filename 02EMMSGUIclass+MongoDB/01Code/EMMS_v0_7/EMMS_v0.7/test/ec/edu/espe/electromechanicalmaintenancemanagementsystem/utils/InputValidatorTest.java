package ec.edu.espe.electromechanicalmaintenancemanagementsystem.utils;

import java.math.BigDecimal;
import org.junit.Test;
import static org.junit.Assert.*;

/** Checks of the utils package: e-mail, birth year, cédula/RUC, phone, money and dates. */
public class InputValidatorTest {

    @Test
    public void acceptsCommonEmailAddresses() {
        assertTrue(InputValidator.isValidEmail("ana.torres@espe.edu.ec"));
        assertTrue(InputValidator.isValidEmail("soporte+emms@empresa.com"));
        assertEquals("ana@correo.com", InputValidator.validateEmail("  ANA@correo.com "));
    }

    @Test
    public void rejectsMalformedEmailAddresses() {
        for (String email : new String[]{"ana", "ana@", "@correo.com", "ana@correo", "ana@@correo.com",
            "ana torres@correo.com", "ana..t@correo.com", "ana@correo.c"}) {
            assertFalse(email, InputValidator.isValidEmail(email));
        }
    }

    @Test
    public void optionalEmailMayBeBlank() {
        assertEquals("", InputValidator.validateOptionalEmail("  "));
    }

    @Test(expected = IllegalArgumentException.class)
    public void invalidOptionalEmailIsRejected() {
        InputValidator.validateOptionalEmail("correo-sin-arroba");
    }

    @Test
    public void birthYearWithinTheAllowedAges() {
        assertEquals(1990, InputValidator.validateBirthYear("1990", 18, 75, 2026));
        assertEquals(2008, InputValidator.validateBirthYear("2008", 18, 75, 2026));
        assertEquals(1951, InputValidator.validateBirthYear("1951", 18, 75, 2026));
    }

    @Test
    public void birthYearOutOfRangeIsRejected() {
        for (String year : new String[]{"2009", "1950", "2030", "199", "19a0", "", "02000"}) {
            try {
                InputValidator.validateBirthYear(year, 18, 75, 2026);
                fail("Debió rechazar " + year);
            } catch (IllegalArgumentException expected) {
                assertFalse(expected.getMessage().isBlank());
            }
        }
    }

    @Test
    public void validatesEcuadorianCedula() {
        assertTrue(InputValidator.isValidCedula("1710034065"));
        assertTrue(InputValidator.isValidCedula("0923456784"));
        assertTrue(InputValidator.isValidCedula("3000000012")); // foreign residents (province 30)
        assertFalse(InputValidator.isValidCedula("1710034064")); // wrong check digit
        assertFalse(InputValidator.isValidCedula("2510034065")); // province 25 does not exist
        assertFalse(InputValidator.isValidCedula("1770034065")); // third digit 7
        assertFalse(InputValidator.isValidCedula("171003406"));
    }

    @Test
    public void validatesRucOfPersonsAndCompanies() {
        assertTrue(InputValidator.isValidRuc("1710034065001"));  // natural person
        assertTrue(InputValidator.isValidRuc("1790011674001"));  // private company
        assertTrue(InputValidator.isValidRuc("1760000150001"));  // public institution
        assertFalse(InputValidator.isValidRuc("1710034065000"));
        assertFalse(InputValidator.isValidRuc("1790011675001"));
        assertEquals("", InputValidator.validateOptionalIdentification(""));
        assertEquals("1790011674001", InputValidator.validateOptionalIdentification(" 1790011674001 "));
    }

    @Test(expected = IllegalArgumentException.class)
    public void invalidIdentificationIsRejected() {
        InputValidator.validateOptionalIdentification("12345");
    }

    @Test
    public void validatesPhoneAndNames() {
        assertEquals("0991234567", InputValidator.validatePhone(" 0991234567 "));
        assertEquals("María José O'Neil-Pérez", InputValidator.validatePersonName("María José O'Neil-Pérez", "El nombre"));
        for (String phone : new String[]{"991234567", "09912345678", "1991234567", "09912a4567"}) {
            try {
                InputValidator.validatePhone(phone);
                fail("Debió rechazar " + phone);
            } catch (IllegalArgumentException expected) {
                // ok
            }
        }
    }

    @Test(expected = IllegalArgumentException.class)
    public void namesWithDigitsAreRejected() {
        InputValidator.validatePersonName("R2D2", "El nombre");
    }

    @Test
    public void parsesMoneyWithCommaOrPointAndTwoDecimals() {
        assertEquals(new BigDecimal("12.50"), InputValidator.parseMoney("12,5", "Monto"));
        assertEquals(new BigDecimal("0.00"), InputValidator.parseMoney("", "Monto"));
        assertEquals(new BigDecimal("15.00"), InputValidator.parsePercentage("15", "IVA"));
    }

    @Test
    public void rejectsInvalidMoney() {
        for (String amount : new String[]{"-1", "doce", "1.234", "12.5.0"}) {
            try {
                InputValidator.parseMoney(amount, "Monto");
                fail("Debió rechazar " + amount);
            } catch (IllegalArgumentException expected) {
                // ok
            }
        }
    }

    @Test(expected = IllegalArgumentException.class)
    public void percentageAboveOneHundredIsRejected() {
        InputValidator.parsePercentage("101", "IVA");
    }

    @Test
    public void parsesIntegersInRangeAndDates() {
        assertEquals(5, InputValidator.parseInteger("5", "Cantidad", 1, 10));
        assertEquals(2026, InputValidator.parseDate("2026-12-31", "Fecha").getYear());
        try {
            InputValidator.parseInteger("11", "Cantidad", 1, 10);
            fail();
        } catch (IllegalArgumentException expected) {
            assertTrue(expected.getMessage().contains("entre 1 y 10"));
        }
        try {
            InputValidator.parseDate("31/12/2026", "Fecha");
            fail();
        } catch (IllegalArgumentException expected) {
            assertTrue(expected.getMessage().contains("AAAA-MM-DD"));
        }
    }

    @Test
    public void usernameAndPasswordRules() {
        assertEquals("tecnico.1", InputValidator.validateUsername("Tecnico.1"));
        InputValidator.validatePasswordStrength("Clave2026".toCharArray());
        for (String password : new String[]{"corta1", "solamenteletras", "1234567890"}) {
            try {
                InputValidator.validatePasswordStrength(password.toCharArray());
                fail("Debió rechazar " + password);
            } catch (IllegalArgumentException expected) {
                // ok
            }
        }
    }

    @Test
    public void moneyUtilsRoundsHalfUp() {
        assertEquals(new BigDecimal("2.35"), MoneyUtils.round(new BigDecimal("2.345")));
        assertEquals(new BigDecimal("0.00"), MoneyUtils.round(null));
        assertEquals("$1.50", MoneyUtils.format(new BigDecimal("1.5")));
    }
}
