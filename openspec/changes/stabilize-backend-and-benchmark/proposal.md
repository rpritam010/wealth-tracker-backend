# Proposal

## Why

The benchmark API (`POST /api/benchmark?userId=`) currently fails at startup and runtime because `BenchmarkService` has no implementation, `schema.sql` drops `t_benchmark_history` in favor of an unused `t_benchmark_quote` table, `TransactionMapper` does not filter out `STAMP_DUTY_TAX` or blank-note rows, and `BenchmarkApiIntegrationTest` swallows all exceptions. Implementing `BenchmarkServiceImpl` and aligning the schema, mapper, and tests enables full multi-benchmark (`^NSEI`, `^GSPC`, `^IXIC`) Yahoo Finance ingestion into `t_benchmark_history`.

## What Changes

- Update `schema.sql` to create the 50-column `t_benchmark_history` table (`PRIMARY KEY (timestamp, result_index)`) instead of dropping it and creating `t_benchmark_quote`.
- Add `TransactionMapper.selectBenchmarkTransactionsByUserId(userId)` excluding `STAMP_DUTY_TAX` rows and blank/null `notes` rows.
- Implement `BenchmarkServiceImpl` to:
  - Read qualifying transactions (`user_id`, `transaction_date`, `notes`) and exclude `STAMP_DUTY_TAX` and blank-note rows.
  - Deduplicate unique `transaction_date` values so Yahoo Finance is never called multiple times for the same date and ticker.
  - Fetch all three benchmarks for every unique date using browser-like `User-Agent`/`Accept` headers: `^NSEI` (`result_index=0`), `^GSPC` (`result_index=1`), and `^IXIC` (`result_index=2`).
  - Parse all 50 Yahoo Finance chart fields into `BenchmarkHistoryFlatDto` and persist rows into `t_benchmark_history` via `BenchmarkQuoteMapper.insertBenchmarkHistory`.
- Expand `BenchmarkQuoteMapper.xml` `ON DUPLICATE KEY UPDATE` clause to refresh OHLCV, `adjclose.adjclose`, and `chart.error` on re-run.
- Replace the exception-swallowing `BenchmarkApiIntegrationTest` with deterministic Mockito unit tests verifying parsing, filtering, deduplication, multi-ticker `result_index` assignment, and error handling.

## Capabilities

### Modified Capabilities
- `benchmark-api`: Filter out `STAMP_DUTY_TAX` and missing-fund-name `notes` rows, deduplicate unique transaction dates, and fetch `^NSEI`, `^GSPC`, and `^IXIC` once per unique date using UTC epoch `period1`/`period2`.
- `benchmark-storage`: Persist the full Yahoo Finance chart response into `t_benchmark_history` using deterministic `result_index` per ticker (`0` = `^NSEI`, `1` = `^GSPC`, `2` = `^IXIC`) matching `PRIMARY KEY (timestamp, result_index)`.

## Impact

- **Modified:** `schema.sql`, `TransactionMapper.java`, `TransactionMapper.xml`, `BenchmarkQuoteMapper.xml`, `BenchmarkApiIntegrationTest.java`.
- **Added:** `BenchmarkServiceImpl.java`.
- **Compatibility:** Preserves `POST /api/benchmark?userId=` and existing `BenchmarkResponse` structure.
