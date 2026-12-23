package com.wealthManagement.wealthManagement.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.time.LocalDate;
import java.util.List;

@Getter
@RequiredArgsConstructor
public enum PerformancePeriod {

    MONTHLY("1M", 1),
    QUARTERLY("3M", 3),
    YEARLY("1Y", 12),
    FIVE_YEARLY("5Y", 60),
    SINCE_INCEPTION("ALL", 0),
    CUSTOM("CUSTOM", 0);

    private final String label;
    private final int months;

    public static List<PerformancePeriod> standardPeriods() {
        return List.of(MONTHLY, QUARTERLY, YEARLY, FIVE_YEARLY, SINCE_INCEPTION);
    }

    public LocalDate getStartDate(LocalDate asOfDate) {
        if (months <= 0) {
            return asOfDate;
        }
        return asOfDate.minusMonths(months);
    }
}
