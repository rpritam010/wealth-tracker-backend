# Spec Delta

## Purpose

Computes and caches mutual fund performance metrics (NAV, total value, invested amount, XIRR, CAGR, and absolute returns) across parameter-driven periods (`MONTHLY`, `QUARTERLY`, `YEARLY`, `FIVE_YEARLY`, `SINCE_INCEPTION`, and `CUSTOM`) with benchmark comparisons against stored market indices, without depending on `h_asset_price_history`.

## ADDED Requirements

### Requirement: Parameter-Driven Performance Period Selection
The system SHALL accept `userId` (required), `period` (optional: `MONTHLY`, `QUARTERLY`, `YEARLY`, `FIVE_YEARLY`, `SINCE_INCEPTION`, `CUSTOM`), `startDate` (optional, required for `CUSTOM`), `endDate` (optional, required for `CUSTOM`), and `forceRefresh` (optional, default `false`) on `POST /api/getPerformanceDate`.

#### Scenario: Specific period requested
- **WHEN** a client requests `POST /api/getPerformanceDate?userId=1&period=YEARLY`
- **THEN** the system returns performance for every fund of user `1` containing only the `YEARLY` period breakdown.

#### Scenario: Custom date range requested
- **WHEN** a client requests `POST /api/getPerformanceDate?userId=1&period=CUSTOM&startDate=2025-01-01&endDate=2025-12-31`
- **THEN** the system computes or retrieves cached performance strictly for `[2025-01-01, 2025-12-31]`.

#### Scenario: Invalid custom range rejected
- **WHEN** `period=CUSTOM` is requested without `startDate`/`endDate` or with `startDate > endDate`
- **THEN** the system throws `IllegalArgumentException`.

#### Scenario: No period specified returns all standard periods
- **WHEN** a client omits `period`
- **THEN** the system returns all standard periods (`MONTHLY`, `QUARTERLY`, `YEARLY`, `FIVE_YEARLY`, `SINCE_INCEPTION`).

### Requirement: Database-Backed Performance Caching
The system SHALL persist computed fund performance rows in `h_fund_performance` keyed uniquely by `(user_id, asset_id, period_type, from_date, to_date)` and serve subsequent requests directly from `h_fund_performance` without recalculating unless `forceRefresh=true` or cache entries were invalidated by a new CAS import.

#### Scenario: Repeat request hits DB cache without recalculating
- **WHEN** a fund's performance for a given `(user_id, asset_id, period_type, from_date, to_date)` already exists in `h_fund_performance` and `forceRefresh` is `false`
- **THEN** the system returns the cached row directly without querying `t_transaction` or `t_benchmark_history` or recomputing XIRR/CAGR.

#### Scenario: Force refresh recomputes and updates cache
- **WHEN** `forceRefresh=true` is supplied
- **THEN** the system recomputes metrics and updates `h_fund_performance` via `ON DUPLICATE KEY UPDATE`.

### Requirement: NAV Resolution Without `h_asset_price_history`
The system SHALL derive fund NAV series from `h_holdings_snapshot` and `t_transaction` only, without querying `h_asset_price_history`.

#### Scenario: NAV series uses transactions and holdings snapshots
- **WHEN** performance is computed for a fund
- **THEN** `h_asset_price_history` is never queried; NAVs come from `t_transaction.nav_value` overlaid with `h_holdings_snapshot.current_price`.
