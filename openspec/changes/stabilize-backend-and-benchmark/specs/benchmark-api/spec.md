# Spec Delta

## MODIFIED Requirements

### Requirement: Fetch User Benchmark Data and Yahoo Finance Benchmark
The system SHALL provide an API endpoint that accepts a valid user ID, retrieves transaction dates and notes (representing fund names) from `t_transaction` excluding `STAMP_DUTY_TAX` rows and blank/null `notes`, queries asset details from `m_asset`, deduplicates unique transaction dates, and fetches historical benchmark prices from Yahoo Finance for `^NSEI`, `^GSPC`, and `^IXIC` using browser-mimicking headers (`User-Agent`, `Accept`) to successfully bypass `429 Too Many Requests` bot-protection blocks.

#### Scenario: Successful benchmark data retrieval for a user
- **WHEN** a request is made to the benchmark API with a valid user ID
- **THEN** the system retrieves qualifying non-`STAMP_DUTY_TAX` transactions with non-blank notes, deduplicates dates, fetches `^NSEI`, `^GSPC`, and `^IXIC` from Yahoo Finance once per unique `(date, ticker)`, persists rows to `t_benchmark_history`, and returns the consolidated benchmark comparison response.

#### Scenario: User ID not found or has no transactions
- **WHEN** a request is made with a user ID that has no associated qualifying transactions
- **THEN** the system returns HTTP `200 OK` with an empty `benchmarks` list without calling Yahoo Finance.

#### Scenario: Successful benchmark data retrieval with batching
- **WHEN** a request is made to the benchmark API with a valid user ID
- **THEN** the system retrieves transactions, processes them in batches (e.g., 25 per batch with small pauses), fetches historical benchmark prices from Yahoo Finance successfully without hitting rate limits, and returns the consolidated benchmark response.

#### Scenario: Successful single-fetch benchmark data retrieval
- **WHEN** a request is made to the benchmark API with a valid user ID
- **THEN** the system fetches historical benchmark pricing from Yahoo Finance once per unique `(date, ticker)` per request, maps transaction dates against the benchmark price history, and returns the consolidated response without hitting rate limits.

#### Scenario: Successful benchmark data retrieval with browser User-Agent headers
- **WHEN** a request is made to the benchmark API with a valid user ID
- **THEN** the system attaches browser User-Agent and Accept headers to the Yahoo Finance API call, successfully retrieves the historical benchmark data without getting blocked by `429`, and returns the consolidated response.

#### Scenario: Upstream benchmark fetch fails
- **WHEN** Yahoo Finance returns an error or empty response for a specific ticker or date
- **THEN** the system logs the failure and continues processing remaining dates and tickers gracefully.
