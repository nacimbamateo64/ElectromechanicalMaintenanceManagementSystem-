package ec.edu.espe.electromechanicalmaintenancemanagementsystem.utils;

import java.text.Normalizer;
import java.util.Locale;

/** Compares names the way a person does: ignoring case, accents and extra spaces. */
public final class TextNormalizer {

    private TextNormalizer() {
    }

    public static String normalize(String text) {
        if (text == null) {
            return "";
        }
        String noAccents = Normalizer.normalize(text, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return noAccents.trim().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
    }

    public static boolean sameName(String first, String second) {
        return normalize(first).equals(normalize(second));
    }

    public static boolean isOneOf(String value, String[] allowed) {
        for (String option : allowed) {
            if (option.equals(value)) {
                return true;
            }
        }
        return false;
    }
}
