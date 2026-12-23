# Design

## Context

See proposal.md - Why. Avoid storing raw JSON in the database.

## Goals / Non-Goals

**Goals:**
- Create normalized table `t_benchmark_quote` (`id`, `user_id`, `transaction_date`, `ticker`, `benchmark_name`, `quote_timestamp`, `open_price`, `high_price`, `low_price`, `close_price`, `volume`, `adj_close`).
- Parse Yahoo Finance chart JSON response and extract arrays (`timestamp`, `quote.open`, `quote.high`, `quote.low`, `quote.close`, `quote.volume`, `adjclose.adjclose`).
- Insert parsed records into `t_benchmark_quote`.

**Non-Goals:**
- Storing entire raw JSON response.

## Decisions

- **Normalized Table DDL:**
  ```sql
  CREATE TABLE IF NOT EXISTS t_benchmark_quote (
      id BIGINT AUTO_INCREMENT PRIMARY KEY,
      user_id BIGINT NOT NULL,
      transaction_date VARCHAR(32) NOT NULL,
      ticker VARCHAR(32) NOT NULL,
      benchmark_name VARCHAR(64) NOT NULL,
      quote_timestamp BIGINT,
      open_price DECIMAL(18, 4),
      high_price DECIMAL(18, 4),
      low_price DECIMAL(18, 4),
      close_price DECIMAL(18, 4),
      volume BIGINT,
      adj_close DECIMAL(18, 4),
      created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
  );
  ```
