package com.wealthManagement.wealthManagement.pojo.responseBody;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

@AllArgsConstructor
@NoArgsConstructor
@Data
@Builder
public class Funds {

    private long fundId;
    private String fundName;
    private String fundType;
    private String folioNumber;
    private String isin;
    private double fundValue;
    private BigDecimal totalValue;
    private BigDecimal investedAmount;
    private BigDecimal units;
    private BigDecimal nav;
    private String navDate;
    private BigDecimal absoluteReturn;
    private BigDecimal absoluteReturnPercent;
    private BigDecimal xirr;
    private BigDecimal cagr;
    private List<PeriodPerformance> periodPerformances;
}
