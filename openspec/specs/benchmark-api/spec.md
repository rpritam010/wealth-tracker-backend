# benchmark-api Specification

## Purpose

Provides a benchmark comparison capability by querying user transactions (dates and notes as fund names) and asset details (`m_asset`), and fetching free historical benchmark data from Yahoo Finance.

## Requirements

### Requirement: Fetch User Benchmark Data and Yahoo Finance Benchmark
The system SHALL provide an API endpoint that accepts a user ID, retrieves transaction dates and notes (representing fund names) from transaction records, queries asset details from the asset table (`m_asset`), and fetches benchmark historical prices from Yahoo Finance using browser-mimicking headers (`User-Agent`, `Accept`) to successfully bypass `429 Too Many Requests` bot-protection blocks.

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

#### Scenario: Successful benchmark data retrieval with browser User-Agent headers
- **WHEN** a request is made to the benchmark API with a valid user ID
- **THEN** the system attaches browser User-Agent and Accept headers to the Yahoo Finance API call, successfully retrieves the historical benchmark data without getting blocked by `429`, and returns the consolidated response.
