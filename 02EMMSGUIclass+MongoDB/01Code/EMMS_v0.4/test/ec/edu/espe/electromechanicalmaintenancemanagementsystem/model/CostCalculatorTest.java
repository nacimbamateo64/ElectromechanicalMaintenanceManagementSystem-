package ec.edu.espe.electromechanicalmaintenancemanagementsystem.model;

import java.math.BigDecimal;
import java.util.List;
import org.junit.Test;
import static org.junit.Assert.*;

/** Price calculation: parts, subtotal, discount, tax and rounding to 2 decimals (BigDecimal). */
public class CostCalculatorTest {

    private static BigDecimal money(String value) {
        return new BigDecimal(value);
    }

    @Test
    public void calculatesEveryStepOfTheFormula() {
        List<PartUsage> parts = List.of(new PartUsage(1, "Rodamiento", 2, money("8.50")),
                new PartUsage(2, "Grasa", 1, money("6.75")));
        CostSummary summary = CostCalculator.calculate(money("55.00"), money("10.00"), parts, money("5.00"), money("15"));
        assertEquals(money("23.75"), summary.getPartsCost());
        assertEquals(money("88.75"), summary.getSubtotal());
        assertEquals(money("83.75"), summary.getTaxableBase());
        assertEquals(money("12.56"), summary.getTax());
        assertEquals(money("96.31"), summary.getTotal());
    }

    @Test
    public void withoutTaxTheTotalIsTheTaxableBase() {
        CostSummary summary = CostCalculator.calculate(money("40.00"), BigDecimal.ZERO, List.of(), money("10.00"), BigDecimal.ZERO);
        assertEquals(money("30.00"), summary.getTotal());
        assertEquals(money("0.00"), summary.getTax());
    }

    @Test
    public void roundsHalfUpToTwoDecimals() {
        // 10.05 x 15 % = 1.5075 -> 1.51
        CostSummary summary = CostCalculator.calculate(money("10.05"), BigDecimal.ZERO, List.of(), BigDecimal.ZERO, money("15"));
        assertEquals(2, summary.getTax().scale());
        assertEquals(money("1.51"), summary.getTax());
        assertEquals(money("11.56"), summary.getTotal());
    }

    @Test(expected = IllegalArgumentException.class)
    public void discountCannotExceedSubtotal() {
        CostCalculator.calculate(money("20.00"), BigDecimal.ZERO, List.of(), money("25.00"), BigDecimal.ZERO);
    }

    @Test(expected = IllegalArgumentException.class)
    public void negativeLaborIsRejected() {
        CostCalculator.calculate(money("20.00"), money("-1.00"), List.of(), BigDecimal.ZERO, BigDecimal.ZERO);
    }

    @Test(expected = IllegalArgumentException.class)
    public void taxRateAboveOneHundredIsRejected() {
        CostCalculator.calculate(money("20.00"), BigDecimal.ZERO, List.of(), BigDecimal.ZERO, money("101"));
    }

    @Test
    public void parsesAmountsWithCommaOrPoint() {
        assertEquals(money("12.50"), CostCalculator.parseAmount("12,5", "Monto"));
        assertEquals(money("0.00"), CostCalculator.parseAmount("", "Monto"));
    }

    @Test(expected = IllegalArgumentException.class)
    public void rejectsTextThatIsNotANumber() {
        CostCalculator.parseAmount("doce", "Monto");
    }

    @Test(expected = IllegalArgumentException.class)
    public void partUsageRejectsZeroQuantity() {
        new PartUsage(1, "Rodamiento", 0, money("8.50"));
    }
}
