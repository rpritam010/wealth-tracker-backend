package com.wealthManagement.wealthManagement.joiner.serviceImpl;

import com.wealthManagement.wealthManagement.constants.wealthManagementConstants;
import com.wealthManagement.wealthManagement.enums.BenchmarkIndex;
import com.wealthManagement.wealthManagement.enums.PerformancePeriod;
import com.wealthManagement.wealthManagement.helper.FinancialMetricsCalculator;
import com.wealthManagement.wealthManagement.helper.FinancialMetricsCalculator.CashFlow;
import com.wealthManagement.wealthManagement.joiner.service.PerformanceService;
import com.wealthManagement.wealthManagement.mybatis.mapper.PerformanceMapper;
import com.wealthManagement.wealthManagement.mybatis.mapper.TransactionMapper;
import com.wealthManagement.wealthManagement.pojo.dto.*;
import com.wealthManagement.wealthManagement.pojo.responseBody.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.*;

@Service
@Slf4j
public class PerformanceServiceImpl implements PerformanceService {

    private static final TypeReference<List<BenchmarkComparison>> BENCHMARK_LIST_TYPE = new TypeReference<>() {
    };

    private final PerformanceMapper performanceMapper;
    private final TransactionMapper transactionMapper;
    private final ObjectMapper objectMapper;
    private final Clock clock;

    @Autowired
    public PerformanceServiceImpl(
            PerformanceMapper performanceMapper,
            TransactionMapper transactionMapper,
            ObjectMapper objectMapper
    ) {
        this(performanceMapper, transactionMapper, objectMapper, Clock.systemUTC());
    }

    public PerformanceServiceImpl(
            PerformanceMapper performanceMapper,
            TransactionMapper transactionMapper,
            ObjectMapper objectMapper,
            Clock clock
    ) {
        this.performanceMapper = performanceMapper;
        this.transactionMapper = transactionMapper;
        this.objectMapper = objectMapper;
        this.clock = clock;
    }

    private static BigDecimal latestNav(TreeMap<LocalDate, BigDecimal> navSeries) {
        Map.Entry<LocalDate, BigDecimal> last = navSeries.lastEntry();
        return last != null ? last.getValue() : null;
    }

    private static String exactKey(Long assetId, String periodType, String fromDate, String toDate) {
        return assetId + "|" + periodType + "|" + fromDate + "|" + toDate;
    }

    private static String inceptionKey(Long assetId, String toDate) {
        return assetId + "|" + PerformancePeriod.SINCE_INCEPTION.name() + "|" + toDate;
    }

    private static boolean isOutflowType(String type) {
        return wealthManagementConstants.TXN_PURCHASE.equals(type)
                || wealthManagementConstants.TXN_PURCHASE_SIP.equals(type)
                || wealthManagementConstants.TXN_SWITCH_IN.equals(type)
                || wealthManagementConstants.STAMP_DUTY_TAX.equals(type)
                || wealthManagementConstants.TXN_STT_TAX.equals(type);
    }

    private static boolean isRedemptionType(String type) {
        return wealthManagementConstants.TXN_REDEMPTION.equals(type)
                || wealthManagementConstants.TXN_SWITCH_OUT.equals(type);
    }

    private static boolean isInflowType(String type) {
        return isRedemptionType(type)
                || wealthManagementConstants.TXN_DIVIDEND_PAYOUT.equals(type);
    }

    private static String normalizeType(String type) {
        return type == null ? "" : type.trim().toUpperCase();
    }

    private static LocalDate parseDate(String dateStr) {
        if (dateStr == null || dateStr.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(dateStr.trim());
        } catch (Exception ex) {
            return null;
        }
    }

    private static BigDecimal scaleMoney(BigDecimal value) {
        return value != null ? value.setScale(2, RoundingMode.HALF_UP) : null;
    }

    private static <T> List<T> safeList(List<T> list) {
        return list == null ? List.of() : list;
    }

