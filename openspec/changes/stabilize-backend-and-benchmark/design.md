# Design

## Context

See [proposal.md](proposal.md). `BenchmarkHistoryFlatDto` and `BenchmarkQuoteMapper.xml` already match the 50-column `t_benchmark_history` DDL (`PRIMARY KEY (timestamp, result_index)`). Spring Boot `4.0.6` provides `WebClientAutoConfiguration` (`spring-boot-webclient`) and Jackson 3 (`tools.jackson.databind.ObjectMapper`, `JsonNode`).

## Decisions

- **Ticker → `result_index` mapping (`BenchmarkIndex` enum):** Fixed deterministic indices in `enums/BenchmarkIndex.java` prevent primary key collisions on `(timestamp, result_index)` when storing all three benchmarks in `t_benchmark_history`:
  - `NIFTY_50` (`0`) → `^NSEI` (`NIFTY 50`)
  - `SP_500` (`1`) → `^GSPC` (`S&P 500`)
  - `NASDAQ` (`2`) → `^IXIC` (`NASDAQ`)
- **Constants & externalized config:** Shared literals live in `constants/wealthManagementConstants.java`; Yahoo Finance base URL (`benchmark.yahoo.chart-base-url`), interval, request delay, and lookback days live in `application.properties` and are injected via `@Value`.
- **Pre-encoded `URI`:** Construct `java.net.URI.create(...)` with `%5ENSEI` / `%5EGSPC` / `%5EIXIC` so `WebClient` never double-encodes `%5E` to `%255E`.
- **Filtering & Deduplication:** SQL excludes `UPPER(transaction_type) != 'STAMP_DUTY_TAX'` and blank/null `notes`; Java re-verifies after extracting `Scheme=...` from CAS pipe-delimited notes. Dates are collected in a `LinkedHashSet<String>` so each unique `(date, ticker)` hits Yahoo Finance at most once.
- **Non-trading days:** If `[period1, period2]` returns an empty `timestamp` array (e.g., weekend/market holiday), retry once with `[period1 - 5 days, period2]` and use the latest bar at or before the transaction date; skip cleanly if still empty.
- **Polite throttling:** Short pause (150ms default, configurable for tests) between Yahoo requests plus browser `User-Agent` and `Accept` headers.
- **Idempotent persistence:** `ON DUPLICATE KEY UPDATE` updates `meta.regularMarketPrice`, `quote.volume`, `quote.open`, `quote.high`, `quote.low`, `quote.close`, `adjclose.adjclose`, and `chart.error`.
- **Jackson 3 compatibility:** Use `tools.jackson.databind.ObjectMapper` and `tools.jackson.databind.JsonNode`.
