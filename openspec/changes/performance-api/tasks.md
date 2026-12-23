# Tasks

## 1. Constants, Enum & Response POJOs

- [x] 1.1 Add performance constants (transaction type groups, XIRR solver parameters, decimal scale) to `wealthManagementConstants.java`.
- [x] 1.2 Create `enums/PerformancePeriod.java` (`MONTHLY`, `QUARTERLY`, `YEARLY`, `FIVE_YEARLY`) using Lombok `@Getter` and `@RequiredArgsConstructor`.
- [x] 1.3 Create `BenchmarkComparison.java` and `PeriodPerformance.java` response POJOs, and update `PerformanceResponse.java` and `Funds.java` with Lombok annotations and new performance fields while keeping existing fields intact.

## 2. Financial Calculations & Data Layer

- [x] 2.1 Implement `helper/FinancialMetricsCalculator.java` (XIRR Newton-Raphson + bisection fallback, CAGR, absolute return, alpha) and verify with `FinancialMetricsCalculatorTest.java`.
- [x] 2.2 Implement `PerformanceMapper.java` (`@Mapper`) and `mapper/PerformanceMapper.xml` with batch queries for `m_user` (omitting `pan`), `m_asset`, latest `h_holdings_snapshot`, `h_asset_price_history`, and `t_benchmark_history`.

## 3. Orchestrator, Service & Validation

- [x] 3.1 Implement `BaseOrchestrator.validateUserId(Long userId)` and fix constructor injection in `PerformanceOrchestrator.java`.
- [x] 3.2 Implement `PerformanceServiceImpl.java` (`@Service`) calculating fund overview, NAV, total value, XIRR, CAGR, all 4 periods, and `BenchmarkIndex` comparisons with deterministic `Clock` support.
- [x] 3.3 Write comprehensive `PerformanceServiceImplTest.java` using interface stubs covering multi-period calculations, benchmark alpha/outperformance, NAV/unit fallbacks, missing history, `STAMP_DUTY_TAX` outflows, empty/unknown user, and `validateUserId`.

## 4. Verification

- [x] 4.1 Run `./mvnw test -Dtest=BenchmarkApiIntegrationTest,FinancialMetricsCalculatorTest,PerformanceServiceImplTest` and `./mvnw package -DskipTests` and verify all tests pass and JAR builds cleanly.

## Workflow follow-up

- Archive `performance-api` with `/openspec-archive-change` after live verification.
