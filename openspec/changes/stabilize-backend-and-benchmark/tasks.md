# Tasks

## 1. Benchmark History API Implementation

- [x] 1.1 Update `schema.sql` to create the 50-column `t_benchmark_history` table (`PRIMARY KEY (timestamp, result_index)`) instead of dropping it for `t_benchmark_quote`.
- [x] 1.2 Add `selectBenchmarkTransactionsByUserId` in `TransactionMapper.java` and `TransactionMapper.xml` excluding `STAMP_DUTY_TAX` and blank/null `notes`, and expand `BenchmarkQuoteMapper.xml` `ON DUPLICATE KEY UPDATE` to refresh OHLCV, `adjclose.adjclose`, and `chart.error`.
- [x] 1.3 Implement `BenchmarkServiceImpl.java` using `WebClient.Builder` and Jackson 3 to deduplicate unique transaction dates, fetch `BenchmarkIndex` values (`^NSEI`/`0`, `^GSPC`/`1`, `^IXIC`/`2`), parse all 50 fields into `BenchmarkHistoryFlatDto`, persist via `BenchmarkQuoteMapper.insertBenchmarkHistory`, and return `BenchmarkResponse`.
- [x] 1.4 Replace `BenchmarkApiIntegrationTest.java` with deterministic unit tests covering exact JSON parsing, `STAMP_DUTY_TAX`/blank-note filtering, date deduplication, 3-ticker `result_index` assignment, holiday fallback, empty-user short-circuit, error isolation, and externalized URL normalization.
- [x] 1.5 Extract benchmark literals into `constants/wealthManagementConstants.java`, replace the ticker list with `enums/BenchmarkIndex.java`, and externalize Yahoo Finance properties in `application.properties`.

## 2. Verification

- [x] 2.1 Run `./mvnw test -Dtest=BenchmarkApiIntegrationTest` and `./mvnw package -DskipTests` using JDK 17 and verify both succeed cleanly.

## Workflow follow-up

- Archive the change with `/openspec-archive-change` after live MySQL/Yahoo Finance smoke testing and approval.
