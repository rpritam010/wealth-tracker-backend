# Design

## Context

See proposal.md - Why. Yahoo Finance returns `429 Too Many Requests` to non-browser User-Agents.

## Goals / Non-Goals

**Goals:**
- Supply standard browser `User-Agent`, `Accept`, `Accept-Language`, and `Referer` headers via Spring `HttpHeaders` and `HttpEntity`.
- Provide the exact Yahoo Finance URL for testing in Chrome as requested by the user.

**Non-Goals:**
- Paid proxy rotation services unless basic header spoofing is insufficient.

## Decisions

- **Browser Headers:** Use `HttpHeaders` with a standard Chrome `User-Agent` string (`Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/122.0.0.0 Safari/537.36`).
- **URL for User Testing:** `https://query1.finance.yahoo.com/v8/finance/chart/%5EGSPC?range=5y&interval=1d`
