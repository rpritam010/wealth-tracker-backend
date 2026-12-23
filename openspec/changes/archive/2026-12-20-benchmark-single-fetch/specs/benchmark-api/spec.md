# Spec Delta

## MODIFIED Requirements

### Requirement: Fetch User Benchmark Data and Yahoo Finance Benchmark
The system SHALL provide an API endpoint that accepts a user ID, retrieves transaction dates and notes (representing fund names) from transaction records, queries asset details from the asset table (`m_asset`), and fetches benchmark historical prices from Yahoo Finance via a single aggregated request per benchmark index rather than per transaction to prevent `429 Too Many Requests` errors.

#### Scenario: Successful benchmark data retrieval for a user
- **WHEN** a request is made to the benchmark API with a valid user ID
- **THEN** the system retrieves the user's transactions and asset details, determines the appropriate benchmark tickers, fetches historical benchmark prices from Yahoo Finance, and returns a consolidated benchmark comparison response.

#### Scenario: User ID not found or has no transactions
- **WHEN** a request is made with a user ID that has no associated transactions or assets
- **THEN** the system returns an appropriate empty or error response gracefully.

#### Scenario: Successful benchmark data retrieval with batching
- **WHEN** a request is made to the benchmark API with a valid user ID
- **THEN** the system retrieves transactions, processes them in batches (e.g., 25 per batch with small pauses), fetches historical benchmark prices from Yahoo Finance successfully without hitting rate limits, and returns the consolidated benchmark response.

#### Scenario: Successful single-fetch benchmark data retrieval
- **WHEN** a request is made to the benchmark API with a valid user ID
- **THEN** the system fetches historical benchmark pricing from Yahoo Finance once per request, maps transaction dates against the benchmark price history, and returns the consolidated response without hitting rate limits.
