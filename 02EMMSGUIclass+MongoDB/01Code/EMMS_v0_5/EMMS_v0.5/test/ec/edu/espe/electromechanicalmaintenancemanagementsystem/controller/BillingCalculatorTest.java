package ec.edu.espe.electromechanicalmaintenancemanagementsystem.controller;

import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.CostSummary;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.PartUsage;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.SystemState;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.utils.InputValidator;

import java.math.BigDecimal;
import java.util.List;
import org.junit.Test;
import static org.junit.Assert.*;

/** Business rules of the price: parts, subtotal, discount, VAT and rounding to 2 decimals (BigDecimal). */
public class BillingCalculatorTest {

    private static BigDecimal money(String value) {
        return new BigDecimal(value);
    }

    @Test
    public void calculatesEveryStepOfTheFormula() {
        List<PartUsage> parts = List.of(new PartUsage(1, "Rodamiento", 2, money("8.50")),
                new PartUsage(2, "Grasa", 1, money("6.75")));
        CostSummary summary = BillingCalculator.calculate(money("55.00"), money("10.00"), parts, money("5.00"), money("15"));
        assertEquals(money("23.75"), summary.getPartsCost());
        assertEquals(money("88.75"), summary.getSubtotal());
        assertEquals(money("83.75"), summary.getTaxableBase());
        assertEquals(money("12.56"), summary.getTax());
        assertEquals(money("96.31"), summary.getTotal());
    }

    @Test
    public void withoutTaxTheTotalIsTheTaxableBase() {
        CostSummary summary = BillingCalculator.calculate(money("40.00"), BigDecimal.ZERO, List.of(), money("10.00"), BigDecimal.ZERO);
        assertEquals(money("30.00"), summary.getTotal());
        assertEquals(money("0.00"), summary.getTax());
    }

    @Test
    public void roundsHalfUpToTwoDecimals() {
        // 10.05 x 15 % = 1.5075 -> 1.51
        CostSummary summary = BillingCalculator.calculate(money("10.05"), BigDecimal.ZERO, List.of(), BigDecimal.ZERO, money("15"));
        assertEquals(2, summary.getTax().scale());
        assertEquals(money("1.51"), summary.getTax());
        assertEquals(money("11.56"), summary.getTotal());
    }

    @Test(expected = IllegalArgumentException.class)
    public void discountCannotExceedSubtotal() {
        BillingCalculator.calculate(money("20.00"), BigDecimal.ZERO, List.of(), money("25.00"), BigDecimal.ZERO);
    }

    @Test(expected = IllegalArgumentException.class)
    public void negativeLaborIsRejected() {
        BillingCalculator.calculate(money("20.00"), money("-1.00"), List.of(), BigDecimal.ZERO, BigDecimal.ZERO);
    }

    @Test(expected = IllegalArgumentException.class)
    public void taxRateAboveOneHundredIsRejected() {
        BillingCalculator.calculate(money("20.00"), BigDecimal.ZERO, List.of(), BigDecimal.ZERO, money("101"));
    }

    @Test
    public void parsesAmountsWithCommaOrPoint() {
        assertEquals(money("12.50"), InputValidator.parseMoney("12,5", "Monto"));
        assertEquals(money("0.00"), InputValidator.parseMoney("", "Monto"));
    }

    @Test(expected = IllegalArgumentException.class)
    public void rejectsTextThatIsNotANumber() {
        InputValidator.parseMoney("doce", "Monto");
    }

    @Test(expected = IllegalArgumentException.class)
    public void partUsageRejectsZeroQuantity() {
        new PartUsage(1, "Rodamiento", 0, money("8.50"));
    }

    @Test
    public void subtotalsWithAndWithoutVatFollowTheInvoiceFormat() {
        CostSummary summary = BillingCalculator.calculate(money("100.00"), BigDecimal.ZERO, List.of(), money("10.00"), money("15"));
        assertEquals(money("100.00"), summary.getSubtotal());           // subtotal sin IVA (antes del descuento)
        assertEquals(money("10.00"), summary.getDiscount());
        assertEquals(money("90.00"), summary.getSubtotalWithoutTaxes()); // subtotal sin impuestos
        assertEquals(money("90.00"), summary.getTaxedSubtotal());        // subtotal gravado con IVA 15 %
        assertEquals(money("0.00"), summary.getZeroRateSubtotal());      // subtotal 0 %
        assertEquals(money("13.50"), summary.getTax());
        assertEquals(money("103.50"), summary.getTotal());
        assertTrue(summary.hasDiscount());
    }

    @Test
    public void defaultVatIsFifteenPercentUnlessTheSettingsCollectionSaysOtherwise() {
        SystemState state = new SystemState();
        assertEquals(money("15.00"), BillingCalculator.vatRateOf(state));
        state.setConfiguredVatRate(money("12.00"));
        assertEquals(money("12.00"), BillingCalculator.vatRateOf(state));
    }

    @Test
    public void vatIsRoundedHalfUpAtTheCent() {
        // 0.10 x 15 % = 0.015 -> 0.02 (HALF_UP) ; 0.03 x 15 % = 0.0045 -> 0.00
        assertEquals(money("0.02"), BillingCalculator.calculateVat(money("0.10"), money("15")));
        assertEquals(money("0.00"), BillingCalculator.calculateVat(money("0.03"), money("15")));
    }
}
