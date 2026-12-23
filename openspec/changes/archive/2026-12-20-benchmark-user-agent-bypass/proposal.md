# Proposal

## Why

Yahoo Finance blocks standard server-side HTTP client requests (like Java `RestTemplate` default user-agents or lack of browser headers) with a `429 Too Many Requests ("Edge: Too Many Requests")` response. When opened in a browser (Chrome), it succeeds because browser headers and user-agents are trusted. To bypass this bot/server-side detection and `429` block, we need to configure our HTTP client (`RestTemplate`) to include realistic browser headers (such as `User-Agent`, `Accept`, `Accept-Language`, etc.).

## What Changes

- **MODIFIED** `BenchmarkServiceImpl` HTTP requests to include realistic browser User-Agent and Accept headers (`Mozilla/5.0 ...`) in `HttpEntity` when calling Yahoo Finance API.

## Capabilities

### Modified Capabilities
- `benchmark-api`: Add browser User-Agent headers to Yahoo Finance HTTP requests to bypass `429` bot-detection blocks.

## Impact

- Allows successful server-side retrieval from Yahoo Finance without getting blocked by `429`.