    @Override
    public final List<PerformanceResponse> getPerformanceByUserId(Long userId) {
        return getPerformance(userId, null, null, null, false);
    }

    @Override
    public final List<PerformanceResponse> getPerformance(
            Long userId,
            PerformancePeriod requestedPeriod,
            String startDateParam,
            String endDateParam,
            boolean forceRefresh
    ) {
        User user = performanceMapper.selectUserById(userId);
        List<AssetDto> assets = performanceMapper.selectAssetsByUserId(userId);

        if (user == null || CollectionUtils.isEmpty(assets)) {
            log.info("No performance data found for userId={}", userId);
            return List.of();
        }

        LocalDate today = LocalDate.now(clock);
        LocalDate requestedEnd = parseDate(endDateParam);
        LocalDate targetEndDate = requestedEnd != null ? requestedEnd : today;
        LocalDate customStart = parseDate(startDateParam);

        List<PerformancePeriod> targetPeriods = requestedPeriod != null
                ? List.of(requestedPeriod)
                : PerformancePeriod.standardPeriods();

        // Load DB cache once per user. If every requested (asset, period, dates) hits cache,
        // transactions and benchmarks are never queried at all.
        Map<String, FundPerformanceCacheDto> exactCache = new HashMap<>();
        Map<String, FundPerformanceCacheDto> inceptionCache = new HashMap<>();
        if (!forceRefresh) {
            for (FundPerformanceCacheDto cached : safeList(performanceMapper.selectCachedPerformancesByUserId(userId))) {
                if (cached == null || cached.getAssetId() == null) {
                    continue;
                }
                exactCache.put(exactKey(cached.getAssetId(), cached.getPeriodType(),
                        cached.getFromDate(), cached.getToDate()), cached);
                if (PerformancePeriod.SINCE_INCEPTION.name().equals(cached.getPeriodType())) {
                    inceptionCache.put(inceptionKey(cached.getAssetId(), cached.getToDate()), cached);
                }
            }
        }

        // Lazy-loaded only if at least one (asset, period) misses cache.
        LazyDataContext lazy = null;
        List<Funds> fundsList = new ArrayList<>();

        for (AssetDto asset : assets) {
            if (asset == null || asset.getId() == null) {
                continue;
            }
            Long assetId = asset.getId();
            List<PeriodPerformance> periodPerformances = new ArrayList<>();
            List<FundPerformanceCacheDto> cachedOrComputedRows = new ArrayList<>();

            for (PerformancePeriod period : targetPeriods) {
                FundPerformanceCacheDto hit = forceRefresh ? null
                        : lookupCache(assetId, period, customStart, targetEndDate, exactCache, inceptionCache);

                if (hit != null) {
                    cachedOrComputedRows.add(hit);
                    periodPerformances.add(toPeriodPerformance(hit, period));
                    continue;
                }

                // Cache miss: initialize raw DB data lazily once per request.
                if (lazy == null) {
                    lazy = loadLazyContext(userId);
                }

                List<TransactionDto> assetTxns = lazy.txnsByAsset.getOrDefault(assetId, List.of());
                HoldingsSnapshotDto snapshot = lazy.holdingsByAsset.get(assetId);
                TreeMap<LocalDate, BigDecimal> navSeries = buildMergedNavSeries(assetTxns, snapshot);

                LocalDate asOfDate = resolveAsOfDate(requestedEnd, navSeries, targetEndDate);
                LocalDate fromDate = resolveFromDate(period, customStart, assetTxns, asOfDate);

                // Re-check cache after resolving exact asOfDate/fromDate (covers anchor-date hits).
                FundPerformanceCacheDto resolvedHit = forceRefresh ? null
                        : exactCache.get(exactKey(assetId, period.name(),
                        fromDate != null ? fromDate.toString() : asOfDate.toString(), asOfDate.toString()));
                if (resolvedHit != null) {
                    cachedOrComputedRows.add(resolvedHit);
                    periodPerformances.add(toPeriodPerformance(resolvedHit, period));
                    continue;
                }

                PeriodPerformance computed = computeAndCachePeriod(
                        userId, assetId, period, fromDate, asOfDate,
                        assetTxns, snapshot, navSeries, lazy.benchmarkSeries
                );
                BigDecimal units = resolveCurrentUnits(snapshot, assetTxns);
                cachedOrComputedRows.add(toCacheDto(userId, assetId, computed,
                        units, computed.getInvestedAmount(), computed.getFundValue()));
                periodPerformances.add(computed);
            }

            // Build top-level fund summary from the last requested/cached period (no extra calculation!).
            PeriodPerformance primary = periodPerformances.get(periodPerformances.size() - 1);
            FundPerformanceCacheDto primaryRow = cachedOrComputedRows.get(cachedOrComputedRows.size() - 1);

            fundsList.add(buildFundsSummary(asset, primary, primaryRow, periodPerformances));
        }

        PerformanceResponse response = PerformanceResponse.builder()
                .user(user)
                .category(Category.builder().funds(fundsList).build())
                .build();

        return List.of(response);
    }

