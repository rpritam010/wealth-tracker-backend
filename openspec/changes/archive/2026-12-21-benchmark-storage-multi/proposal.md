# Proposal

## Why

To fetch and persist historical benchmark data reliably without relying on real-time external API calls during user queries, we need to convert transaction dates from `t_transaction` into epoch timestamps (`period1` and `period2`), query Yahoo Finance with multiple benchmark tickers (e.g., S&P 500 `^GSPC`, NIFTY 50 `^NSEI`, NASDAQ `^IXIC`), and store the fetched benchmark pricing data into a dedicated database table (`t_benchmark_history` or similar).

## What Changes

- **NEW** Database table (`t_benchmark_history`) to store historical benchmark data for transaction dates across multiple benchmarks (e.g. `^GSPC`, `^NSEI`, `^IXIC`).
- **NEW** MyBatis mapper and XML for saving and retrieving benchmark history records.
- **MODIFIED** `BenchmarkServiceImpl` to convert transaction dates to epoch timestamps, query Yahoo Finance for 3 distinct benchmarks per transaction date range, and store/retrieve the benchmark results from the database.

## Capabilities

### New Capabilities
- `benchmark-storage`: Database storage and epoch-based multi-benchmark retrieval from Yahoo Finance.

## Impact

- Adds a new database table for benchmark history.
- Adds MyBatis mapper and service logic supporting multiple benchmarks (`^GSPC`, `^NSEI`, `^IXIC`).
