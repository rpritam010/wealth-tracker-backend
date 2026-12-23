package com.wealthManagement.wealthManagement.pojo.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FundPerformanceCacheDto {

    private Long id;
    private Long userId;
    private Long assetId;
    private String periodType;
    private String fromDate;
    private String toDate;
    private Boolean dataAvailable;
    private BigDecimal startNav;
    private BigDecimal endNav;
    private BigDecimal units;
    private BigDecimal investedAmount;
    private BigDecimal fundValue;
    private BigDecimal absoluteReturn;
    private BigDecimal absoluteReturnPercent;
    private BigDecimal xirr;
    private BigDecimal cagr;
    private String benchmarkComparisonsJson;
    private String calculatedAt;
}