    private FundPerformanceCacheDto lookupCache(
            Long assetId,
            PerformancePeriod period,
            LocalDate customStart,
            LocalDate targetEndDate,
            Map<String, FundPerformanceCacheDto> exactCache,
            Map<String, FundPerformanceCacheDto> inceptionCache
    ) {
        if (period == PerformancePeriod.SINCE_INCEPTION) {
            return inceptionCache.get(inceptionKey(assetId, targetEndDate.toString()));
        }
        LocalDate fromDate = period == PerformancePeriod.CUSTOM ? customStart : period.getStartDate(targetEndDate);
        if (fromDate == null) {
            return null;
        }
        return exactCache.get(exactKey(assetId, period.name(), fromDate.toString(), targetEndDate.toString()));
    }

    private PeriodPerformance computeAndCachePeriod(
            Long userId,
            Long assetId,
            PerformancePeriod period,
            LocalDate fromDate,
            LocalDate asOfDate,
            List<TransactionDto> txns,
            HoldingsSnapshotDto snapshot,
            TreeMap<LocalDate, BigDecimal> navSeries,
            Map<Integer, TreeMap<LocalDate, BigDecimal>> benchmarkSeries
    ) {
        BigDecimal currentUnits = resolveCurrentUnits(snapshot, txns);
        BigDecimal latestNav = latestNav(navSeries);
        BigDecimal currentTotalValue = resolveTotalValue(snapshot, currentUnits, latestNav);
        BigDecimal investedUpToEnd = calculateNetInvested(txns, asOfDate);

        LocalDate effectiveFrom = fromDate != null ? fromDate : asOfDate;
        Map.Entry<LocalDate, BigDecimal> startNavEntry = navSeries.floorEntry(effectiveFrom);
        Map.Entry<LocalDate, BigDecimal> endNavEntry = navSeries.floorEntry(asOfDate);

        BigDecimal startNav = startNavEntry != null ? startNavEntry.getValue() : null;
        BigDecimal endNav = endNavEntry != null ? endNavEntry.getValue() : latestNav;
        LocalDate effectiveStartDate = startNavEntry != null ? startNavEntry.getKey() : effectiveFrom;
        LocalDate effectiveEndDate = endNavEntry != null ? endNavEntry.getKey() : asOfDate;

        boolean dataAvailable;
        BigDecimal periodReturnPercent;
        BigDecimal periodCagr;
        BigDecimal periodXirr;

        if (period == PerformancePeriod.SINCE_INCEPTION) {
            BigDecimal overallInvested = resolveInvestedAmount(snapshot, txns);
            dataAvailable = overallInvested != null && overallInvested.compareTo(BigDecimal.ZERO) > 0
                    && currentTotalValue != null;
            periodReturnPercent = dataAvailable
                    ? FinancialMetricsCalculator.calculateAbsoluteReturnPercent(overallInvested, currentTotalValue)
                    : null;
            periodCagr = dataAvailable
                    ? FinancialMetricsCalculator.calculateCagr(overallInvested, currentTotalValue, effectiveFrom, asOfDate)
                    : null;
            List<CashFlow> flows = buildCashFlows(txns, null, asOfDate);
            if (currentTotalValue != null && currentTotalValue.compareTo(BigDecimal.ZERO) > 0) {
                flows.add(new CashFlow(asOfDate, currentTotalValue.doubleValue()));
            }
            periodXirr = FinancialMetricsCalculator.calculateXirr(flows);
            investedUpToEnd = overallInvested;
        } else {
            dataAvailable = startNavEntry != null && endNav != null;
            periodReturnPercent = dataAvailable
                    ? FinancialMetricsCalculator.calculateAbsoluteReturnPercent(startNav, endNav)
                    : null;
            periodCagr = dataAvailable
                    ? FinancialMetricsCalculator.calculateCagr(startNav, endNav, effectiveStartDate, effectiveEndDate)
                    : null;

            List<CashFlow> periodFlows = new ArrayList<>();
            // Include transactions on fromDate in openingUnits so (fromDate, asOfDate] has zero gap or overlap.
            BigDecimal openingUnits = calculateUnitsAsOf(txns, effectiveFrom);
            if (startNav != null && openingUnits.compareTo(BigDecimal.ZERO) > 0) {
                periodFlows.add(new CashFlow(effectiveFrom, -openingUnits.multiply(startNav).doubleValue()));
                periodFlows.addAll(buildCashFlows(txns, effectiveFrom, asOfDate));
            } else {
                periodFlows.addAll(buildCashFlows(txns, null, asOfDate));
            }
            if (currentTotalValue != null && currentTotalValue.compareTo(BigDecimal.ZERO) > 0) {
                periodFlows.add(new CashFlow(asOfDate, currentTotalValue.doubleValue()));
            } else if (currentUnits != null && endNav != null && currentUnits.compareTo(BigDecimal.ZERO) > 0) {
                periodFlows.add(new CashFlow(asOfDate, currentUnits.multiply(endNav).doubleValue()));
            }
            periodXirr = dataAvailable ? FinancialMetricsCalculator.calculateXirr(periodFlows) : null;
        }

        List<BenchmarkComparison> comparisons = computeBenchmarkComparisons(
                effectiveFrom, asOfDate, periodReturnPercent, benchmarkSeries);

        PeriodPerformance result = PeriodPerformance.builder()
                .period(period)
                .periodLabel(period.getLabel())
                .fromDate(effectiveFrom.toString())
                .toDate(asOfDate.toString())
                .dataAvailable(dataAvailable)
                .startNav(startNav)
                .endNav(endNav)
                .fundValue(scaleMoney(currentTotalValue))
                .investedAmount(scaleMoney(investedUpToEnd))
                .absoluteReturnPercent(periodReturnPercent)
                .xirr(periodXirr)
                .cagr(periodCagr)
                .benchmarkComparisons(comparisons)
                .build();

        FundPerformanceCacheDto cacheDto = toCacheDto(userId, assetId, result,
                currentUnits, investedUpToEnd, currentTotalValue);
        performanceMapper.upsertCachedPerformance(cacheDto);

        return result;
    }

