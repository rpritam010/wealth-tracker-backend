# benchmark-storage Specification

## Purpose

Provides storage and epoch-based retrieval of multiple benchmarks (S&P 500, NIFTY 50, NASDAQ) from Yahoo Finance using transaction dates from `t_transaction`.

## Requirements

### Requirement: Multi-Benchmark Storage and Epoch Query
The system SHALL convert transaction dates into epoch timestamps (`period1`, `period2`), query Yahoo Finance for at least 3 benchmark indices (e.g., `^GSPC`, `^NSEI`, `^IXIC`), and store the results in a dedicated benchmark history database table.

#### Scenario: Successful epoch conversion and multi-benchmark storage
- **WHEN** the benchmark API is invoked for a user ID
- **THEN** transaction dates are converted to epoch timestamps, Yahoo Finance is queried for multiple benchmarks using epoch parameters, data is stored in the database, and the consolidated multi-benchmark response is returned.
