# Design

## Context

See proposal.md - Why. The backend architecture follows: `Controller` -> `Orchestrator` (`OrchestratorFactory` / `BaseOrchestrator`) -> `ServiceImpl` -> `Mapper` (MyBatis).

## Goals / Non-Goals

**Goals:**
- Provide a robust API endpoint to fetch user transactions (`transaction_date`, `notes` as fund name) and asset details (`m_asset`).
- Integrate Yahoo Finance public chart/quote API (free, no API key required) to fetch benchmark historical prices.
- Adhere strictly to the existing architectural layers (`Controller`, `Orchestrator`, `Service`, `Mapper`).

**Non-Goals:**
- Paid or subscription-based financial data provider integration.
- Portfolio optimization algorithms beyond benchmark comparison.

## Decisions

- **Yahoo Finance Free API:** Use Yahoo Finance's public chart endpoint (`https://query1.finance.yahoo.com/v8/finance/chart/{ticker}`) which is free and requires no authentication token.
- **Layered Architecture:** Add `BenchmarkController` (or extend `Controller`), `BenchmarkOrchestrator`, `BenchmarkService` / `BenchmarkServiceImpl`, and Yahoo client utility.
- **Data Mapping:** Query transactions joined with or filtered by user ID to extract `transaction_date` and `notes` (fund name), and match with `m_asset` table for asset metadata.

## Risks / Trade-offs

- [Yahoo Finance Rate Limits / Availability] → Mitigation: Implement caching or robust error handling / fallbacks if Yahoo Finance is temporarily unreachable.
- [Ticker Mapping] → Mitigation: Provide default market benchmark (e.g., `^NSEI` or `SPY`) or map fund notes/asset types to standard ticker symbols.
