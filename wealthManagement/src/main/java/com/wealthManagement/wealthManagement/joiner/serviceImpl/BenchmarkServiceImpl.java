package com.wealthManagement.wealthManagement.joiner.serviceImpl;

import com.wealthManagement.wealthManagement.constants.wealthManagementConstants;
import com.wealthManagement.wealthManagement.enums.BenchmarkIndex;
import com.wealthManagement.wealthManagement.joiner.service.BenchmarkService;
import com.wealthManagement.wealthManagement.mybatis.mapper.AssetMapper;
import com.wealthManagement.wealthManagement.mybatis.mapper.BenchmarkQuoteMapper;
import com.wealthManagement.wealthManagement.mybatis.mapper.TransactionMapper;
import com.wealthManagement.wealthManagement.pojo.dto.BenchmarkHistoryFlatDto;
import com.wealthManagement.wealthManagement.pojo.dto.TransactionDto;
import com.wealthManagement.wealthManagement.pojo.responseBody.AssetDetailMapper;
import com.wealthManagement.wealthManagement.pojo.responseBody.BenchmarkResponse;
import com.wealthManagement.wealthManagement.pojo.responseBody.BenchmarkResponse.BenchmarkItem;
import com.wealthManagement.wealthManagement.pojo.responseBody.BenchmarkResponse.BenchmarkItem.BenchmarkResult;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.web.reactive.function.client.WebClient;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.net.URI;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.*;

@Service
@Slf4j
public class BenchmarkServiceImpl implements BenchmarkService {

    private final TransactionMapper transactionMapper;
    private final AssetMapper assetMapper;
    private final BenchmarkQuoteMapper benchmarkQuoteMapper;
    private final WebClient webClient;
    private final ObjectMapper objectMapper;
    private final String chartBaseUrl;
    private final String interval;
    private final long requestDelayMs;
    private final int holidayLookbackDays;

    @Autowired
    public BenchmarkServiceImpl(
            TransactionMapper transactionMapper,
            AssetMapper assetMapper,
            BenchmarkQuoteMapper benchmarkQuoteMapper,
            WebClient.Builder webClientBuilder,
            ObjectMapper objectMapper,
            @Value("${benchmark.yahoo.chart-base-url}") String chartBaseUrl,
            @Value("${benchmark.yahoo.interval:" + wealthManagementConstants.DEFAULT_INTERVAL + "}") String interval,
            @Value("${benchmark.yahoo.request-delay-ms:" + wealthManagementConstants.DEFAULT_REQUEST_DELAY_MS + "}") long requestDelayMs,
            @Value("${benchmark.yahoo.holiday-lookback-days:" + wealthManagementConstants.DEFAULT_HOLIDAY_LOOKBACK_DAYS + "}") int holidayLookbackDays
    ) {
        this.transactionMapper = transactionMapper;
        this.assetMapper = assetMapper;
        this.benchmarkQuoteMapper = benchmarkQuoteMapper;
        this.webClient = webClientBuilder
                .defaultHeader(HttpHeaders.USER_AGENT, wealthManagementConstants.BROWSER_USER_AGENT)
                .defaultHeader(HttpHeaders.ACCEPT, MediaType.APPLICATION_JSON_VALUE)
                .build();
        this.objectMapper = objectMapper;
        this.chartBaseUrl = normalizeBaseUrl(chartBaseUrl);
        this.interval = interval;
        this.requestDelayMs = requestDelayMs;
        this.holidayLookbackDays = holidayLookbackDays;
    }

    static String extractFundName(String notes) {
        if (notes == null || notes.isBlank()) {
            return null;
        }
        String[] segments = notes.split(wealthManagementConstants.NOTES_DELIMITER_REGEX);
        for (String segment : segments) {
            String trimmed = segment.trim();
            if (trimmed.regionMatches(true, 0, wealthManagementConstants.SCHEME_PREFIX, 0,
                    wealthManagementConstants.SCHEME_PREFIX.length())) {
                String value = trimmed.substring(wealthManagementConstants.SCHEME_PREFIX.length()).trim();
                return value.isEmpty() ? null : value;
            }
        }
        String fallback = notes.trim();
        return fallback.isEmpty() ? null : fallback;
    }

