# LoanReady

Loan document readiness tracker. Spring Boot 4.2, Java 25, Spring Web/Data JPA/Validation, H2 file DB, springdoc, vanilla JS UI.

## Run
```sh
source ~/.sdkman/bin/sdkman-init.sh && sdk env install   # Java 25.0.4-tem (.sdkmanrc)
mvn verify                   # tests + JaCoCo gate (>= 80% line coverage, fails build)
mvn spring-boot:run          # http://localhost:8431  (UI), /swagger-ui.html (API docs)
(cd bruno && bru run --env local)   # API suite; server on 8431, rerunnable (restores state)
```
Data is stored in `./data/loanready` (gitignored). Delete `./data` to reseed. Seed runs only when the DB is empty.

## Endpoints
| Method | Path | Notes |
|---|---|---|
| GET | `/api/applications` | list with `readiness` |
| GET | `/api/applications/{id}` | application, documents, readiness |
| PATCH | `/api/applications/{id}/documents/{type}` | body `{"status","version"}` -> `{document, readiness}` |

Types: `business_tax_return, bank_statements, profit_loss, balance_sheet, business_license`.
Statuses: `missing, requested, received, approved, rejected`.
Each document in GET/PATCH responses carries `allowedNext` (legal next statuses); the UI dropdown shows only those plus the current one.
Errors are RFC 9457 ProblemDetail: 404 unknown app/type (or no row), 400 invalid status / missing field / bad JSON, 409 stale version, 422 illegal transition (body includes `allowedNext`).

Transitions: `missing -> requested -> received -> approved | rejected`, `rejected -> requested`, `approved -> rejected`. Anything else is 422.

## Decisions / edge cases
- Readiness is never stored; computed from document rows each request: ready only if all 5 types present AND approved. A missing row counts as not approved.
- Optimistic locking via `@Version`. Client sends the version it read; mismatch -> 409. Race between two same-version writers is caught at flush (`OptimisticLockingFailureException` -> 409). Exactly one wins.
- Version is checked first: a stale version gets 409 even if the status is unchanged.
- Same status with current version = idempotent 200, no version bump, `updatedAt` untouched.
- Check order: 404, then version (409), then transition (422). A stale client always gets 409 even if its move would also be illegal.
- Enforced state machine (see Transitions). Approved cannot go back to received directly; it must go approved -> rejected -> requested -> received.
- Unknown document type in path = 404 (not 400); PATCH never creates rows.
- UI: on 409 shows a message and reloads from the server; route lives in the URL hash so refresh keeps the view.

## Tradeoffs
- H2 file DB is single-process only (file lock). Use Postgres for production; only the JDBC URL/driver change.
- No audit history: only current status + `updatedAt` are kept.
- Virtual threads are on, but DB concurrency is bounded by the Hikari pool (default 10). Excess requests queue on the pool; raise `spring.datasource.hikari.maximum-pool-size` for the real DB, don't assume virtual threads remove that limit.
- No auth, no pagination (3 seeded apps).
