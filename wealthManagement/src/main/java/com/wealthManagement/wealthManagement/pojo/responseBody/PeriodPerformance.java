package com.wealthManagement.wealthManagement.pojo.responseBody;

import com.wealthManagement.wealthManagement.enums.PerformancePeriod;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PeriodPerformance {

    private PerformancePeriod period;
    private String periodLabel;
    private String fromDate;
    private String toDate;
    private boolean dataAvailable;
    private BigDecimal startNav;
    private BigDecimal endNav;
    private BigDecimal fundValue;
    private BigDecimal investedAmount;
    private BigDecimal absoluteReturnPercent;
    private BigDecimal xirr;
    private BigDecimal cagr;
    private List<BenchmarkComparison> benchmarkComparisons;
}
