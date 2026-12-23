# Design

## Context

See [proposal.md](proposal.md). Existing tables: `m_user`, `m_portfolio`, `m_asset`, `t_transaction`, `h_holdings_snapshot`, `h_asset_price_history`, and `t_benchmark_history`.

## Decisions

1. **Batch-load data (zero N+1):** Load user, assets, transactions (reusing `TransactionMapper.selectTransactionsByUserId`), latest holdings snapshots, all asset price history rows, and `t_benchmark_history` once per request.
2. **NAV & Total Value Resolution:**
   - Units: latest `h_holdings_snapshot.total_quantity` → fallback to latest `t_transaction.unit_balance` → fallback to net transaction units (`PURCHASE`/`PURCHASE_SIP`/`SWITCH_IN` minus `REDEMPTION`/`SWITCH_OUT`).
   - Latest NAV: merged `TreeMap<LocalDate, BigDecimal>` from `h_asset_price_history` (preferred) + `t_transaction.nav_value` (>0) + `h_holdings_snapshot.current_price`.
   - Total Value: `units * latestNav` (or latest `h_holdings_snapshot.current_value` when units unavailable).
   - Invested Amount: latest `h_holdings_snapshot.invested_amount` (>0) or net cash outflows from transactions (clamped ≥ 0).
3. **XIRR (`FinancialMetricsCalculator`):**
   - Excel/XIRR sign convention: `PURCHASE`, `PURCHASE_SIP`, `SWITCH_IN`, `STAMP_DUTY_TAX`, `STT_TAX` are negative outflows; `REDEMPTION`, `SWITCH_OUT`, `DIVIDEND_PAYOUT` are positive inflows; `DIVIDEND_REINVEST` excluded (zero external flow); terminal holding value on `asOfDate` is a positive inflow.
   - Newton-Raphson (max 100 iterations, tolerance `1e-7`, guess `0.10`) with bisection fallback over `[-0.9999, 10.0]`.
   - Output as percentage rounded to 4 decimals (`HALF_UP`). Returns `null` if `< 2` flows, single sign, zero date span, or non-convergent.
4. **CAGR & Alpha:**
   - Overall fund CAGR: `((currentValue / investedAmount)^(365 / days) - 1) * 100` when `days > 0` and `investedAmount > 0`.
   - Period NAV CAGR: `((endNav / startNav)^(365 / days) - 1) * 100`.
   - Benchmark price: `adjclose` if present and > 0, else `quote.close`; UTC `LocalDate` derived from `timestamp`.
   - Period benchmark lookup uses `TreeMap.floorEntry(targetDate)` to handle weekends/holidays cleanly.
   - `alpha = fundPeriodReturnPercent - benchmarkReturnPercent`; `outperformed = alpha > 0`.
5. **Security:** Do not copy raw `pan` into `PerformanceResponse.user`.
6. **Constants & Enums:** Reuse `wealthManagementConstants` and `BenchmarkIndex`; add `PerformancePeriod` enum (`MONTHLY`, `QUARTERLY`, `YEARLY`, `FIVE_YEARLY`).
7. **Testability:** Inject optional `Clock` overload in `PerformanceServiceImpl` so period dates (`1M`, `3M`, `1Y`, `5Y`) are 100% deterministic in unit tests.
