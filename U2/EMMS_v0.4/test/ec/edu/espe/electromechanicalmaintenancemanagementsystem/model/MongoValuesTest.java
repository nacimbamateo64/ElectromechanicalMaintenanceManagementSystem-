package ec.edu.espe.electromechanicalmaintenancemanagementsystem.model;

import java.math.BigDecimal;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.bson.types.Decimal128;
import org.junit.Test;
import static org.junit.Assert.*;

/** Values imported with mongoimport (Int32/Int64/Double/Decimal128/Date) are read correctly. */
public class MongoValuesTest {

    @Test
    public void readsNumbersOfAnyBsonType() {
        Map<String, Object> document = new LinkedHashMap<>();
        document.put("int", 7);
        document.put("long", 8L);
        document.put("double", 9.0);
        document.put("decimal", new Decimal128(new BigDecimal("10.00")));
        assertEquals(7, MongoValues.integer(document, "int", 0));
        assertEquals(8, MongoValues.integer(document, "long", 0));
        assertEquals(9, MongoValues.integer(document, "double", 0));
        assertEquals(10, MongoValues.integer(document, "decimal", 0));
        assertEquals(-1, MongoValues.integer(document, "missing", -1));
    }

    @Test
    public void readsMoneyAsBigDecimalWithTwoDecimals() {
        Map<String, Object> document = new LinkedHashMap<>();
        document.put("a", new Decimal128(new BigDecimal("85.5")));
        document.put("b", 12.345);
        assertEquals(new BigDecimal("85.50"), MongoValues.decimal(document, "a"));
        assertEquals(new BigDecimal("12.35"), MongoValues.decimal(document, "b"));
        assertEquals(new BigDecimal("0.00"), MongoValues.decimal(document, "none"));
    }

    @Test
    public void readsDatesStoredAsDateOrText() {
        Map<String, Object> document = new LinkedHashMap<>();
        document.put("date", MongoValues.toDate("2026-10-20"));
        document.put("text", "2026-11-05T00:00:00Z");
        assertTrue(document.get("date") instanceof Date);
        assertEquals("2026-10-20", MongoValues.date(document, "date"));
        assertEquals("2026-11-05", MongoValues.date(document, "text"));
    }

    @Test
    public void readsIdLists() {
        Map<String, Object> document = new LinkedHashMap<>();
        document.put("ids", List.of(1, 2L, 3.0));
        assertEquals(List.of(1, 2, 3), MongoValues.integerList(document, "ids"));
    }

    @Test
    public void clusterDescriptionNeverShowsCredentials() {
        System.setProperty(MongoConnection.SYSTEM_PROPERTY, "mongodb+srv://user:secret@cluster0.example.mongodb.net/?retryWrites=true");
        try {
            assertEquals("cluster0.example.mongodb.net", MongoConnection.describeCluster());
        } finally {
            System.clearProperty(MongoConnection.SYSTEM_PROPERTY);
        }
    }
}
