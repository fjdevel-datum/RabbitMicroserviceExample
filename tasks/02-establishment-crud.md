# Task 02 - Establishment CRUD (REST)


Goal: Expose CRUD HTTP endpoints for `Establishment` and wire application use cases (ports) to infrastructure adapter, following `PLANTECNICO_V2.md` and project conventions.

Files to create (exact paths):
- `src/main/java/org/acme/application/usecases/CreateEstablishmentUseCase.java`
- `src/main/java/org/acme/application/usecases/GetEstablishmentUseCase.java`
- `src/main/java/org/acme/application/usecases/ListEstablishmentsUseCase.java`
- `src/main/java/org/acme/application/usecases/DeleteEstablishmentUseCase.java`
- `src/main/java/org/acme/rest/EstablishmentResource.java`
- DTOs: `src/main/java/org/acme/application/dtos/EstablishmentRequest.java`, `EstablishmentResponse.java`
- Mapper: `src/main/java/org/acme/application/mappers/EstablishmentMapper.java` (or MapStruct interface)

API contract (endpoints):
- POST /api/establishments
   - Body: EstablishmentRequest { code, name, address, enabled }
   - Responses: 201 Created with Location header `/api/establishments/{id}` and EstablishmentResponse body
- GET /api/establishments
   - Query: ?enabled=true|false (optional)
   - Responses: 200 OK with list of EstablishmentResponse
- GET /api/establishments/{id}
   - Responses: 200 OK with EstablishmentResponse or 404 Not Found
- DELETE /api/establishments/{id}
   - Responses: 204 No Content on success or 404 Not Found

Implementation notes:
1. Use DTOs for external model and map to/from domain `Establishment` via `EstablishmentMapper`.
2. Use constructor injection for use case classes and for the Resource (do not use field injection).
3. Use @Transactional on use cases that modify state (create, delete). Read-only use cases can be non-transactional or explicitly read-only.
4. Use javax.validation annotations on DTOs and return 400 for validation failures (Quarkus handles this by default for REST endpoints).

Edge cases and error handling:
- Creating an establishment with existing `code` should return 400 with a clear message (catch constraint exception and translate to 400).
- Deleting an establishment referenced by other entities should return 409 Conflict (if DB constraint prevents deletion). Translate persistence exception to 409.

Testing guidance:
- Unit tests for use cases (mock repository port) to validate business logic and error translation.
- Integration test for `EstablishmentResource` using @QuarkusTest against the Oracle dev container started via `ci/docker-compose-oracle.yml` (or a testcontainers alternative if preferred).
- Ensure tests clean the DB between runs: call `Establishment.deleteAll()` in an @AfterEach or use Flyway clean/recreate in test lifecycle.

Acceptance Criteria:
1. Endpoints behave as the API contract above (status codes, headers, bodies).
2. DTO validation is enforced and returns proper 400 responses.
3. Use cases are constructor-injected and unit-tested.
4. Integration test passes when run with the local CI helper that starts the Oracle container and runs migrations.
