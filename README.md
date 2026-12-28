# RewardLedger

A customer loyalty platform backend. Customers earn points when they shop and swap them for limited-stock vouchers.
I built it to learn Java and Spring Boot, focusing on one real problem: **two people must never get the same last voucher.**

**Stack:** Java 21, Spring Boot 4, Spring Data JPA, Spring Security, MySQL 8.4, Flyway, JUnit 5, Testcontainers

## Features

- Customer sign-up, with a points wallet created in the same transaction
- Points for purchases, with BRONZE / SILVER / GOLD tiers that earn faster
- An append-only ledger: every change to a balance has a matching line, and an audit endpoint compares the two
- Limited-stock vouchers with an expiry date and a per-customer limit
- Claim, cancel (points and stock are returned) and redeem at the till
- If a voucher row stays locked for more than 5 seconds, the API answers `503` with `Retry-After` instead of hanging
- Safe retries: repeating an order id or an `Idempotency-Key` never charges or rewards twice

## How overselling is prevented

A claim locks the voucher row with `SELECT ... FOR UPDATE`, so claims for the same voucher run one at a time:

```mermaid
sequenceDiagram
    participant A as Customer A
    participant DB as MySQL (1 voucher left)
    participant B as Customer B
    A->>DB: SELECT ... FOR UPDATE
    B->>DB: SELECT ... FOR UPDATE
    Note over B,DB: B waits for A's lock
    A->>DB: stock 1 to 0, save claim, COMMIT
    DB-->>B: lock granted, stock is 0
    B->>DB: ROLLBACK (sold out)
```

[`ConcurrentClaimTest`](src/test/java/com/rewardledger/claim/ConcurrentClaimTest.java) releases 100 threads at the same
moment to claim 10 vouchers and checks that exactly 10 succeed. With the lock removed, the same test handed out between
11 and 19 vouchers across three runs.

## Run it

You need Java 21 and Docker. MySQL starts automatically from `compose.yaml`.

```bash
./mvnw spring-boot:run      # Windows: .\mvnw.cmd spring-boot:run
```

Open http://localhost:8080/swagger-ui.html to try the API. The local staff login is `admin` / `admin123`.
Set `ADMIN_PASSWORD`, `DB_URL`, `DB_USERNAME` and `DB_PASSWORD` when running it anywhere else.

```bash
./mvnw verify               # runs every test against a real MySQL in Docker
```

## API

| Method | Path | Who | Purpose |
|---|---|---|---|
| POST | `/api/customers` | Anyone | Sign up |
| GET | `/api/vouchers`, `/api/vouchers/{id}` | Anyone | Browse vouchers |
| GET | `/api/me/wallet` | Customer | Balance and tier |
| GET | `/api/me/transactions` | Customer | Points history |
| POST | `/api/vouchers/{id}/claims` | Customer | Claim (needs an `Idempotency-Key` header) |
| GET | `/api/me/claims` | Customer | My vouchers |
| POST | `/api/me/claims/{id}/cancel` | Customer | Cancel and get points back |
| POST | `/api/admin/purchases` | Staff | Award points for an order |
| POST | `/api/admin/vouchers` | Staff | Create a voucher |
| POST | `/api/admin/vouchers/{id}/restock` | Staff | Add stock |
| POST | `/api/admin/vouchers/{id}/deactivate` | Staff | Stop new claims |
| POST | `/api/admin/claims/{code}/redeem` | Staff | Use a voucher at the till |
| GET | `/api/admin/customers/{id}/audit` | Staff | Check balance against ledger |

Authentication is HTTP Basic, which must be used over HTTPS outside local development.