    private Funds buildFundsSummary(
            AssetDto asset,
            PeriodPerformance primary,
            FundPerformanceCacheDto primaryRow,
            List<PeriodPerformance> periodPerformances
    ) {
        BigDecimal totalValue = primaryRow.getFundValue() != null ? primaryRow.getFundValue() : primary.getFundValue();
        BigDecimal invested = primaryRow.getInvestedAmount() != null ? primaryRow.getInvestedAmount() : primary.getInvestedAmount();
        BigDecimal absReturn = primaryRow.getAbsoluteReturn() != null
                ? primaryRow.getAbsoluteReturn()
                : (totalValue != null && invested != null
                   ? totalValue.subtract(invested).setScale(2, RoundingMode.HALF_UP) : null);

        return Funds.builder()
                .fundId(asset.getId())
                .fundName(asset.getAssetName())
                .fundType(asset.getAssetSubType())
                .folioNumber(asset.getFolioNumber())
                .isin(asset.getAssetCode())
                .units(primaryRow.getUnits())
                .investedAmount(scaleMoney(invested))
                .totalValue(scaleMoney(totalValue))
                .fundValue(totalValue != null ? scaleMoney(totalValue).doubleValue() : 0.0)
                .nav(primary.getEndNav())
                .navDate(primary.getToDate())
                .absoluteReturn(absReturn)
                .absoluteReturnPercent(primary.getAbsoluteReturnPercent())
                .xirr(primary.getXirr())
                .cagr(primary.getCagr())
                .periodPerformances(periodPerformances)
                .build();
    }

