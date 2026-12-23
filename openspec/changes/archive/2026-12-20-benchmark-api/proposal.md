# Proposal

## Why

Users want to compare their investment fund performance against market benchmarks (such as major indices like S&P 500, NIFTY 50, etc.). Currently, there is no benchmark API that correlates user transactions and asset details with historical benchmark pricing fetched freely from Yahoo Finance. This change introduces a dedicated benchmark endpoint that extracts user transaction dates (`transaction_date`), fund names/notes (`notes`), and matches asset details (`m_asset` / `Asset`) to fetch historical benchmark pricing from Yahoo Finance.

## What Changes

- **NEW** Benchmark API endpoint in `Controller` and associated `BenchmarkOrchestrator`, `BenchmarkService`, and mapper/client components.
- **NEW** Yahoo Finance free integration client / service to retrieve historical benchmark data based on fund tickers/identifiers or default market indices corresponding to user asset/transaction references.
- **NEW** Database query support to fetch transaction date and notes as fund references linked with asset details for a given user ID.

## Capabilities

### New Capabilities
- `benchmark-api`: API endpoint and service logic to fetch user transactions and asset details, map them to benchmark tickers, and query Yahoo Finance for free benchmark performance data.

## Impact

- Adds new API endpoint(s) under `/api/benchmark` (or similar).
- Adds Yahoo Finance HTTP client or parsing logic (e.g. using standard Spring `RestTemplate` / `WebClient` or public Yahoo chart API).
- Integrates with existing MyBatis mappers (`TransactionMapper`, `AssetMapper`) and services.
