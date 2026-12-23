# Proposal

## Why

Storing raw Yahoo Finance JSON blobs in a database table (`price_data JSON`) is undesirable. Instead, we need a normalized relational table structure where benchmark quotes (timestamp, open, high, low, close, volume, adjclose) are mapped cleanly to relational columns without storing raw JSON.

## What Changes

- **NEW** Relational database table structure (e.g. `t_benchmark_quote` or normalized columns) mapping individual quote fields from Yahoo Finance to typed columns.
- **MODIFIED** Service and mapper implementation to parse Yahoo Finance API responses into typed DTOs and insert them into the normalized table structure.

## Capabilities

### New Capabilities
- `benchmark-normalized-storage`: Normalized relational storage of benchmark quotes without raw JSON blobs.

## Impact

- Replaces raw JSON storage with structured, relational columns.
- Adds structured DTOs and database mapping for benchmark quotes.
