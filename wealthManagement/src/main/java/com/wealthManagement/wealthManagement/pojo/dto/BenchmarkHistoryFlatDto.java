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
public class BenchmarkHistoryFlatDto {
    private Integer resultIndex;
    private String metaCurrency;
    private String metaSymbol;
    private String metaExchangeName;
    private Boolean metaIsCMEFuture;
    private String metaFullExchangeName;
    private String metaInstrumentType;
    private Long metaFirstTradeDate;
    private Long metaRegularMarketTime;
    private Boolean metaHasPrePostMarketData;
    private Integer metaGmtoffset;
    private String metaTimezone;
    private String metaExchangeTimezoneName;
    private BigDecimal metaRegularMarketPrice;
    private BigDecimal metaRegularMarketChangePercent;
    private BigDecimal metaFulldayPrice;
    private BigDecimal metaFulldayChange;
    private BigDecimal metaFulldayChangePercent;
    private BigDecimal metaFiftyTwoWeekHigh;
    private BigDecimal metaFiftyTwoWeekLow;
    private BigDecimal metaRegularMarketDayHigh;
    private BigDecimal metaRegularMarketDayLow;
    private Long metaRegularMarketVolume;
    private String metaLongName;
    private String metaShortName;
    private BigDecimal metaChartPreviousClose;
    private Integer metaPriceHint;

    private String preTimezone;
    private Long preStart;
    private Long preEnd;
    private Integer preGmtoffset;

    private String regularTimezone;
    private Long regularStart;
    private Long regularEnd;
    private Integer regularGmtoffset;

    private String postTimezone;
    private Long postStart;
    private Long postEnd;
    private Integer postGmtoffset;

    private String metaDataGranularity;
    private String metaRange;
    private String metaValidRanges; // JSON string

    private Long timestamp;
    private Long quoteVolume;
    private BigDecimal quoteOpen;
    private BigDecimal quoteHigh;
    private BigDecimal quoteLow;
    private BigDecimal quoteClose;
    private BigDecimal adjcloseAdjclose;
    private String chartError;
}
