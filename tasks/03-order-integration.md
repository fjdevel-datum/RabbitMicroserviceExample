# Task 03 - Integrate Establishment into Orders


Goal: Integrate `Establishment` into the `Order` domain so every order is optionally scoped to an establishment. Keep changes minimal and backward compatible for existing orders during migration.

Reference: `PLANTECNICO_V2.md` (Fase 2). Migration filename: `V3__Add_establishment_to_orders.sql`.

Files to update/create (exact paths):
- `src/main/java/org/acme/domain/Order.java` (add establishmentId field)
- `src/main/java/org/acme/application/ports/OrderRepositoryPort.java` (add methods to query by establishment)
- `src/main/java/org/acme/infrastructure/adapters/OrderRepositoryAdapter.java` (update queries)
- `src/main/java/org/acme/application/usecases/CreateOrderUseCase.java` (validate establishment exists)
- Update DTOs under `src/main/java/org/acme/application/dtos` to include establishmentId on create and response

Migration notes (V3):
1. Add the `establishment_id` column to `orders` as nullable initially to avoid breaking existing rows:
	- ALTER TABLE orders ADD (establishment_id NUMBER NULL);
	- Create a foreign key constraint referencing establishments.id once data is populated, or create it in the same migration if you're certain existing data is compatible.
2. Decide whether to backfill existing orders (e.g., assign a default establishment) or leave as NULL and require new orders to include establishmentId. Document this decision in the migration comment.

Code changes and contract:
1. In `Order` (Panache entity) add `public Long establishmentId;` (use snake_case column name mapping if JPA naming strategy differs).
2. Update `OrderRepositoryPort` with queries:
	- List<Order> findByEstablishment(Long establishmentId);
	- List<Order> findByEstablishmentAndStatus(Long establishmentId, OrderStatus s);
3. Adapter `OrderRepositoryAdapter` should implement these using Panache: e.g., `list("establishmentId = ?1", establishmentId)`.
4. `CreateOrderUseCase` should validate the provided `establishmentId` by calling `EstablishmentRepositoryPort.findById`. If not found, return 404 (or 400 depending on API contract). Use a domain-level NotFound exception mapped to 404 by a JAX-RS exception mapper.

Backward compatibility and edge cases:
- Make the DB column nullable in V3 to avoid breaking running systems. Enforce non-null at the application level for new orders where appropriate.
- If business requires every order to always have an establishment, include a backfill step in V3 and set NOT NULL afterwards.
- Ensure all queries that select orders without establishmentId still behave as before.

Testing guidance:
- Unit tests for CreateOrderUseCase to assert that it rejects a non-existent establishmentId (mock the EstablishmentRepositoryPort).
- Integration tests (QuarkusTest) for REST create order with valid/invalid establishmentId using a running Oracle container. Clean DB between tests.

Acceptance Criteria:
1. `V3__Add_establishment_to_orders.sql` exists under `src/main/resources/db/migration/` and applies without interrupting existing data (column initially nullable).
2. `Order` entity has `public Long establishmentId;` and compiles.
3. `CreateOrderUseCase` checks establishment existence and returns 404 for missing establishments.
4. Repository adapter supports listing by establishment and tests cover it.

Notes:
- Preserve behavior of message publishing via `MessagePublisherPort`.
- Use a single query with IN to pre-load establishments when processing a batch.

Commands:
```powershell
./mvnw test -Dtest=OrderResourceWithEstablishmentTest
```
