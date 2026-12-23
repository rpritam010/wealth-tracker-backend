package com.wealthManagement.wealthManagement.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Supported market benchmarks persisted into t_benchmark_history.
 * Each entry carries a fixed resultIndex so (timestamp, result_index) never collides across benchmarks.
 */
@Getter
@RequiredArgsConstructor
public enum BenchmarkIndex {

    NIFTY_50("^NSEI", "%5ENSEI", "NIFTY 50", 0),
    SP_500("^GSPC", "%5EGSPC", "S&P 500", 1),
    NASDAQ("^IXIC", "%5EIXIC", "NASDAQ", 2);

    private final String ticker;
    private final String encodedTicker;
    private final String displayName;
    private final int resultIndex;
}
