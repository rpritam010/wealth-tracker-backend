package com.wealthManagement.wealthManagement.helper;

import com.wealthManagement.wealthManagement.constants.wealthManagementConstants;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * Pure financial calculation utilities for mutual fund and benchmark performance.
 * All returned percentage values are expressed as percentage points rounded to 4 decimal places
 * (e.g. 12.3456 means 12.3456%).
 */
public final class FinancialMetricsCalculator {

    private FinancialMetricsCalculator() {
    }

    /**
     * Computes absolute return percentage: ((endValue - startValue) / startValue) * 100.
     */
    public static BigDecimal calculateAbsoluteReturnPercent(BigDecimal startValue, BigDecimal endValue) {
        if (startValue == null || endValue == null || startValue.compareTo(BigDecimal.ZERO) <= 0) {
            return null;
        }
        return endValue.subtract(startValue)
                .multiply(BigDecimal.valueOf(100))
                .divide(startValue, wealthManagementConstants.METRIC_SCALE, RoundingMode.HALF_UP);
    }

    /**
     * Computes annualized CAGR percentage: ((endValue / startValue)^(365 / days) - 1) * 100.
     */
    public static BigDecimal calculateCagr(
            BigDecimal startValue,
            BigDecimal endValue,
            LocalDate startDate,
            LocalDate endDate
    ) {
        if (startValue == null || endValue == null || startDate == null || endDate == null) {
            return null;
        }
        if (startValue.compareTo(BigDecimal.ZERO) <= 0 || endValue.compareTo(BigDecimal.ZERO) < 0) {
            return null;
        }
        long days = ChronoUnit.DAYS.between(startDate, endDate);
        if (days <= 0) {
            return null;
        }
        double years = days / wealthManagementConstants.DAYS_PER_YEAR;
        double ratio = endValue.doubleValue() / startValue.doubleValue();
        double cagr = Math.pow(ratio, 1.0 / years) - 1.0;
        return toPercentOrNull(cagr);
    }

    /**
     * Computes XIRR percentage using Newton-Raphson with a bisection fallback.
     * Cash flows must contain at least one negative (outflow) and one positive (inflow) value across >0 days.
     */
    public static BigDecimal calculateXirr(List<CashFlow> cashFlows) {
        if (cashFlows == null || cashFlows.size() < 2) {
            return null;
        }

        boolean hasPositive = false;
        boolean hasNegative = false;
        LocalDate minDate = null;
        LocalDate maxDate = null;

        for (CashFlow cf : cashFlows) {
            if (cf == null || cf.date() == null || !Double.isFinite(cf.amount())) {
                return null;
            }
            if (cf.amount() > 0) {
                hasPositive = true;
            } else if (cf.amount() < 0) {
                hasNegative = true;
            }
            if (minDate == null || cf.date().isBefore(minDate)) {
                minDate = cf.date();
            }
            if (maxDate == null || cf.date().isAfter(maxDate)) {
                maxDate = cf.date();
            }
        }

        if (!hasPositive || !hasNegative || minDate == null || !maxDate.isAfter(minDate)) {
            return null;
        }

        Double newtonResult = solveNewtonRaphson(cashFlows, minDate);
        if (newtonResult != null) {
            return toPercentOrNull(newtonResult);
        }

        Double bisectionResult = solveBisection(cashFlows, minDate);
        return bisectionResult != null ? toPercentOrNull(bisectionResult) : null;
    }

    /**
     * Computes alpha (excess return): fundReturnPercent - benchmarkReturnPercent.
     */
    public static BigDecimal calculateAlpha(BigDecimal fundReturnPercent, BigDecimal benchmarkReturnPercent) {
        if (fundReturnPercent == null || benchmarkReturnPercent == null) {
            return null;
        }
        return fundReturnPercent.subtract(benchmarkReturnPercent)
                .setScale(wealthManagementConstants.METRIC_SCALE, RoundingMode.HALF_UP);
    }

    private static Double solveNewtonRaphson(List<CashFlow> cashFlows, LocalDate baseDate) {
        double rate = wealthManagementConstants.XIRR_INITIAL_GUESS;

        for (int i = 0; i < wealthManagementConstants.XIRR_MAX_ITERATIONS; i++) {
            double npv = 0.0;
            double derivative = 0.0;

            for (CashFlow cf : cashFlows) {
                double years = ChronoUnit.DAYS.between(baseDate, cf.date()) / wealthManagementConstants.DAYS_PER_YEAR;
                double base = 1.0 + rate;
                double discount = Math.pow(base, years);
                if (!Double.isFinite(discount) || discount == 0.0) {
                    return null;
                }
                npv += cf.amount() / discount;
                derivative -= (years * cf.amount()) / (discount * base);
            }

            if (Math.abs(npv) < wealthManagementConstants.XIRR_TOLERANCE) {
                return rate;
            }
            if (!Double.isFinite(derivative) || Math.abs(derivative) < 1e-12) {
                return null;
            }

            double nextRate = rate - (npv / derivative);
            if (!Double.isFinite(nextRate) || nextRate <= wealthManagementConstants.XIRR_MIN_RATE) {
                return null;
            }
            if (Math.abs(nextRate - rate) < wealthManagementConstants.XIRR_TOLERANCE) {
                double verifyNpv = computeNpv(cashFlows, baseDate, nextRate);
                return Double.isFinite(verifyNpv) && Math.abs(verifyNpv) < 1e-3 ? nextRate : null;
            }
            rate = nextRate;
        }

        return null;
    }

    private static Double solveBisection(List<CashFlow> cashFlows, LocalDate baseDate) {
        double low = wealthManagementConstants.XIRR_MIN_RATE;
        double high = wealthManagementConstants.XIRR_MAX_RATE;
        double npvLow = computeNpv(cashFlows, baseDate, low);
        double npvHigh = computeNpv(cashFlows, baseDate, high);

        if (!Double.isFinite(npvLow) || !Double.isFinite(npvHigh) || Math.signum(npvLow) == Math.signum(npvHigh)) {
            return null;
        }

        for (int i = 0; i < wealthManagementConstants.XIRR_MAX_ITERATIONS * 2; i++) {
            double mid = (low + high) / 2.0;
            double npvMid = computeNpv(cashFlows, baseDate, mid);
            if (!Double.isFinite(npvMid)) {
                return null;
            }
            if (Math.abs(npvMid) < wealthManagementConstants.XIRR_TOLERANCE
                    || Math.abs(high - low) < wealthManagementConstants.XIRR_TOLERANCE) {
                return mid;
            }
            if (Math.signum(npvMid) == Math.signum(npvLow)) {
                low = mid;
                npvLow = npvMid;
            } else {
                high = mid;
            }
        }

        return (low + high) / 2.0;
    }

    private static double computeNpv(List<CashFlow> cashFlows, LocalDate baseDate, double rate) {
        double npv = 0.0;
        double base = 1.0 + rate;
        for (CashFlow cf : cashFlows) {
            double years = ChronoUnit.DAYS.between(baseDate, cf.date()) / wealthManagementConstants.DAYS_PER_YEAR;
            npv += cf.amount() / Math.pow(base, years);
        }
        return npv;
    }

    private static BigDecimal toPercentOrNull(double rate) {
        if (!Double.isFinite(rate) || Math.abs(rate) > wealthManagementConstants.XIRR_ABS_BOUND) {
            return null;
        }
        return BigDecimal.valueOf(rate * 100.0)
                .setScale(wealthManagementConstants.METRIC_SCALE, RoundingMode.HALF_UP);
    }

    public record CashFlow(LocalDate date, double amount) {
    }
}
