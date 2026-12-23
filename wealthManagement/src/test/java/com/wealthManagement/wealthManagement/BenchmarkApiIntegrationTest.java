package com.wealthManagement.wealthManagement;

import com.wealthManagement.wealthManagement.constants.wealthManagementConstants;
import com.wealthManagement.wealthManagement.enums.BenchmarkIndex;
import com.wealthManagement.wealthManagement.joiner.serviceImpl.BenchmarkServiceImpl;
import com.wealthManagement.wealthManagement.mybatis.mapper.AssetMapper;
import com.wealthManagement.wealthManagement.mybatis.mapper.BenchmarkQuoteMapper;
import com.wealthManagement.wealthManagement.mybatis.mapper.TransactionMapper;
import com.wealthManagement.wealthManagement.pojo.dto.AssetDto;
import com.wealthManagement.wealthManagement.pojo.dto.BenchmarkHistoryFlatDto;
import com.wealthManagement.wealthManagement.pojo.dto.TransactionDto;
import com.wealthManagement.wealthManagement.pojo.responseBody.AssetDetailMapper;
import com.wealthManagement.wealthManagement.pojo.responseBody.BenchmarkResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.reactive.function.client.ClientRequest;
import org.springframework.web.reactive.function.client.ClientResponse;
import org.springframework.web.reactive.function.client.ExchangeFunction;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

class BenchmarkApiIntegrationTest {

    private static final Properties APP_PROPERTIES = loadApplicationProperties();
    private static final String TEST_BASE_URL = APP_PROPERTIES.getProperty("benchmark.yahoo.chart-base-url");
    private static final String TEST_INTERVAL = APP_PROPERTIES.getProperty("benchmark.yahoo.interval");
    private static final int TEST_HOLIDAY_LOOKBACK_DAYS =
            Integer.parseInt(APP_PROPERTIES.getProperty("benchmark.yahoo.holiday-lookback-days"));
    private static final String SAMPLE_YAHOO_JSON = """
            {
              "chart": {
                "result": [
                  {
                    "meta": {
                      "currency": "INR",
                      "symbol": "^NSEI",
                      "exchangeName": "NSI",
                      "isCMEFuture": false,
                      "fullExchangeName": "NSE",
                      "instrumentType": "INDEX",
                      "firstTradeDate": 1190000700,
                      "regularMarketTime": 1797847868,
                      "hasPrePostMarketData": false,
                      "gmtoffset": 19800,
                      "timezone": "IST",
                      "exchangeTimezoneName": "Asia/Kolkata",
                      "regularMarketPrice": 25562.55,
                      "regularMarketChangePercent": -0.645,
                      "fulldayPrice": 25562.55,
                      "fulldayChange": -166,
                      "fulldayChangePercent": -0.645,
                      "fiftyTwoWeekHigh": 26373.2,
                      "fiftyTwoWeekLow": 22179.9,
                      "regularMarketDayHigh": 25761.15,
                      "regularMarketDayLow": 25532.85,
                      "regularMarketVolume": 0,
                      "longName": "NIFTY 50",
                      "shortName": "NIFTY 50",
                      "chartPreviousClose": 25728.55,
                      "priceHint": 2,
                      "currentTradingPeriod": {
                        "pre": {"timezone": "IST", "end": 1797911100, "start": 1797911100, "gmtoffset": 19800},
                        "regular": {"timezone": "IST", "end": 1797933600, "start": 1797911100, "gmtoffset": 19800},
                        "post": {"timezone": "IST", "end": 1797933600, "start": 1797933600, "gmtoffset": 19800}
                      },
                      "dataGranularity": "1d",
                      "range": "",
                      "validRanges": ["1d", "5d", "1mo", "3mo", "6mo", "1y", "2y", "5y", "10y", "ytd", "max"]
                    },
                    "timestamp": [1797847868],
                    "indicators": {
                      "quote": [
                        {
                          "open": [25730.150390625],
                          "volume": [0],
                          "high": [25761.150390625],
                          "low": [25532.849609375],
                          "close": [25562.55078125]
                        }
                      ],
                      "adjclose": [
                        {
                          "adjclose": [25562.55078125]
                        }
                      ]
                    }
                  }
                ],
                "error": null
              }
            }
            """;
    private static final String EMPTY_YAHOO_JSON = """
            {
              "chart": {
                "result": [
                  {
                    "meta": {"symbol": "^NSEI"},
                    "indicators": {"quote": [{}]}
                  }
                ],
                "error": null
              }
            }
            """;
    private List<TransactionDto> stubTransactions;
    private List<AssetDetailMapper> stubAssets;
    private List<BenchmarkHistoryFlatDto> savedRows;
    private List<ClientRequest> capturedRequests;
    private TransactionMapper transactionMapper;
    private AssetMapper assetMapper;
    private BenchmarkQuoteMapper benchmarkQuoteMapper;

