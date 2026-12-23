# Spec Delta

## Purpose

Provides a benchmark comparison capability by querying user transactions (dates and notes as fund names) and asset details (`m_asset`), and fetching free historical benchmark data from Yahoo Finance.

## ADDED Requirements

### Requirement: Fetch User Benchmark Data and Yahoo Finance Benchmark
The system SHALL provide an API endpoint that accepts a user ID, retrieves transaction dates and notes (representing fund names) from transaction records, queries asset details from the asset table (`m_asset`), and fetches benchmark historical prices from Yahoo Finance.

#### Scenario: Successful benchmark data retrieval for a user
- **WHEN** a request is made to the benchmark API with a valid user ID
- **THEN** the system retrieves the user's transactions and asset details, determines the appropriate benchmark tickers, fetches historical benchmark prices from Yahoo Finance for free, and returns a consolidated benchmark comparison response.

#### Scenario: User ID not found or has no transactions
- **WHEN** a request is made with a user ID that has no associated transactions or assets
- **THEN** the system returns an appropriate empty or error response gracefully.
