# Proposal

## Why

Making a separate Yahoo Finance API call per transaction results in repeated `429 Too Many Requests` rate limiting because Yahoo Finance blocks high-frequency sequential requests from the same IP/client. To solve this once and for all, instead of calling Yahoo Finance for every single transaction, we should fetch the benchmark historical data **once** per request (or cache/aggregate it across unique ticker symbols/date ranges), and attach the benchmark series or date-matched price to the transactions.

## What Changes

- **MODIFIED** `BenchmarkServiceImpl` to fetch Yahoo Finance historical chart data **once** (or once per unique benchmark ticker/range) per API call rather than per transaction row, avoiding rate-limiting (`429`).
- **NEW** Helper utility to find or interpolate the benchmark price corresponding to each transaction date from the single fetched historical dataset.

## Capabilities

### Modified Capabilities
- `benchmark-api`: Optimize benchmark fetching to make a single Yahoo Finance request per benchmark index instead of per transaction, preventing `429` rate limit errors.

## Impact

- Eliminates multiple sequential outbound HTTP calls to Yahoo Finance.
- Drastically improves response times and prevents `429 Too Many Requests` failures.