    private static Properties loadApplicationProperties() {
        Properties props = new Properties();
        try (InputStream in = BenchmarkApiIntegrationTest.class.getClassLoader()
                .getResourceAsStream("application.properties")) {
            if (in == null) {
                throw new IllegalStateException("application.properties not found on classpath");
            }
            props.load(in);
            return props;
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to load application.properties", ex);
        }
    }

    @BeforeEach
    void setUp() {
        stubTransactions = new ArrayList<>();
        stubAssets = new ArrayList<>();
        savedRows = new ArrayList<>();
        capturedRequests = new ArrayList<>();

        transactionMapper = new TransactionMapper() {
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
                return stubTransactions;
            }

            @Override
            public List<TransactionDto> selectBenchmarkTransactionsByUserId(Long userId) {
                return stubTransactions;
            }
        };

        assetMapper = new AssetMapper() {
            @Override
            public List<AssetDetailMapper> selectOne() {
                return List.of();
            }

            @Override
            public List<AssetDetailMapper> selectAssetsByUserId(Long userId) {
                return stubAssets;
            }

            @Override
            public void insertAsset(AssetDto assetDto) {
            }

            @Override
            public AssetDto getAssetByFolio(String folioNumber, Long userId) {
                return null;
            }

            @Override
            public AssetDto getAssetByFolioAndIsin(String folioNumber, String isin, Long userId) {
                return null;
            }
        };

