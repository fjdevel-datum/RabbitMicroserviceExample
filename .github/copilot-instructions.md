This repository is a small Quarkus Java service scaffold (groupId: org.acme, artifactId: code-with-quarkus).

Keep guidance short and actionable — the goal is to help an AI agent be productive immediately.

Key facts
- Quarkus Maven project (see `pom.xml`). Java 21 is targeted via `<maven.compiler.release>21`.
- Main code lives under `src/main/java/org/acme/` (example: `GreetingResource.java`).
- Configuration is in `src/main/resources/application.properties` (currently empty in repo).
- Dockerfiles for packaging are in `src/main/docker/` (JVM, native variants). The JVM Dockerfile expects `./mvnw package` to produce `target/quarkus-app`.

Developer workflows & commands
- Run in dev mode (fast edit-compile-run): `./mvnw quarkus:dev` — this is the primary iteration loop.
- Build a packaged JVM app: `./mvnw package` — produces `target/quarkus-app` used by the Dockerfile.
- Run tests: `./mvnw test`. Integration tests are controlled by Maven profiles and the `skipITs` property in `pom.xml`.
- Build native (if needed): `./mvnw -Pnative package` (requires Graal native-image toolchain and a native profile defined in `pom.xml`).

Project conventions & patterns
- REST endpoints use Jakarta REST annotations and live in `src/main/java/org/acme/*Resource.java`.
  Example: `GreetingResource` exposes `GET /hello` returning plain text.
- Tests use Quarkus JUnit5 (`quarkus-junit5`) and RestAssured for HTTP assertions (see `src/test/java/org/acme/`).
- Docker images rely on the standard Quarkus layout under `target/quarkus-app/` and the provided `Dockerfile.jvm` which references `quarkus-run.jar`.

Integration points & external services
- This scaffold includes comments and a roadmap in `README.md` showing a sample architecture integrating RabbitMQ and Oracle DB. There are no active RabbitMQ or DB configs in `application.properties` yet — if adding them, follow the README examples for `mp.messaging.*` and `quarkus.datasource.*` keys.

When editing code
- Keep package `org.acme` for examples; new features can use `com.<yourorg>` but be explicit in PRs.
- For endpoints, match existing style: small Resource classes, Jakarta annotations, and Quarkus DI (`@Inject`) when necessary.

What to look for during PRs or edits
- Ensure dev-mode works: run `./mvnw quarkus:dev` and exercise endpoints; Quarkus dev hot-reload is expected.
- Unit tests should run with `./mvnw test` and not require external services unless explicitly annotated or mocked.
- If adding messaging or DB code, add example configuration entries to `src/main/resources/application.properties` and document required external services in `README.md`.

Useful files to reference
- `pom.xml` — dependency management, Quarkus BOM and build plugins.
- `src/main/java/org/acme/GreetingResource.java` — canonical REST style for this repo.
- `src/test/java/org/acme/*` — example tests showing QuarkusTest + RestAssured usage.
- `src/main/docker/Dockerfile.jvm` — how the packaged app is expected to be structured for containers.

If unsure, ask for one small, runnable change (add a new endpoint + test). Prefer iterative edits that can be validated by running `./mvnw test` and `./mvnw quarkus:dev`.

Feedback
- If any section is unclear or missing (for example, environment variables, CI steps, or preferred package naming), say which part to expand and I'll update this file.
