package ec.edu.espe.electromechanicalmaintenancemanagementsystem.testutils;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public class TestData {

    /**
     * Data set of the parameterised tests: set25, set75 (default, with intentional failures in the
     * rows marked X) or set100. It can be chosen with -Demms.testdata=set100
     * (in Ant: -Dtest-sys-prop.emms.testdata=set100).
     */
    public static final String DATA_SET = System.getProperty("emms.testdata", "set75");

    public static String[] row(String fileName, int caseNumber) {
        Path file = Path.of("testdata", DATA_SET, fileName);
        try {
            List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);
            for (int i = 1; i < lines.size(); i++) {
                String[] fields = lines.get(i).split(";", -1);
                if (fields[0].trim().equals(String.valueOf(caseNumber))) return fields;
            }
        } catch (IOException e) {
            throw new IllegalStateException("Could not read " + file.toAbsolutePath() + ": " + e.getMessage(), e);
        }
        throw new IllegalStateException("Case " + caseNumber + " not found in " + file);
    }
}
