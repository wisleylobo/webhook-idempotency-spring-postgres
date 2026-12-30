# webhook-idempotency-spring-postgres

Reference implementation in **Java 21**, **Spring Boot 3**, and **PostgreSQL 16** demonstrating signature verification and atomic idempotency under concurrent webhook retries.

```text
POST /webhooks/payments
  │
  ▼
HMAC-SHA256 check (raw body, constant-time compare)
  │
  ▼
INSERT INTO webhook_events (event_id, payload_hash, status)
VALUES (?, ?, 'RECEIVED')
ON CONFLICT (event_id) DO NOTHING
  ├── inserted (1 row)  ──► run side effect once ──► mark PROCESSED
  └── conflict (0 rows) ──► return 200 OK (duplicate ignored, no double charge)
```

## Run locally

```bash
docker compose up -d db
mvn test
```
