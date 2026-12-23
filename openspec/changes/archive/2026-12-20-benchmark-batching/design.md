# Design

## Context

See proposal.md - Why. Current implementation fetches Yahoo Finance chart API for every transaction in a loop, triggering `429 Too Many Requests`.

## Goals / Non-Goals

**Goals:**
- Process transactions in configurable batches (e.g., batch size = 25).
- Introduce brief polite delays (e.g., `Thread.sleep` or rate limiter) between batches to avoid Yahoo Finance rate-limiting.
- Support optional pagination parameters (`page`, `size`) in `Controller` and `BenchmarkOrchestrator` if requested.

**Non-Goals:**
- Complex external queue systems for simple REST requests.

## Decisions

- **Batching & Throttling:** Split transaction list into sublists of size 25. For each batch, fetch Yahoo Finance data and pause briefly (e.g., 200-500ms) between batch calls.
- **API Parameters:** Add optional `page` (default 0) and `size` (default 25 or all) query parameters to `/api/benchmark`.