    private FundPerformanceCacheDto toCacheDto(
            Long userId,
            Long assetId,
            PeriodPerformance perf,
            BigDecimal units,
            BigDecimal invested,
            BigDecimal totalValue
    ) {
        BigDecimal absReturn = (totalValue != null && invested != null)
                ? totalValue.subtract(invested).setScale(2, RoundingMode.HALF_UP)
                : null;
        String benchJson = objectMapper.writeValueAsString(
                perf.getBenchmarkComparisons() != null ? perf.getBenchmarkComparisons() : List.of());

        return FundPerformanceCacheDto.builder()
                .userId(userId)
                .assetId(assetId)
                .periodType(perf.getPeriod().name())
                .fromDate(perf.getFromDate())
                .toDate(perf.getToDate())
                .dataAvailable(perf.isDataAvailable())
                .startNav(perf.getStartNav())
                .endNav(perf.getEndNav())
                .units(units)
                .investedAmount(scaleMoney(invested))
                .fundValue(scaleMoney(totalValue))
                .absoluteReturn(absReturn)
                .absoluteReturnPercent(perf.getAbsoluteReturnPercent())
                .xirr(perf.getXirr())
                .cagr(perf.getCagr())
                .benchmarkComparisonsJson(benchJson)
                .build();
    }

    private PeriodPerformance toPeriodPerformance(FundPerformanceCacheDto row, PerformancePeriod period) {
        List<BenchmarkComparison> comparisons = List.of();
        if (row.getBenchmarkComparisonsJson() != null && !row.getBenchmarkComparisonsJson().isBlank()) {
            comparisons = objectMapper.readValue(row.getBenchmarkComparisonsJson(), BENCHMARK_LIST_TYPE);
        }
        return PeriodPerformance.builder()
                .period(period)
                .periodLabel(period.getLabel())
                .fromDate(row.getFromDate())
                .toDate(row.getToDate())
                .dataAvailable(Boolean.TRUE.equals(row.getDataAvailable()))
                .startNav(row.getStartNav())
                .endNav(row.getEndNav())
                .fundValue(scaleMoney(row.getFundValue()))
                .investedAmount(scaleMoney(row.getInvestedAmount()))
                .absoluteReturnPercent(row.getAbsoluteReturnPercent())
                .xirr(row.getXirr())
                .cagr(row.getCagr())
                .benchmarkComparisons(comparisons)
                .build();
    }

    private LazyDataContext loadLazyContext(Long userId) {
        List<TransactionDto> allTransactions = safeList(transactionMapper.selectTransactionsByUserId(userId));
        List<HoldingsSnapshotDto> latestHoldings = safeList(performanceMapper.selectLatestHoldingsByUserId(userId));
        List<BenchmarkHistoryFlatDto> allBenchmarks = safeList(performanceMapper.selectAllBenchmarkHistory());
        return new LazyDataContext(
                groupTransactionsByAsset(allTransactions),
                indexHoldingsByAsset(latestHoldings),
                buildBenchmarkSeries(allBenchmarks)
        );
    }

