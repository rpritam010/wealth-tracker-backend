# Design

## Context

See proposal.md - Why. Making per-transaction HTTP calls to Yahoo Finance triggers `429 Too Many Requests`.

## Goals / Non-Goals

**Goals:**
- Make a **single** HTTP call to Yahoo Finance per benchmark ticker (e.g. `^GSPC` with `range=5y` or max range) for the entire user request.
- Attach the benchmark history or map specific transaction dates to benchmark prices.
- Completely eliminate per-transaction external request loops.

**Non-Goals:**
- Complex multi-provider failover when Yahoo Finance is sufficient via a single bulk chart query.

## Decisions

- **Single Bulk Request:** Query `https://query1.finance.yahoo.com/v8/finance/chart/^GSPC?range=5y&interval=1d` once per API execution.
- **Data Sharing:** Store the single chart JSON response in the top-level response or include the historical data block once, referencing it or mapping transaction dates against it.
