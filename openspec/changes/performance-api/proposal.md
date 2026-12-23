# Proposal

## Why

The performance endpoint (`POST /api/getPerformanceDate?userId=`) currently exists only as a broken skeleton: `PerformanceOrchestrator` never injects `PerformanceService`, `PerformanceServiceImpl` lacks `@Service` and returns `null`, `PerformanceMapper` is empty, and `PerformanceResponse` has no getters/setters for JSON serialization. Completing it provides investors with fund-level NAV, total value, XIRR, CAGR, and multi-period (`MONTHLY`, `QUARTERLY`, `YEARLY`, `FIVE_YEARLY`) returns compared against all tracked benchmarks (`NIFTY_50`, `SP_500`, `NASDAQ`).

## What Changes

- Wire `PerformanceOrchestrator` via constructor injection and enforce `userId` validation in `BaseOrchestrator`.
- Add `PerformancePeriod` enum (`MONTHLY`, `QUARTERLY`, `YEARLY`, `FIVE_YEARLY`) and shared constants in `wealthManagementConstants`.
- Add `FinancialMetricsCalculator` helper for textbook XIRR (Newton-Raphson with bisection fallback), CAGR, absolute return, and benchmark alpha calculations.
- Implement `PerformanceMapper` and `PerformanceMapper.xml` with batch queries (zero N+1) against `m_user`, `m_asset`, `h_holdings_snapshot`, `h_asset_price_history`, and `t_benchmark_history` (reusing `TransactionMapper.selectTransactionsByUserId`).
- Add `PeriodPerformance` and `BenchmarkComparison` response POJOs, and enhance `PerformanceResponse` and `Funds` with Lombok annotations while preserving all existing fields and the `/api/getPerformanceDate` route.
- Annotate `PerformanceServiceImpl` with `@Service` and compute per-fund overall and multi-period metrics plus benchmark comparisons across `BenchmarkIndex.values()`.
- Add comprehensive unit tests (`FinancialMetricsCalculatorTest` and `PerformanceServiceImplTest`).

## Capabilities

### New Capabilities
- `performance-api`: Fund-level performance reporting with NAV, total value, invested amount, XIRR, CAGR, multi-period breakdowns (`MONTHLY`, `QUARTERLY`, `YEARLY`, `FIVE_YEARLY`), and benchmark comparisons (return %, CAGR, alpha, outperformance).

## Impact

- **Modified:** `PerformanceOrchestrator.java`, `BaseOrchestrator.java`, `PerformanceServiceImpl.java`, `PerformanceMapper.java`, `PerformanceResponse.java`, `Funds.java`, `wealthManagementConstants.java`.
- **Added:** `PerformancePeriod.java`, `PeriodPerformance.java`, `BenchmarkComparison.java`, `FinancialMetricsCalculator.java`, `PerformanceMapper.xml`, `FinancialMetricsCalculatorTest.java`, `PerformanceServiceImplTest.java`.
- **Compatibility:** Existing `POST /api/getPerformanceDate?userId=` route and existing `Funds` fields are preserved.
