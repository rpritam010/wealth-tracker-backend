package com.wealthManagement.wealthManagement.pojo.responseBody;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
@AllArgsConstructor
@NoArgsConstructor
@Data
@Builder
public class Funds {

    private long fundId;
    private String fundName;
    private String fundType;
    private double fundValue;
    private BigDecimal nav;
    private BigDecimal xirr;
    private BigDecimal cagr;
}