    private LocalDate resolveAsOfDate(LocalDate requestedEnd, TreeMap<LocalDate, BigDecimal> navSeries, LocalDate fallback) {
        if (requestedEnd != null) {
            return requestedEnd;
        }
        Map.Entry<LocalDate, BigDecimal> last = navSeries.lastEntry();
        if (last != null && !last.getKey().isAfter(fallback)) {
            return last.getKey();
        }
        return fallback;
    }

    private LocalDate resolveFromDate(
            PerformancePeriod period,
            LocalDate customStart,
            List<TransactionDto> txns,
            LocalDate asOfDate
    ) {
        if (period == PerformancePeriod.CUSTOM) {
            return customStart;
        }
        if (period == PerformancePeriod.SINCE_INCEPTION) {
            LocalDate first = findFirstInvestmentDate(txns);
            return first != null ? first : asOfDate;
        }
        return period.getStartDate(asOfDate);
    }

    private List<BenchmarkComparison> computeBenchmarkComparisons(
            LocalDate fromDate,
            LocalDate toDate,
            BigDecimal fundReturnPercent,
            Map<Integer, TreeMap<LocalDate, BigDecimal>> benchmarkSeries
    ) {
        List<BenchmarkComparison> comparisons = new ArrayList<>();

        for (BenchmarkIndex benchmark : BenchmarkIndex.values()) {
            TreeMap<LocalDate, BigDecimal> series = benchmarkSeries.get(benchmark.getResultIndex());
            if (series == null || series.isEmpty()) {
                continue;
            }
            Map.Entry<LocalDate, BigDecimal> startEntry = series.floorEntry(fromDate);
            Map.Entry<LocalDate, BigDecimal> endEntry = series.floorEntry(toDate);

            if (startEntry == null || endEntry == null || !endEntry.getKey().isAfter(startEntry.getKey())) {
                comparisons.add(BenchmarkComparison.builder()
                        .ticker(benchmark.getTicker())
                        .benchmarkName(benchmark.getDisplayName())
                        .resultIndex(benchmark.getResultIndex())
                        .build());
                continue;
            }

            BigDecimal startPrice = startEntry.getValue();
            BigDecimal endPrice = endEntry.getValue();
            BigDecimal returnPct = FinancialMetricsCalculator.calculateAbsoluteReturnPercent(startPrice, endPrice);
            BigDecimal benchCagr = FinancialMetricsCalculator
                    .calculateCagr(startPrice, endPrice, startEntry.getKey(), endEntry.getKey());
            BigDecimal alpha = FinancialMetricsCalculator.calculateAlpha(fundReturnPercent, returnPct);
            Boolean outperformed = alpha != null ? alpha.compareTo(BigDecimal.ZERO) > 0 : null;

            comparisons.add(BenchmarkComparison.builder()
                    .ticker(benchmark.getTicker())
                    .benchmarkName(benchmark.getDisplayName())
                    .resultIndex(benchmark.getResultIndex())
                    .startPrice(startPrice)
                    .endPrice(endPrice)
                    .returnPercent(returnPct)
                    .cagr(benchCagr)
                    .alpha(alpha)
                    .outperformed(outperformed)
                    .build());
        }

        return comparisons;
    }

    private BigDecimal resolveCurrentUnits(HoldingsSnapshotDto snapshot, List<TransactionDto> txns) {
        if (snapshot != null && snapshot.getTotalQuantity() != null) {
            return snapshot.getTotalQuantity();
        }
        TransactionDto lastWithBalance = null;
        LocalDate lastDate = null;
        for (TransactionDto txn : txns) {
            LocalDate date = parseDate(txn.getTransactionDate());
            if (date != null && txn.getUnitBalance() != null
                    && (lastDate == null || !date.isBefore(lastDate))) {
                lastDate = date;
                lastWithBalance = txn;
            }
        }
        if (lastWithBalance != null) {
            return lastWithBalance.getUnitBalance();
        }
        return calculateUnitsAsOf(txns, LocalDate.MAX);
    }

