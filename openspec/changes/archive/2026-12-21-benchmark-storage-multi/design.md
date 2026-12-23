# Design

## Context

See proposal.md - Why. Yahoo Finance chart API supports `period1` and `period2` epoch timestamp parameters.

## Goals / Non-Goals

**Goals:**
- Create `t_benchmark_history` table (`id`, `user_id`, `transaction_date`, `ticker`, `benchmark_name`, `price_data`, `created_at`).
- Support at least 3 benchmark indices: S&P 500 (`^GSPC`), NIFTY 50 (`^NSEI`), and NASDAQ (`^IXIC`).
- Convert transaction date strings (e.g. `YYYY-MM-DD`) into epoch seconds (`period1` = start of day, `period2` = end of day).

**Non-Goals:**
- Complex real-time streaming charts.

## Decisions

- **Epoch Calculation:** Use `LocalDate.parse(dateStr).atStartOfDay(ZoneOffset.UTC).toEpochSecond()` for `period1` and add 86400 for `period2`.
- **Tickers:** `^GSPC` (S&P 500), `^NSEI` (NIFTY 50), `^IXIC` (NASDAQ).
- **Storage:** Persist response JSON or summary in MySQL table `t_benchmark_history`.
