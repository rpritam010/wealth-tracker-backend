# Tasks

## 1. Normalized Database Table and DTO

- [ ] 1.1 Update `schema.sql` to drop `t_benchmark_history` and create normalized `t_benchmark_quote` table.
- [ ] 1.2 Create `BenchmarkQuoteDto` representing normalized quote columns.

## 2. Mapper and Service Refactoring

- [ ] 2.1 Replace `BenchmarkHistoryMapper` with `BenchmarkQuoteMapper` and update XML mapper.
- [ ] 2.2 Refactor `BenchmarkServiceImpl` to parse Yahoo Finance JSON response arrays into normalized quote DTOs and insert them into `t_benchmark_quote`.

## 3. Verification and Testing

- [ ] 3.1 Verify builds and run integration tests successfully with `./mvnw test`.

## Workflow follow-up

- Archive the change after review and approval.
- Verify the archived result.
