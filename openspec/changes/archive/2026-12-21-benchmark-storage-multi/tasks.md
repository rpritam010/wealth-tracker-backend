# Tasks

## 1. Database Table and MyBatis Setup

- [ ] 1.1 Create MySQL table `t_benchmark_history` and verify schema.
- [ ] 1.2 Create `BenchmarkHistoryMapper` and XML mapper to insert and select benchmark history records.

## 2. Service and Epoch Conversion Implementation

- [ ] 2.1 Implement epoch conversion (`period1`, `period2`) from transaction date in `BenchmarkServiceImpl`.
- [ ] 2.2 Query Yahoo Finance for at least 3 benchmark tickers (`^GSPC`, `^NSEI`, `^IXIC`) using epoch parameters and save results to database.

## 3. Verification and Testing

- [ ] 3.1 Verify builds and run tests successfully with `./mvnw test`.

## Workflow follow-up

- Archive the change after review and approval.
- Verify the archived result.