    private static String normalizeBaseUrl(String baseUrl) {
        String trimmed = trimToEmpty(baseUrl);
        return trimmed.endsWith("/") ? trimmed : trimmed + "/";
    }

    private static String trimToEmpty(String value) {
        return value == null ? "" : value.trim();
    }

    private static String nodeToJsonOrNull(JsonNode node) {
        return (node == null || node.isNull() || node.isMissingNode()) ? null : node.toString();
    }

    private static String textOrNull(JsonNode parent, String field) {
        JsonNode node = parent.get(field);
        return (node == null || node.isNull() || node.isMissingNode()) ? null : node.asString();
    }

    private static Boolean booleanOrNull(JsonNode parent, String field) {
        JsonNode node = parent.get(field);
        return (node == null || node.isNull() || node.isMissingNode()) ? null : node.asBoolean();
    }

    private static Integer intOrNull(JsonNode parent, String field) {
        JsonNode node = parent.get(field);
        return (node == null || node.isNull() || node.isMissingNode()) ? null : node.asInt();
    }

    private static Long longOrNull(JsonNode parent, String field) {
        JsonNode node = parent.get(field);
        return (node == null || node.isNull() || node.isMissingNode()) ? null : node.asLong();
    }

    private static BigDecimal decimalOrNull(JsonNode parent, String field) {
        JsonNode node = parent.get(field);
        return (node == null || node.isNull() || node.isMissingNode()) ? null : node.decimalValue();
    }

    private static Long longAtOrNull(JsonNode arrayNode, int index) {
        if (arrayNode == null || !arrayNode.isArray() || index >= arrayNode.size()) {
            return null;
        }
        JsonNode node = arrayNode.get(index);
        return (node == null || node.isNull() || node.isMissingNode()) ? null : node.asLong();
    }

    private static BigDecimal decimalAtOrNull(JsonNode arrayNode, int index) {
        if (arrayNode == null || !arrayNode.isArray() || index >= arrayNode.size()) {
            return null;
        }
        JsonNode node = arrayNode.get(index);
        return (node == null || node.isNull() || node.isMissingNode()) ? null : node.decimalValue();
    }