        benchmarkQuoteMapper = dto -> savedRows.add(dto);
    }

    private BenchmarkServiceImpl createService(ExchangeFunction exchangeFunction) {
        return createService(exchangeFunction, TEST_BASE_URL, TEST_INTERVAL);
    }

    private BenchmarkServiceImpl createService(ExchangeFunction exchangeFunction, String baseUrl, String interval) {
        return new BenchmarkServiceImpl(
                transactionMapper,
                assetMapper,
                benchmarkQuoteMapper,
                WebClient.builder().exchangeFunction(exchangeFunction),
                new ObjectMapper(),
                baseUrl,
                interval,
                0L,
                TEST_HOLIDAY_LOOKBACK_DAYS
        );
    }

    @Test
    void filtersStampDutyAndBlankNotes_deduplicatesDates_andFetchesAllThreeBenchmarks() {
        TransactionDto purchase1 = TransactionDto.builder()
                .transactionDate("2026-12-21")
                .transactionType("PURCHASE_SIP")
                .folioNumber("F1")
                .notes("AMC=HDFC | Scheme=HDFC Index Fund | ISIN=INF1 | Desc=SIP")
                .build();
        TransactionDto stampDuty = TransactionDto.builder()
                .transactionDate("2026-12-21")
                .transactionType(wealthManagementConstants.STAMP_DUTY_TAX)
                .folioNumber("F1")
                .notes("AMC=HDFC | Scheme=HDFC Index Fund | ISIN=INF1 | Desc=Stamp Duty")
                .build();
        TransactionDto sameDayPurchase2 = TransactionDto.builder()
                .transactionDate("2026-12-21")
                .transactionType("PURCHASE")
                .folioNumber("F2")
                .notes("AMC=SBI | Scheme=SBI Bluechip Fund | ISIN=INF2 | Desc=Purchase")
                .build();
        TransactionDto blankNotes = TransactionDto.builder()
                .transactionDate("2026-12-22")
                .transactionType("PURCHASE")
                .folioNumber("F3")
                .notes("   ")
                .build();

        AssetDetailMapper hdfcAsset = AssetDetailMapper.builder()
                .assetName("HDFC Index Fund")
                .folioNumber("F1")
                .assetTypeCode("MF")
                .build();

        stubTransactions = List.of(purchase1, stampDuty, sameDayPurchase2, blankNotes);
        stubAssets = List.of(hdfcAsset);

        BenchmarkServiceImpl service = createService(request -> {
            capturedRequests.add(request);
            return Mono.just(ClientResponse.create(HttpStatus.OK)
                    .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                    .body(SAMPLE_YAHOO_JSON)
                    .build());
        });

        BenchmarkResponse response = service.getBenchmarkData(1L);

        assertThat(response.getUserId()).isEqualTo(1L);
        assertThat(response.getBenchmarks()).hasSize(2);
        assertThat(response.getBenchmarks().get(0).getFundName()).isEqualTo("HDFC Index Fund");
        assertThat(response.getBenchmarks().get(0).getAssetDetail()).isEqualTo(hdfcAsset);
        assertThat(response.getBenchmarks().get(0).getBenchmarksData()).hasSize(BenchmarkIndex.values().length);
        assertThat(response.getBenchmarks().get(1).getFundName()).isEqualTo("SBI Bluechip Fund");

        assertThat(capturedRequests).hasSize(3);
        assertThat(capturedRequests).extracting(r -> r.url().toString()).containsExactly(
                TEST_BASE_URL + "%5ENSEI?period1=1797811200&period2=1797897600&interval=" + TEST_INTERVAL,
                TEST_BASE_URL + "%5EGSPC?period1=1797811200&period2=1797897600&interval=" + TEST_INTERVAL,
                TEST_BASE_URL + "%5EIXIC?period1=1797811200&period2=1797897600&interval=" + TEST_INTERVAL
        );
        assertThat(capturedRequests.get(0).headers().getFirst(HttpHeaders.USER_AGENT)).contains("Mozilla/5.0");
        assertThat(capturedRequests.get(0).headers().getFirst(HttpHeaders.ACCEPT)).isEqualTo("application/json");

        assertThat(savedRows).hasSize(3);
        assertThat(savedRows).extracting(BenchmarkHistoryFlatDto::getResultIndex).containsExactly(
                BenchmarkIndex.NIFTY_50.getResultIndex(),
                BenchmarkIndex.SP_500.getResultIndex(),
                BenchmarkIndex.NASDAQ.getResultIndex()
        );

        BenchmarkHistoryFlatDto nifty = savedRows.get(0);
        assertThat(nifty.getMetaCurrency()).isEqualTo("INR");
        assertThat(nifty.getMetaSymbol()).isEqualTo("^NSEI");
        assertThat(nifty.getMetaExchangeName()).isEqualTo("NSI");
        assertThat(nifty.getMetaIsCMEFuture()).isFalse();
        assertThat(nifty.getMetaFullExchangeName()).isEqualTo("NSE");
        assertThat(nifty.getMetaInstrumentType()).isEqualTo("INDEX");
        assertThat(nifty.getMetaFirstTradeDate()).isEqualTo(1190000700L);
        assertThat(nifty.getMetaRegularMarketTime()).isEqualTo(1797847868L);
        assertThat(nifty.getMetaHasPrePostMarketData()).isFalse();
        assertThat(nifty.getMetaGmtoffset()).isEqualTo(19800);
        assertThat(nifty.getMetaTimezone()).isEqualTo("IST");
        assertThat(nifty.getMetaExchangeTimezoneName()).isEqualTo("Asia/Kolkata");
        assertThat(nifty.getMetaRegularMarketPrice()).isEqualByComparingTo("25562.55");
        assertThat(nifty.getMetaLongName()).isEqualTo("NIFTY 50");
        assertThat(nifty.getPreTimezone()).isEqualTo("IST");
        assertThat(nifty.getRegularStart()).isEqualTo(1797911100L);
        assertThat(nifty.getPostEnd()).isEqualTo(1797933600L);
        assertThat(nifty.getMetaDataGranularity()).isEqualTo("1d");
        assertThat(nifty.getMetaValidRanges()).contains("\"1d\"").contains("\"max\"");
        assertThat(nifty.getTimestamp()).isEqualTo(1797847868L);
        assertThat(nifty.getQuoteOpen()).isEqualByComparingTo(new BigDecimal("25730.150390625"));
        assertThat(nifty.getQuoteVolume()).isEqualTo(0L);
        assertThat(nifty.getQuoteHigh()).isEqualByComparingTo(new BigDecimal("25761.150390625"));
        assertThat(nifty.getQuoteLow()).isEqualByComparingTo(new BigDecimal("25532.849609375"));
        assertThat(nifty.getQuoteClose()).isEqualByComparingTo(new BigDecimal("25562.55078125"));
        assertThat(nifty.getAdjcloseAdjclose()).isEqualByComparingTo(new BigDecimal("25562.55078125"));
        assertThat(nifty.getChartError()).isNull();
    }

    @Test
    void normalizesExternalizedBaseUrlWithoutTrailingSlash() {
        stubTransactions = List.of(
                TransactionDto.builder()
                        .transactionDate("2026-12-21")
                        .transactionType("PURCHASE")
                        .notes("Scheme=Axis Growth Fund")
                        .build()
        );

        BenchmarkServiceImpl service = createService(
                request -> {
                    capturedRequests.add(request);
                    return Mono.just(ClientResponse.create(HttpStatus.OK)
                            .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                            .body(SAMPLE_YAHOO_JSON)
                            .build());
                },
                "https://custom-proxy.example.com/chart",
                "1wk"
        );

        service.getBenchmarkData(1L);

        assertThat(capturedRequests).extracting(r -> r.url().toString()).containsExactly(
                "https://custom-proxy.example.com/chart/%5ENSEI?period1=1797811200&period2=1797897600&interval=1wk",
                "https://custom-proxy.example.com/chart/%5EGSPC?period1=1797811200&period2=1797897600&interval=1wk",
                "https://custom-proxy.example.com/chart/%5EIXIC?period1=1797811200&period2=1797897600&interval=1wk"
        );
    }

    @Test
    void returnsEmptyBenchmarksWithoutCallingYahoo_whenNoEligibleTransactions() {
        stubTransactions = List.of();
        BenchmarkServiceImpl service = createService(request -> {
            capturedRequests.add(request);
            return Mono.empty();
        });

        BenchmarkResponse response = service.getBenchmarkData(99L);

        assertThat(response.getUserId()).isEqualTo(99L);
        assertThat(response.getBenchmarks()).isEmpty();
        assertThat(capturedRequests).isEmpty();
        assertThat(savedRows).isEmpty();
    }

    @Test
    void isolatesTickerFailure_andContinuesRemainingBenchmarks() {
        AtomicInteger callCount = new AtomicInteger();
        BenchmarkServiceImpl service = createService(request -> {
            callCount.incrementAndGet();
            if (request.url().toString().contains(BenchmarkIndex.SP_500.getEncodedTicker())) {
                return Mono.just(ClientResponse.create(HttpStatus.TOO_MANY_REQUESTS).build());
            }
            return Mono.just(ClientResponse.create(HttpStatus.OK)
                    .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                    .body(SAMPLE_YAHOO_JSON)
                    .build());
        });

        stubTransactions = List.of(
                TransactionDto.builder()
                        .transactionDate("2026-12-21")
                        .transactionType("PURCHASE")
                        .notes("Scheme=Axis Growth Fund")
                        .build()
        );

        BenchmarkResponse response = service.getBenchmarkData(1L);

        assertThat(callCount.get()).isEqualTo(3);
        assertThat(response.getBenchmarks()).hasSize(1);
        assertThat(response.getBenchmarks().get(0).getBenchmarksData()).hasSize(2);
        assertThat(savedRows).extracting(BenchmarkHistoryFlatDto::getResultIndex).containsExactly(
                BenchmarkIndex.NIFTY_50.getResultIndex(),
                BenchmarkIndex.NASDAQ.getResultIndex()
        );
    }

    @Test
    void fallsBackToLookbackWindow_whenExactDateHasNoTradingData() {
        List<URI> uris = new ArrayList<>();
        BenchmarkServiceImpl service = createService(request -> {
            uris.add(request.url());
            boolean isExact = request.url().getQuery().contains("period1=1797811200");
            String body = isExact ? EMPTY_YAHOO_JSON : SAMPLE_YAHOO_JSON;
            return Mono.just(ClientResponse.create(HttpStatus.OK)
                    .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                    .body(body)
                    .build());
        });

        stubTransactions = List.of(
                TransactionDto.builder()
                        .transactionDate("2026-12-21")
                        .transactionType("PURCHASE")
                        .notes("Scheme=Axis Growth Fund")
                        .build()
        );

        BenchmarkResponse response = service.getBenchmarkData(1L);

        assertThat(uris).hasSize(6);
        assertThat(response.getBenchmarks().get(0).getBenchmarksData()).hasSize(3);
        assertThat(savedRows).hasSize(3);
    }
}
