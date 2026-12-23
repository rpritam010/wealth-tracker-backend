package com.wealthManagement.wealthManagement.pojo.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class BenchmarkQuoteDto {
    private Long id;
    private Long userId;
    private String transactionDate;
    private String ticker;
    private String benchmarkName;
    private Long quoteTimestamp;
    private BigDecimal openPrice;
    private BigDecimal highPrice;
    private BigDecimal lowPrice;
    private BigDecimal closePrice;
    private Long volume;
    private BigDecimal adjClose;
    private String createdAt;
}