    @Override
    public final BenchmarkResponse getBenchmarkData(Long userId) {
        BenchmarkResponse response = new BenchmarkResponse();
        response.setUserId(userId);
        response.setBenchmarks(List.of());

        List<TransactionDto> rawTransactions = transactionMapper.selectBenchmarkTransactionsByUserId(userId);
        if (CollectionUtils.isEmpty(rawTransactions)) {
            log.info("No benchmark-eligible transactions found for userId={}", userId);
            return response;
        }

        List<QualifiedTxn> qualifiedTransactions = new ArrayList<>();
        Set<String> uniqueDates = new LinkedHashSet<>();

        for (TransactionDto txn : rawTransactions) {
            if (txn == null) {
                continue;
            }
            if (wealthManagementConstants.STAMP_DUTY_TAX.equalsIgnoreCase(trimToEmpty(txn.getTransactionType()))) {
                continue;
            }
            String fundName = extractFundName(txn.getNotes());
            if (fundName == null || fundName.isBlank()) {
                continue;
            }
            String dateStr = trimToEmpty(txn.getTransactionDate());
            if (dateStr.isEmpty()) {
                continue;
            }
            try {
                // Validate yyyy-MM-dd format early before adding to unique date set.
                LocalDate.parse(dateStr);
            } catch (Exception ex) {
                log.warn("Skipping transaction with unparseable date '{}' for userId={}", dateStr, userId);
                continue;
            }
            qualifiedTransactions.add(new QualifiedTxn(dateStr, fundName, txn.getFolioNumber()));
            uniqueDates.add(dateStr);
        }

        if (qualifiedTransactions.isEmpty()) {
            log.info("No transactions remained after filtering STAMP_DUTY_TAX and blank notes for userId={}", userId);
            return response;
        }

        List<AssetDetailMapper> assets = assetMapper.selectAssetsByUserId(userId);
        if (assets == null) {
            assets = List.of();
        }

        // Fetch Yahoo Finance exactly once per (uniqueDate, benchmarkIndex) and persist into t_benchmark_history.
        Map<String, List<BenchmarkResult>> resultsByDate = new LinkedHashMap<>();
        boolean firstRequest = true;

        for (String dateStr : uniqueDates) {
            LocalDate date = LocalDate.parse(dateStr);
            long period1 = date.atStartOfDay(ZoneOffset.UTC).toEpochSecond();
            long period2 = period1 + wealthManagementConstants.SECONDS_PER_DAY;
            List<BenchmarkResult> dateResults = new ArrayList<>();

            for (BenchmarkIndex benchmark : BenchmarkIndex.values()) {
                if (!firstRequest && requestDelayMs > 0) {
                    pauseQuietly(requestDelayMs);
                }
                firstRequest = false;

                BenchmarkHistoryFlatDto latestRow = fetchAndPersistBenchmark(benchmark, dateStr, period1, period2);
                if (latestRow != null) {
                    BenchmarkResult result = new BenchmarkResult();
                    result.setTicker(benchmark.getTicker());
                    result.setBenchmarkName(benchmark.getDisplayName());
                    result.setPriceData(latestRow);
                    dateResults.add(result);
                }
            }
            resultsByDate.put(dateStr, dateResults);
        }

        List<BenchmarkItem> items = new ArrayList<>();
        for (QualifiedTxn qt : qualifiedTransactions) {
            BenchmarkItem item = new BenchmarkItem();
            item.setFundName(qt.fundName());
            item.setTransactionDate(qt.transactionDate());
            item.setAssetDetail(findMatchingAsset(assets, qt.fundName(), qt.folioNumber()));
            item.setBenchmarksData(resultsByDate.getOrDefault(qt.transactionDate(), List.of()));
            items.add(item);
        }

        response.setBenchmarks(items);
        return response;
    }

    private BenchmarkHistoryFlatDto fetchAndPersistBenchmark(
            BenchmarkIndex benchmark,
            String dateStr,
            long period1,
            long period2
    ) {
        try {
            List<BenchmarkHistoryFlatDto> rows = fetchAndParse(benchmark, period1, period2);
            if (rows.isEmpty()) {
                // Non-trading day fallback (weekends/market holidays): retry once with lookback window.
                long lookbackPeriod1 = period1 - (holidayLookbackDays * wealthManagementConstants.SECONDS_PER_DAY);
                log.info("No Yahoo data for ticker={} date={} in exact window; retrying {}d lookback",
                        benchmark.getTicker(), dateStr, holidayLookbackDays);
                List<BenchmarkHistoryFlatDto> fallbackRows = fetchAndParse(benchmark, lookbackPeriod1, period2);
                if (fallbackRows.isEmpty()) {
                    log.warn("No benchmark rows returned for ticker={} date={} even after lookback",
                            benchmark.getTicker(), dateStr);
                    return null;
                }
                BenchmarkHistoryFlatDto latest = fallbackRows.get(fallbackRows.size() - 1);
                benchmarkQuoteMapper.insertBenchmarkHistory(latest);
                return latest;
            }

            for (BenchmarkHistoryFlatDto row : rows) {
                benchmarkQuoteMapper.insertBenchmarkHistory(row);
            }
            return rows.get(rows.size() - 1);
        } catch (Exception ex) {
            log.error("Failed to fetch/persist benchmark ticker={} date={}: {}",
                    benchmark.getTicker(), dateStr, ex.getMessage());
            return null;
        }
    }

