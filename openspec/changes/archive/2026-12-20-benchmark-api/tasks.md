# Tasks

## 1. Planning and Data Layer Setup

- [x] 1.1 Create/verify MyBatis mapper or service methods to fetch user transactions (`transaction_date`, `notes`) and asset details from `m_asset` by user ID and verify query results via test.
- [x] 1.2 Implement Yahoo Finance client utility to fetch historical benchmark data for free and verify successful data retrieval.

## 2. Service and Orchestrator Implementation

- [x] 2.1 Implement `BenchmarkService` and `BenchmarkServiceImpl` to orchestrate fetching user transactions, asset details, and Yahoo Finance benchmark data.
- [x] 2.2 Implement `BenchmarkOrchestrator` extending `BaseOrchestrator` and expose the endpoint in `Controller`.

## 3. Verification and Testing

- [x] 3.1 Write unit and integration tests for the benchmark API and verify all tests pass with `./mvnw test`.

## Workflow follow-up

- Archive the change after review and approval.
- Verify the archived result.