package com.wealthManagement.wealthManagement;

import com.wealthManagement.wealthManagement.enums.BenchmarkIndex;
import com.wealthManagement.wealthManagement.enums.PerformancePeriod;
import com.wealthManagement.wealthManagement.joiner.serviceImpl.PerformanceServiceImpl;
import com.wealthManagement.wealthManagement.mybatis.mapper.PerformanceMapper;
import com.wealthManagement.wealthManagement.mybatis.mapper.TransactionMapper;
import com.wealthManagement.wealthManagement.orchestrator.performance.PerformanceOrchestrator;
import com.wealthManagement.wealthManagement.pojo.dto.*;
import com.wealthManagement.wealthManagement.pojo.responseBody.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PerformanceServiceImplTest {

    private static final LocalDate AS_OF = LocalDate.of(2026, 12, 23);
    private static final Clock FIXED_CLOCK = Clock.fixed(AS_OF.atStartOfDay(ZoneOffset.UTC).toInstant(), ZoneOffset.UTC);

    private User stubUser;
    private List<AssetDto> stubAssets;
    private List<TransactionDto> stubTransactions;
    private List<HoldingsSnapshotDto> stubHoldings;
    private List<BenchmarkHistoryFlatDto> stubBenchmarks;
    private Map<String, FundPerformanceCacheDto> cacheStore;

    private AtomicInteger txnQueryCount;
    private AtomicInteger holdingsQueryCount;
    private AtomicInteger benchmarkQueryCount;
    private AtomicInteger cacheUpsertCount;

    private PerformanceServiceImpl service;
    private PerformanceOrchestrator orchestrator;

    private static TransactionDto txn(
            Long assetId, String type, LocalDate date, String amount, String qty, String nav, String balance
    ) {
        return TransactionDto.builder()
                .assetId(BigDecimal.valueOf(assetId))
                .transactionType(type)
                .transactionDate(date.toString())
                .totalAmount(amount != null ? new BigDecimal(amount) : null)
                .quantity(qty != null ? new BigDecimal(qty) : null)
                .navValue(nav != null ? new BigDecimal(nav) : null)
                .unitBalance(balance != null ? new BigDecimal(balance) : null)
                .build();
    }

    private static BenchmarkHistoryFlatDto bench(BenchmarkIndex index, LocalDate date, String adjClose) {
        long epoch = date.atStartOfDay(ZoneOffset.UTC).toEpochSecond();
        return BenchmarkHistoryFlatDto.builder()
                .resultIndex(index.getResultIndex())
                .metaSymbol(index.getTicker())
                .metaLongName(index.getDisplayName())
                .timestamp(epoch)
                .adjcloseAdjclose(new BigDecimal(adjClose))
                .quoteClose(new BigDecimal(adjClose))
                .build();
    }

    @BeforeEach
    void setUp() {
        stubUser = User.builder()
                .userId(1L)
                .userName("Aarav Sharma")
                .email("aarav@example.com")
                .mobileNumber("9876543210")
                .build();
        stubAssets = List.of();
        stubTransactions = List.of();
        stubHoldings = List.of();
        stubBenchmarks = List.of();
        cacheStore = new LinkedHashMap<>();

        txnQueryCount = new AtomicInteger();
        holdingsQueryCount = new AtomicInteger();
        benchmarkQueryCount = new AtomicInteger();
        cacheUpsertCount = new AtomicInteger();

        PerformanceMapper performanceMapper = new PerformanceMapper() {
            @Override
            public User selectUserById(Long userId) {
                return stubUser;
            }

            @Override
            public List<AssetDto> selectAssetsByUserId(Long userId) {
                return stubAssets;
            }

            @Override
            public List<HoldingsSnapshotDto> selectLatestHoldingsByUserId(Long userId) {
                holdingsQueryCount.incrementAndGet();
                return stubHoldings;
            }

            @Override
            public List<BenchmarkHistoryFlatDto> selectAllBenchmarkHistory() {
                benchmarkQueryCount.incrementAndGet();
                return stubBenchmarks;
            }

            @Override
            public List<FundPerformanceCacheDto> selectCachedPerformancesByUserId(Long userId) {
                return new ArrayList<>(cacheStore.values());
            }

            @Override
            public void upsertCachedPerformance(FundPerformanceCacheDto dto) {
                cacheUpsertCount.incrementAndGet();
                String key = dto.getUserId() + "|" + dto.getAssetId() + "|" + dto.getPeriodType()
                        + "|" + dto.getFromDate() + "|" + dto.getToDate();
                cacheStore.put(key, dto);
            }

            @Override
            public void deleteCachedPerformanceByAsset(Long userId, Long assetId) {
                cacheStore.entrySet().removeIf(e -> e.getValue().getUserId().equals(userId)
                        && e.getValue().getAssetId().equals(assetId));
            }
        };

        TransactionMapper transactionMapper = new TransactionMapper() {
            @Override
            public void insertTransaction(TransactionDto dto) {
            }

            @Override
            public Integer checkTransactionExists(String f, String d, String t, BigDecimal a, BigDecimal q) {
                return 0;
            }

            @Override
            public List<TransactionDto> selectTransactionsByFolio(String folioNumber) {
                return List.of();
            }

            @Override
            public List<TransactionDto> selectTransactionsByUserId(Long userId) {
                txnQueryCount.incrementAndGet();
                return stubTransactions;
            }

            @Override
            public List<TransactionDto> selectBenchmarkTransactionsByUserId(Long userId) {
                return stubTransactions;
            }
        };

        service = new PerformanceServiceImpl(performanceMapper, transactionMapper, new ObjectMapper(), FIXED_CLOCK);
        orchestrator = new PerformanceOrchestrator(service);
    }

    @Test
    void computesAllStandardPeriodsFromTransactionsAndSnapshots_withoutPriceHistory() {
        setupFiveYearFund();

        List<PerformanceResponse> responses = orchestrator.getPerformanceData(1L);
        assertThat(responses).hasSize(1);

        String json = new ObjectMapper().writeValueAsString(responses);
        assertThat(json).contains("HDFC Mid-Cap Opportunities").contains("SINCE_INCEPTION");

        PerformanceResponse resp = responses.get(0);
        assertThat(resp.getUser().getPan()).isNull();
        Funds fund = resp.getCategory().getFunds().get(0);
        assertThat(fund.getNav()).isEqualByComparingTo("200.00");
        assertThat(fund.getTotalValue()).isEqualByComparingTo("200000.00");
        assertThat(fund.getInvestedAmount()).isEqualByComparingTo("100005.00");
        assertThat(fund.getAbsoluteReturn()).isEqualByComparingTo("99995.00");
        assertThat(fund.getXirr()).isNotNull();
        assertThat(fund.getCagr()).isNotNull();

        Map<PerformancePeriod, PeriodPerformance> byPeriod = fund.getPeriodPerformances().stream()
                .collect(Collectors.toMap(PeriodPerformance::getPeriod, Function.identity()));
        assertThat(byPeriod).containsOnlyKeys(
                PerformancePeriod.MONTHLY,
                PerformancePeriod.QUARTERLY,
                PerformancePeriod.YEARLY,
                PerformancePeriod.FIVE_YEARLY,
                PerformancePeriod.SINCE_INCEPTION
        );

        PeriodPerformance yearly = byPeriod.get(PerformancePeriod.YEARLY);
        assertThat(yearly.isDataAvailable()).isTrue();
        assertThat(yearly.getStartNav()).isEqualByComparingTo("160.00");
        assertThat(yearly.getEndNav()).isEqualByComparingTo("200.00");
        assertThat(yearly.getAbsoluteReturnPercent()).isEqualByComparingTo("25.0000");

        Map<String, BenchmarkComparison> yearlyBench = yearly.getBenchmarkComparisons().stream()
                .collect(Collectors.toMap(BenchmarkComparison::getTicker, Function.identity()));
        assertThat(yearlyBench.get("^NSEI").getAlpha()).isEqualByComparingTo("15.0000");
        assertThat(yearlyBench.get("^NSEI").getOutperformed()).isTrue();
        assertThat(yearlyBench.get("^GSPC").getAlpha()).isEqualByComparingTo("-5.0000");
        assertThat(yearlyBench.get("^GSPC").getOutperformed()).isFalse();
        assertThat(yearlyBench).doesNotContainKey("^IXIC");

        // All 5 periods cached in DB.
        assertThat(cacheUpsertCount.get()).isEqualTo(5);
    }

    @Test
    void servesRepeatPeriodRequestDirectlyFromDbCache_withoutRecalculating() {
        setupFiveYearFund();

        // First call: cache miss -> computes and stores 1 row for YEARLY.
        List<PerformanceResponse> first = orchestrator.getPerformanceData(
                1L, PerformancePeriod.YEARLY, null, null, false);
        assertThat(first.get(0).getCategory().getFunds().get(0).getPeriodPerformances()).hasSize(1);
        assertThat(txnQueryCount.get()).isEqualTo(1);
        assertThat(holdingsQueryCount.get()).isEqualTo(1);
        assertThat(benchmarkQueryCount.get()).isEqualTo(1);
        assertThat(cacheUpsertCount.get()).isEqualTo(1);

        // Reset counters — second call MUST hit DB cache and make ZERO raw data queries.
        txnQueryCount.set(0);
        holdingsQueryCount.set(0);
        benchmarkQueryCount.set(0);
        cacheUpsertCount.set(0);

        List<PerformanceResponse> second = orchestrator.getPerformanceData(
                1L, PerformancePeriod.YEARLY, null, null, false);

        assertThat(txnQueryCount.get()).isZero();
        assertThat(holdingsQueryCount.get()).isZero();
        assertThat(benchmarkQueryCount.get()).isZero();
        assertThat(cacheUpsertCount.get()).isZero();

        PeriodPerformance cachedYearly = second.get(0).getCategory().getFunds().get(0).getPeriodPerformances().get(0);
        assertThat(cachedYearly.getPeriod()).isEqualTo(PerformancePeriod.YEARLY);
        assertThat(cachedYearly.getAbsoluteReturnPercent()).isEqualByComparingTo("25.0000");
        assertThat(cachedYearly.getBenchmarkComparisons()).hasSize(2);

        // forceRefresh=true bypasses cache and updates DB row.
        orchestrator.getPerformanceData(1L, PerformancePeriod.YEARLY, null, null, true);
        assertThat(txnQueryCount.get()).isEqualTo(1);
        assertThat(cacheUpsertCount.get()).isEqualTo(1);
    }

    @Test
    void supportsCustomDateRangeAndValidatesInputs() {
        setupFiveYearFund();

        String from = AS_OF.minusYears(1).toString();
        String to = AS_OF.toString();

        List<PerformanceResponse> res = orchestrator.getPerformanceData(
                1L, PerformancePeriod.CUSTOM, from, to, false);
        PeriodPerformance custom = res.get(0).getCategory().getFunds().get(0).getPeriodPerformances().get(0);
        assertThat(custom.getPeriod()).isEqualTo(PerformancePeriod.CUSTOM);
        assertThat(custom.getFromDate()).isEqualTo(from);
        assertThat(custom.getToDate()).isEqualTo(to);
        assertThat(custom.getAbsoluteReturnPercent()).isEqualByComparingTo("25.0000");

        assertThatThrownBy(() -> orchestrator.getPerformanceData(1L, PerformancePeriod.CUSTOM, null, to, false))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> orchestrator.getPerformanceData(1L, PerformancePeriod.CUSTOM, to, from, false))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void marksLongerPeriodsUnavailable_whenInsufficientHistory() {
        stubAssets = List.of(AssetDto.builder().id(20L).assetName("New Fund").userId(1L).build());
        stubTransactions = List.of(
                txn(20L, "PURCHASE", AS_OF.minusMonths(2), "10000.00", "100.00", "100.00", "100.00"),
                txn(20L, "PURCHASE_SIP", AS_OF.minusMonths(1), "1050.00", "10.00", "105.00", "110.00")
        );
        stubHoldings = List.of(
                HoldingsSnapshotDto.builder()
                        .assetId(20L)
                        .portfolioId(1L)
                        .snapshotDate(AS_OF.toString())
                        .totalQuantity(new BigDecimal("110.00"))
                        .investedAmount(new BigDecimal("11050.00"))
                        .currentPrice(new BigDecimal("110.00"))
                        .currentValue(new BigDecimal("12100.00"))
                        .build()
        );

        Funds fund = service.getPerformanceByUserId(1L).get(0).getCategory().getFunds().get(0);
        Map<PerformancePeriod, PeriodPerformance> byPeriod = fund.getPeriodPerformances().stream()
                .collect(Collectors.toMap(PeriodPerformance::getPeriod, Function.identity()));

        assertThat(byPeriod.get(PerformancePeriod.MONTHLY).isDataAvailable()).isTrue();
        assertThat(byPeriod.get(PerformancePeriod.QUARTERLY).isDataAvailable()).isFalse();
        assertThat(byPeriod.get(PerformancePeriod.YEARLY).isDataAvailable()).isFalse();
        assertThat(byPeriod.get(PerformancePeriod.FIVE_YEARLY).isDataAvailable()).isFalse();
        assertThat(byPeriod.get(PerformancePeriod.SINCE_INCEPTION).isDataAvailable()).isTrue();
    }

    @Test
    void handlesUnknownUserEmptyAssetsAndInvalidUserId() {
        stubUser = null;
        assertThat(orchestrator.getPerformanceData(99L)).isEmpty();

        stubUser = User.builder().userId(2L).userName("Empty").build();
        stubAssets = List.of();
        assertThat(orchestrator.getPerformanceData(2L)).isEmpty();

        assertThatThrownBy(() -> orchestrator.getPerformanceData(null))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> orchestrator.getPerformanceData(0L))
                .isInstanceOf(IllegalArgumentException.class);
    }

    private void setupFiveYearFund() {
        stubAssets = List.of(AssetDto.builder()
                .id(10L)
                .assetName("HDFC Mid-Cap Opportunities")
                .assetCode("INF179K01CR2")
                .assetSubType("MUTUAL_FUND_EQUITY")
                .folioNumber("FOLIO123")
                .userId(1L)
                .build());

        // NAV series comes strictly from t_transaction.nav_value + h_holdings_snapshot.current_price.
        stubTransactions = List.of(
                txn(10L, "PURCHASE", AS_OF.minusYears(5), "100000.00", "1000.00", "100.00", "1000.00"),
                txn(10L, "STAMP_DUTY_TAX", AS_OF.minusYears(5), "5.00", "0.00", null, null),
                txn(10L, "PURCHASE_SIP", AS_OF.minusYears(1), "0.00", "0.00", "160.00", "1000.00"),
                txn(10L, "PURCHASE_SIP", AS_OF.minusMonths(3), "0.00", "0.00", "190.00", "1000.00"),
                txn(10L, "PURCHASE_SIP", AS_OF.minusMonths(1), "0.00", "0.00", "196.00", "1000.00")
        );

        stubHoldings = List.of(
                HoldingsSnapshotDto.builder()
                        .assetId(10L)
                        .portfolioId(1L)
                        .snapshotDate(AS_OF.toString())
                        .totalQuantity(new BigDecimal("1000.00"))
                        .investedAmount(new BigDecimal("100005.00"))
                        .currentPrice(new BigDecimal("200.00"))
                        .currentValue(new BigDecimal("200000.00"))
                        .build()
        );

        stubBenchmarks = List.of(
                bench(BenchmarkIndex.NIFTY_50, AS_OF.minusYears(5), "12000.00"),
                bench(BenchmarkIndex.NIFTY_50, AS_OF.minusYears(1), "20000.00"),
                bench(BenchmarkIndex.NIFTY_50, AS_OF.minusMonths(3), "21000.00"),
                bench(BenchmarkIndex.NIFTY_50, AS_OF.minusMonths(1), "21500.00"),
                bench(BenchmarkIndex.NIFTY_50, AS_OF, "22000.00"),
                bench(BenchmarkIndex.SP_500, AS_OF.minusYears(1), "5000.00"),
                bench(BenchmarkIndex.SP_500, AS_OF, "6500.00")
        );
    }
}