    private List<BenchmarkHistoryFlatDto> fetchAndParse(BenchmarkIndex benchmark, long period1, long period2) {
        String url = chartBaseUrl + benchmark.getEncodedTicker()
                + "?" + wealthManagementConstants.PARAM_PERIOD_1 + "=" + period1
                + "&" + wealthManagementConstants.PARAM_PERIOD_2 + "=" + period2
                + "&" + wealthManagementConstants.PARAM_INTERVAL + "=" + interval;
        // Use URI.create so %5E is not double-encoded to %255E.
        URI uri = URI.create(url);

        String body = webClient.get()
                .uri(uri)
                .retrieve()
                .bodyToMono(String.class)
                .block();

        if (body == null || body.isBlank()) {
            return List.of();
        }
        return parseChartResponse(body, benchmark.getResultIndex());
    }

    final List<BenchmarkHistoryFlatDto> parseChartResponse(String json, int resultIndex) {
        JsonNode root = objectMapper.readTree(json);
        JsonNode chart = root.path(wealthManagementConstants.FIELD_CHART);
        JsonNode errorNode = chart.get(wealthManagementConstants.FIELD_ERROR);
        String chartError = (errorNode == null || errorNode.isNull()) ? null : errorNode.toString();

        JsonNode results = chart.path(wealthManagementConstants.FIELD_RESULT);
        if (!results.isArray() || results.isEmpty()) {
            if (chartError != null) {
                log.warn("Yahoo Finance returned chart.error={} for resultIndex={}", chartError, resultIndex);
            }
            return List.of();
        }

        List<BenchmarkHistoryFlatDto> rows = new ArrayList<>();
        JsonNode result = results.get(0);
        JsonNode meta = result.path(wealthManagementConstants.FIELD_META);
        JsonNode tradingPeriod = meta.path(wealthManagementConstants.FIELD_CURRENT_TRADING_PERIOD);
        JsonNode pre = tradingPeriod.path(wealthManagementConstants.FIELD_PRE);
        JsonNode regular = tradingPeriod.path(wealthManagementConstants.FIELD_REGULAR);
        JsonNode post = tradingPeriod.path(wealthManagementConstants.FIELD_POST);

        JsonNode timestamps = result.path(wealthManagementConstants.FIELD_TIMESTAMP);
        if (!timestamps.isArray() || timestamps.isEmpty()) {
            return List.of();
        }

        JsonNode quoteNode = result.path(wealthManagementConstants.FIELD_INDICATORS)
                .path(wealthManagementConstants.FIELD_QUOTE).path(0);
        JsonNode adjCloseNode = result.path(wealthManagementConstants.FIELD_INDICATORS)
                .path(wealthManagementConstants.FIELD_ADJCLOSE).path(0)
                .path(wealthManagementConstants.FIELD_ADJCLOSE);
        String validRangesJson = nodeToJsonOrNull(meta.get(wealthManagementConstants.FIELD_VALID_RANGES));

        for (int i = 0; i < timestamps.size(); i++) {
            JsonNode tsNode = timestamps.get(i);
            if (tsNode == null || tsNode.isNull()) {
                continue;
            }

            BenchmarkHistoryFlatDto dto = BenchmarkHistoryFlatDto.builder()
                    .resultIndex(resultIndex)
                    .metaCurrency(textOrNull(meta, "currency"))
                    .metaSymbol(textOrNull(meta, "symbol"))
                    .metaExchangeName(textOrNull(meta, "exchangeName"))
                    .metaIsCMEFuture(booleanOrNull(meta, "isCMEFuture"))
                    .metaFullExchangeName(textOrNull(meta, "fullExchangeName"))
                    .metaInstrumentType(textOrNull(meta, "instrumentType"))
                    .metaFirstTradeDate(longOrNull(meta, "firstTradeDate"))
                    .metaRegularMarketTime(longOrNull(meta, "regularMarketTime"))
                    .metaHasPrePostMarketData(booleanOrNull(meta, "hasPrePostMarketData"))
                    .metaGmtoffset(intOrNull(meta, "gmtoffset"))
                    .metaTimezone(textOrNull(meta, "timezone"))
                    .metaExchangeTimezoneName(textOrNull(meta, "exchangeTimezoneName"))
                    .metaRegularMarketPrice(decimalOrNull(meta, "regularMarketPrice"))
                    .metaRegularMarketChangePercent(decimalOrNull(meta, "regularMarketChangePercent"))
                    .metaFulldayPrice(decimalOrNull(meta, "fulldayPrice"))
                    .metaFulldayChange(decimalOrNull(meta, "fulldayChange"))
                    .metaFulldayChangePercent(decimalOrNull(meta, "fulldayChangePercent"))
                    .metaFiftyTwoWeekHigh(decimalOrNull(meta, "fiftyTwoWeekHigh"))
                    .metaFiftyTwoWeekLow(decimalOrNull(meta, "fiftyTwoWeekLow"))
                    .metaRegularMarketDayHigh(decimalOrNull(meta, "regularMarketDayHigh"))
                    .metaRegularMarketDayLow(decimalOrNull(meta, "regularMarketDayLow"))
                    .metaRegularMarketVolume(longOrNull(meta, "regularMarketVolume"))
                    .metaLongName(textOrNull(meta, "longName"))
                    .metaShortName(textOrNull(meta, "shortName"))
                    .metaChartPreviousClose(decimalOrNull(meta, "chartPreviousClose"))
                    .metaPriceHint(intOrNull(meta, "priceHint"))
                    .preTimezone(textOrNull(pre, "timezone"))
                    .preStart(longOrNull(pre, "start"))
                    .preEnd(longOrNull(pre, "end"))
                    .preGmtoffset(intOrNull(pre, "gmtoffset"))
                    .regularTimezone(textOrNull(regular, "timezone"))
                    .regularStart(longOrNull(regular, "start"))
                    .regularEnd(longOrNull(regular, "end"))
                    .regularGmtoffset(intOrNull(regular, "gmtoffset"))
                    .postTimezone(textOrNull(post, "timezone"))
                    .postStart(longOrNull(post, "start"))
                    .postEnd(longOrNull(post, "end"))
                    .postGmtoffset(intOrNull(post, "gmtoffset"))
                    .metaDataGranularity(textOrNull(meta, "dataGranularity"))
                    .metaRange(textOrNull(meta, "range"))
                    .metaValidRanges(validRangesJson)
                    .timestamp(tsNode.asLong())
                    .quoteVolume(longAtOrNull(quoteNode.path(wealthManagementConstants.FIELD_VOLUME), i))
                    .quoteOpen(decimalAtOrNull(quoteNode.path(wealthManagementConstants.FIELD_OPEN), i))
                    .quoteHigh(decimalAtOrNull(quoteNode.path(wealthManagementConstants.FIELD_HIGH), i))
                    .quoteLow(decimalAtOrNull(quoteNode.path(wealthManagementConstants.FIELD_LOW), i))
                    .quoteClose(decimalAtOrNull(quoteNode.path(wealthManagementConstants.FIELD_CLOSE), i))
                    .adjcloseAdjclose(decimalAtOrNull(adjCloseNode, i))
                    .chartError(chartError)
                    .build();

            rows.add(dto);
        }

        return rows;
    }

    private AssetDetailMapper findMatchingAsset(List<AssetDetailMapper> assets, String fundName, String folioNumber) {
        for (AssetDetailMapper asset : assets) {
            if (asset == null) {
                continue;
            }
            if (folioNumber != null && folioNumber.equals(asset.getFolioNumber())
                    && fundName.equalsIgnoreCase(trimToEmpty(asset.getAssetName()))) {
                return asset;
            }
        }
        for (AssetDetailMapper asset : assets) {
            if (asset != null && fundName.equalsIgnoreCase(trimToEmpty(asset.getAssetName()))) {
                return asset;
            }
        }
        return null;
    }

    private void pauseQuietly(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        }
    }

    private record QualifiedTxn(String transactionDate, String fundName, String folioNumber) {
    }
}