    private BigDecimal resolveTotalValue(HoldingsSnapshotDto snapshot, BigDecimal units, BigDecimal latestNav) {
        if (units != null && latestNav != null) {
            return units.multiply(latestNav).setScale(2, RoundingMode.HALF_UP);
        }
        if (snapshot != null && snapshot.getCurrentValue() != null) {
            return snapshot.getCurrentValue().setScale(2, RoundingMode.HALF_UP);
        }
        return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
    }

    private BigDecimal resolveInvestedAmount(HoldingsSnapshotDto snapshot, List<TransactionDto> txns) {
        if (snapshot != null && snapshot.getInvestedAmount() != null
                && snapshot.getInvestedAmount().compareTo(BigDecimal.ZERO) > 0) {
            return snapshot.getInvestedAmount().setScale(2, RoundingMode.HALF_UP);
        }
        return calculateNetInvested(txns, LocalDate.MAX);
    }

    private BigDecimal calculateNetInvested(List<TransactionDto> txns, LocalDate upToDate) {
        BigDecimal total = BigDecimal.ZERO;
        for (TransactionDto txn : txns) {
            LocalDate date = parseDate(txn.getTransactionDate());
            if (date == null || date.isAfter(upToDate) || txn.getTotalAmount() == null) {
                continue;
            }
            BigDecimal amount = txn.getTotalAmount().abs();
            String type = normalizeType(txn.getTransactionType());
            if (isOutflowType(type)) {
                total = total.add(amount);
            } else if (isRedemptionType(type)) {
                total = total.subtract(amount);
            }
        }
        return total.compareTo(BigDecimal.ZERO) < 0
                ? BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)
                : total.setScale(2, RoundingMode.HALF_UP);
    }

    private BigDecimal calculateUnitsAsOf(List<TransactionDto> txns, LocalDate upToDate) {
        BigDecimal units = BigDecimal.ZERO;
        for (TransactionDto txn : txns) {
            LocalDate date = parseDate(txn.getTransactionDate());
            if (date == null || date.isAfter(upToDate) || txn.getQuantity() == null) {
                continue;
            }
            String type = normalizeType(txn.getTransactionType());
            BigDecimal qty = txn.getQuantity().abs();
            if (wealthManagementConstants.TXN_PURCHASE.equals(type)
                    || wealthManagementConstants.TXN_PURCHASE_SIP.equals(type)
                    || wealthManagementConstants.TXN_SWITCH_IN.equals(type)) {
                units = units.add(qty);
            } else if (wealthManagementConstants.TXN_REDEMPTION.equals(type)
                    || wealthManagementConstants.TXN_SWITCH_OUT.equals(type)) {
                units = units.subtract(qty);
            }
        }
        return units.compareTo(BigDecimal.ZERO) < 0 ? BigDecimal.ZERO : units;
    }

    private List<CashFlow> buildCashFlows(List<TransactionDto> txns, LocalDate afterExclusive, LocalDate upToInclusive) {
        List<CashFlow> flows = new ArrayList<>();
        for (TransactionDto txn : txns) {
            LocalDate date = parseDate(txn.getTransactionDate());
            if (date == null || txn.getTotalAmount() == null) {
                continue;
            }
            if (afterExclusive != null && !date.isAfter(afterExclusive)) {
                continue;
            }
            if (upToInclusive != null && date.isAfter(upToInclusive)) {
                continue;
            }
            double absAmount = txn.getTotalAmount().abs().doubleValue();
            if (absAmount == 0.0) {
                continue;
            }
            String type = normalizeType(txn.getTransactionType());
            if (isOutflowType(type)) {
                flows.add(new CashFlow(date, -absAmount));
            } else if (isInflowType(type)) {
                flows.add(new CashFlow(date, absAmount));
            }
        }
        flows.sort(Comparator.comparing(CashFlow::date));
        return flows;
    }

    private LocalDate findFirstInvestmentDate(List<TransactionDto> txns) {
        LocalDate earliest = null;
        for (TransactionDto txn : txns) {
            if (!isOutflowType(normalizeType(txn.getTransactionType()))) {
                continue;
            }
            LocalDate date = parseDate(txn.getTransactionDate());
            if (date != null && (earliest == null || date.isBefore(earliest))) {
                earliest = date;
            }
        }
        return earliest;
    }

    private Map<Long, List<TransactionDto>> groupTransactionsByAsset(List<TransactionDto> txns) {
        Map<Long, List<TransactionDto>> map = new HashMap<>();
        for (TransactionDto txn : txns) {
            if (txn == null || txn.getAssetId() == null) {
                continue;
            }
            Long assetId = txn.getAssetId().longValue();
            map.computeIfAbsent(assetId, k -> new ArrayList<>()).add(txn);
        }
        return map;
    }

    private Map<Long, HoldingsSnapshotDto> indexHoldingsByAsset(List<HoldingsSnapshotDto> holdings) {
        Map<Long, HoldingsSnapshotDto> map = new HashMap<>();
        for (HoldingsSnapshotDto hs : holdings) {
            if (hs == null || hs.getAssetId() == null) {
                continue;
            }
            map.put(hs.getAssetId(), hs);
        }
        return map;
    }

    /**
     * Builds NAV series exclusively from t_transaction.nav_value overlaid with h_holdings_snapshot.current_price.
     * h_asset_price_history is intentionally not used.
     */
    private TreeMap<LocalDate, BigDecimal> buildMergedNavSeries(
            List<TransactionDto> txns,
            HoldingsSnapshotDto snapshot
    ) {
        TreeMap<LocalDate, BigDecimal> merged = new TreeMap<>();
        for (TransactionDto txn : txns) {
            if (txn.getNavValue() == null || txn.getNavValue().compareTo(BigDecimal.ZERO) <= 0) {
                continue;
            }
            LocalDate date = parseDate(txn.getTransactionDate());
            if (date != null) {
                merged.put(date, txn.getNavValue());
            }
        }
        if (snapshot != null && snapshot.getCurrentPrice() != null
                && snapshot.getCurrentPrice().compareTo(BigDecimal.ZERO) > 0) {
            LocalDate snapDate = parseDate(snapshot.getSnapshotDate());
            if (snapDate != null) {
                merged.put(snapDate, snapshot.getCurrentPrice());
            }
        }
        return merged;
    }

    private Map<Integer, TreeMap<LocalDate, BigDecimal>> buildBenchmarkSeries(List<BenchmarkHistoryFlatDto> rows) {
        Map<Integer, TreeMap<LocalDate, BigDecimal>> map = new HashMap<>();
        for (BenchmarkHistoryFlatDto row : rows) {
            if (row == null || row.getResultIndex() == null || row.getTimestamp() == null) {
                continue;
            }
            BigDecimal price = (row.getAdjcloseAdjclose() != null
                    && row.getAdjcloseAdjclose().compareTo(BigDecimal.ZERO) > 0)
                    ? row.getAdjcloseAdjclose()
                    : row.getQuoteClose();
            if (price == null || price.compareTo(BigDecimal.ZERO) <= 0) {
                continue;
            }
            LocalDate date = Instant.ofEpochSecond(row.getTimestamp()).atZone(ZoneOffset.UTC).toLocalDate();
            map.computeIfAbsent(row.getResultIndex(), k -> new TreeMap<>()).put(date, price);
        }
        return map;
    }

    private record LazyDataContext(
            Map<Long, List<TransactionDto>> txnsByAsset,
            Map<Long, HoldingsSnapshotDto> holdingsByAsset,
            Map<Integer, TreeMap<LocalDate, BigDecimal>> benchmarkSeries
    ) {
    }
}
