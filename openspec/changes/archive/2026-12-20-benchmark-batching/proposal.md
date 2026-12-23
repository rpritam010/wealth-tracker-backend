# Proposal

## Why

When fetching benchmark data for all user transactions from Yahoo Finance in a single pass, Yahoo Finance returns a `429 Too Many Requests` response due to rate limiting. To prevent rate limit errors and improve reliability, the benchmark API needs to process requests in batches (e.g., batches of 25 transactions) with rate-limiting pauses or pagination/limit support.

## What Changes

- **MODIFIED** `BenchmarkService` / `BenchmarkServiceImpl` to process user transactions in batches (e.g. batch size of 25) with polite rate-limiting delays between batch requests to Yahoo Finance.
- **NEW** Optional pagination or batch-processing parameters (e.g. `page` / `size` or chunked processing) in `BenchmarkOrchestrator` and `Controller`.

## Capabilities

### Modified Capabilities
- `benchmark-api`: Update benchmark data retrieval to process transactions in batches with rate-limiting protection against Yahoo Finance `429` errors.

## Impact

- Prevents `429 Too Many Requests` errors when retrieving benchmark data for users with large transaction histories.
- Improves resilience and performance of the benchmark API.
