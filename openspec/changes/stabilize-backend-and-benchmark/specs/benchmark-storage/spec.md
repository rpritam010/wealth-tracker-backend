# Spec Delta

## MODIFIED Requirements

### Requirement: Multi-Benchmark Storage and Epoch Query
The system SHALL convert each unique qualifying transaction date (`yyyy-MM-dd`) into UTC epoch timestamps (`period1`, `period2 = period1 + 86400`), query Yahoo Finance for `^NSEI` (`result_index=0`), `^GSPC` (`result_index=1`), and `^IXIC` (`result_index=2`), and persist the full chart response fields into `t_benchmark_history` keyed by `(timestamp, result_index)`.

#### Scenario: Successful epoch conversion and multi-benchmark storage
- **WHEN** the benchmark API is invoked for a user ID with qualifying transactions
- **THEN** duplicate transaction dates are deduplicated, each unique date is converted to UTC epoch `period1`/`period2`, Yahoo Finance is queried once per `(date, ticker)` for `^NSEI`, `^GSPC`, and `^IXIC`, full chart fields are persisted in `t_benchmark_history` with distinct `result_index` values (`0`, `1`, `2`), and the consolidated multi-benchmark response is returned.

#### Scenario: Duplicate transaction dates do not trigger duplicate Yahoo calls
- **WHEN** a user has multiple non-`STAMP_DUTY_TAX` transactions on the same `transaction_date`
- **THEN** the system queries Yahoo Finance only once per ticker for that date and reuses the result across matching response items.
