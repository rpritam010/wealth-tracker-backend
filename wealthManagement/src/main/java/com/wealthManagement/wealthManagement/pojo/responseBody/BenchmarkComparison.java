package com.wealthManagement.wealthManagement.pojo.responseBody;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BenchmarkComparison {

    private String ticker;
    private String benchmarkName;
    private int resultIndex;
    private BigDecimal startPrice;
    private BigDecimal endPrice;
    private BigDecimal returnPercent;
    private BigDecimal cagr;
    private BigDecimal alpha;
    private Boolean outperformed;
}
