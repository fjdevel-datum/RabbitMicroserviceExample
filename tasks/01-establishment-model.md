# Task 01 - Establishment Domain Model and Repository Port/Adapter


Goal: Add an `Establishment` domain entity and repository port + adapter consistent with the project's Clean Architecture and Panache conventions.

Reference: `PLANTECNICO_V2.md` — Fase 1 and Pre-Fase 0 (Flyway migration ordering). Migration filename: `V2__Add_establishments.sql`.

Files to create (exact paths):
- `src/main/java/org/acme/domain/Establishment.java` (Panache entity)
- `src/main/java/org/acme/application/ports/EstablishmentRepositoryPort.java`
- `src/main/java/org/acme/infrastructure/adapters/EstablishmentRepositoryAdapter.java` (Panache-powered repository)
- `src/test/java/org/acme/infrastructure/adapters/EstablishmentRepositoryAdapterTest.java` (QuarkusTest focused on the adapter)

Entity contract (2–4 line "contract"):
- Inputs: persisted Establishment rows (name, code, address, enabled flag)
- Outputs: Panache-managed `Establishment` with `id` (Long)
- Errors: repository returns Optional.empty() for not found, persistence exceptions bubble up as runtime exceptions

Implementation notes (follow project conventions):
1. Use public fields in the entity (like `Order`):
	- public Long id; // inherited from PanacheEntity
	- public String code; // unique business code (business key)
	- public String name;
	- public String address;
	- public boolean enabled = true;

2. Use a repository port in `application/ports` that only defines behaviour (no annotations):
	- Optional<Establishment> findById(Long id);
	- Optional<Establishment> findByCode(String code);
	- Establishment persist(Establishment entity);
	- List<Establishment> listAll();
	- void deleteById(Long id);

3. Adapter `EstablishmentRepositoryAdapter` should live in `infrastructure/adapters` and implement the port using PanacheEntity methods. Keep methods small and testable.

4. Flyway migration: add `src/main/resources/db/migration/V2__Add_establishments.sql` with deterministic SQL compatible with Oracle (use NUMBER for id sequence and trigger or a SEQUENCE + column DEFAULT via trigger if needed). Example snippet is described in `PLANTECNICO_V2.md`.

Testing strategy and edge cases:
- Happy path: create -> findById -> listAll -> deleteById.
- Edge case: findById for non-existent id returns Optional.empty().
- Concurrency: persist with duplicate `code` should raise a constraint exception; test that proper exception bubbles up.
- Cleanup: use Panache test utilities or QuarkusTest with @Transactional and deleteAll in @AfterEach to avoid leftover rows.

Acceptance criteria:
1. `Establishment.java` compiles and follows public-field Panache pattern.
2. `V2__Add_establishments.sql` exists under `src/main/resources/db/migration/` and applies cleanly against a local oracle dev container.
3. `EstablishmentRepositoryAdapterTest` exercises CRUD and passes in CI (or locally with the oracle container started by CI helper described in Task 00/05).

Notes:
- Use constructor injection in downstream usecases that will consume the port.
- Keep entity fields public to be consistent with existing Panache entities.
