# Task 04 - Batch Orders Use Case and Endpoint

Goal: Implement batch order creation (`POST /api/orders/batch`) with partial failure handling, auditing and event publishing. Align behaviour with `PLANTECNICO_V2.md` (Fase 3) and Tasks 01-03 (Establishment, Order changes).

Detailed steps:
1. Create DTOs in `src/main/java/org/acme/application/dtos` and REST DTOs in `src/main/java/org/acme/infrastructure/rest/dto`:
   - `BatchCreateOrderRequest` { List<CreateOrderRequest> orders, Boolean failFast (optional, default true), String idempotencyKey (optional) }
   - `BatchCreateOrderResponse` { List<OrderItemResult> results, String overallStatus }
   - `OrderItemResult` { String clientRef, String status (created|failed), Long id, String error }

2. Implement `src/main/java/org/acme/application/usecases/BatchCreateOrdersUseCase.java` using constructor injection. Behaviour:
   - Validate batch size against `orders.batch.max-size` (config property).
   - If `idempotencyKey` provided, check `batch_requests` table for prior result and return it to avoid duplicate processing.
   - Pre-load establishments referenced by the batch (one query by codes or ids) using `EstablishmentRepositoryPort`.
   - Two modes for transactional behaviour depending on `failFast`:
     - failFast=true (default): run the whole batch in a single @Transactional method and rollback everything if any validation/persistence error occurs.
     - failFast=false: attempt per-order persistence in separate transactions so valid orders are saved; collect per-item errors for invalid ones. Note: this results in partial commits.
   - For each persisted order: persist `OrderEvent` row via `OrderEventRepositoryPort` in the same transaction.
   - Publishing to RabbitMQ: prefer outbox pattern (create `order_outbox` table and persist outgoing messages in the same transaction) or publish after commit via a transaction synchronization hook so messages are only sent after successful commit.

3. Add endpoint `/api/orders/batch` to `OrderResource` or `BatchOrderResource`. Use @Valid on the request body and return 200 with `BatchCreateOrderResponse` containing per-item results. (Return 201 only when single resource created is not applicable; choose 200 with detailed results for batch.)

4. Tests: Unit tests for `BatchCreateOrdersUseCase` covering:
   - All valid orders -> success
   - One invalid order with failFast=true -> no orders persisted
   - Some invalid orders with failFast=false -> valid orders persisted, invalid ones reported
   - Idempotency: same idempotencyKey returns prior response and does not create duplicates
   - Event rows (`order_events`) created for each persisted order

5. Integration tests (QuarkusTest) for `/api/orders/batch` using CI-local Oracle container. Verify DB state and `order_events` rows. RabbitMQ can be verified with a test double or a broker in CI.

Commands (local test run):
```powershell
./mvnw test -Dtest=BatchCreateOrdersUseCaseTest
./mvnw test -Dtest=OrderBatchResourceTest
```

Acceptance criteria:
- The endpoint accepts a batch request and returns a `BatchCreateOrderResponse` with per-item results.
- With failFast=true, a single invalid order prevents any orders from being persisted.
- With failFast=false, valid orders are persisted and invalid ones are returned as failed in results.
- Idempotency is supported when `idempotencyKey` is provided (no duplicate orders created on retry).
- For each persisted order, a corresponding `order_events` row exists and either messages are published after commit or an outbox contains messages to be published reliably.
