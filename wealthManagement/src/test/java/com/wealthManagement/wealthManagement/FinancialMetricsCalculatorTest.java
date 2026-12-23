package com.wealthManagement.wealthManagement;

import com.wealthManagement.wealthManagement.helper.FinancialMetricsCalculator;
import com.wealthManagement.wealthManagement.helper.FinancialMetricsCalculator.CashFlow;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class FinancialMetricsCalculatorTest {

    @Test
    void calculatesExactLumpSumCagrAndAbsoluteReturn() {
        BigDecimal start = new BigDecimal("100.00");
        BigDecimal end = new BigDecimal("121.00");
        LocalDate startDate = LocalDate.of(2024, 1, 1);
        LocalDate endDate = startDate.plusDays(730); // exact 2.0 years on 365-day basis

        BigDecimal absPct = FinancialMetricsCalculator.calculateAbsoluteReturnPercent(start, end);
        BigDecimal cagr = FinancialMetricsCalculator.calculateCagr(start, end, startDate, endDate);

        assertThat(absPct).isEqualByComparingTo("21.0000");
        assertThat(cagr).isEqualByComparingTo("10.0000");
    }

    @Test
    void calculatesXirrForSingleOutflowAndInflow() {
        LocalDate start = LocalDate.of(2025, 1, 1);
        LocalDate end = start.plusDays(365);

        BigDecimal xirr = FinancialMetricsCalculator.calculateXirr(List.of(
                new CashFlow(start, -100_000.0),
                new CashFlow(end, 115_000.0)
        ));

        assertThat(xirr).isEqualByComparingTo("15.0000");
    }

    @Test
    void calculatesXirrForMultipleSipCashFlowsAndPartialRedemption() {
        List<CashFlow> flows = List.of(
                new CashFlow(LocalDate.of(2024, 1, 1), -10_000.0),
                new CashFlow(LocalDate.of(2024, 7, 1), -10_000.0),
                new CashFlow(LocalDate.of(2024, 10, 1), 2_000.0),
                new CashFlow(LocalDate.of(2025, 1, 1), 21_500.0)
        );

        BigDecimal xirr = FinancialMetricsCalculator.calculateXirr(flows);

        assertThat(xirr).isNotNull();
        // Verify NPV at the returned XIRR rate is near zero.
        double rate = xirr.doubleValue() / 100.0;
        LocalDate base = flows.get(0).date();
        double npv = flows.stream()
                .mapToDouble(cf -> cf.amount() / Math.pow(1.0 + rate,
                        java.time.temporal.ChronoUnit.DAYS.between(base, cf.date()) / 365.0))
                .sum();
        assertThat(Math.abs(npv)).isLessThan(1.0);
    }

    @Test
    void calculatesAlphaCorrectly() {
        assertThat(FinancialMetricsCalculator.calculateAlpha(
                new BigDecimal("18.2500"), new BigDecimal("12.1000")))
                .isEqualByComparingTo("6.1500");
        assertThat(FinancialMetricsCalculator.calculateAlpha(
                new BigDecimal("8.0000"), new BigDecimal("12.5000")))
                .isEqualByComparingTo("-4.5000");
        assertThat(FinancialMetricsCalculator.calculateAlpha(null, new BigDecimal("12.0")))
                .isNull();
    }

    @Test
    void returnsNullForInvalidOrDegenerateInputs() {
        LocalDate today = LocalDate.of(2026, 1, 1);

        // Single cash flow
        assertThat(FinancialMetricsCalculator.calculateXirr(List.of(new CashFlow(today, -1000)))).isNull();
        // Same-day cash flows
        assertThat(FinancialMetricsCalculator.calculateXirr(List.of(
                new CashFlow(today, -1000), new CashFlow(today, 1200)))).isNull();
        // Only outflows
        assertThat(FinancialMetricsCalculator.calculateXirr(List.of(
                new CashFlow(today, -1000), new CashFlow(today.plusDays(100), -500)))).isNull();
        // Zero start value for CAGR / absolute return
        assertThat(FinancialMetricsCalculator.calculateCagr(BigDecimal.ZERO, BigDecimal.TEN, today, today.plusDays(365))).isNull();
        assertThat(FinancialMetricsCalculator.calculateAbsoluteReturnPercent(BigDecimal.ZERO, BigDecimal.TEN)).isNull();
    }
}
