# Tee Time Troubadour

Scaffolding for a tee time, tournament, and match scheduling application.
The backend uses Kotlin and Micronaut; the frontend uses React and Redux Toolkit.

## Requirements

- JDK 17
- Node.js 20.19+, 22.13+, or 24+ (and npm)

## Local development

Start the backend from the repository root:

```sh
./gradlew run
```

In another terminal, start the frontend development server:

```sh
cd frontend
npm ci
npm run dev
```

Vite prints its local URL (normally http://localhost:5173). Changes to the
frontend are reloaded by the development server.

## Database and migrations

The backend now ships with a default local SQLite profile and a production PostgreSQL profile. Local development runs Flyway automatically on startup; production disables the app-level migration step so tagged-release migrations can run explicitly in CI/CD.

- Local development: uses `datasources.default` and `r2dbc.datasources.default` against `.local-data/tee-time-troubadour.db` via `application-local.properties`.
- Production: expects `DATABASE_URL`, `DATABASE_USERNAME`, `DATABASE_PASSWORD`, and `DATABASE_R2DBC_URL` to be supplied as environment variables or GitHub Actions secrets.
- Release migrations: run with `./gradlew flywayMigrate` from the GitHub Action workflow in `.github/workflows/migrate-database.yml` when a `v*` tag is pushed.

## Backend layers

- **API:** `src/main/openapi/tee-times.yml` is the source of truth. Gradle
  generates reactive Kotlin server interfaces and models under
  `build/generated/openapi` during compilation. The contract is initially empty:
  no business endpoints are defined yet. For each API, implement the generated
  interface in a handwritten Micronaut controller and delegate to an injected
  service or command handler; do not edit generated files.
- **Service and domain:** represent requests to change state as `Command`s and
  implement `CommandHandler<C, R>` in services, returning reactive types such as
  Reactor `Mono` or `Flux` when appropriate. Represent domain facts as
  `DomainEvent`s. Services can publish events using Micronaut's
  `ApplicationEventPublisher` and consumers can use `@EventListener`. These
  events are in-process, not durable or automatically tied to a database
  transaction; delivery guarantees must be designed with each use case.
- **Persistence:** Micronaut Data R2DBC and its annotation processor are
  configured. Define Kotlin `@MappedEntity` types and `@R2dbcRepository`
  interfaces based on `ReactorCrudRepository` for reactive database access.
  Choose a matching R2DBC driver, SQL dialect, datasource configuration, and
  migration strategy when a domain needs persistence; no database or credentials
  are configured by this scaffold.

Run `./gradlew generateServerOpenApiApis generateServerOpenApiModels` to
generate the API without building the application.

## Deployment build

From the repository root, run:

```sh
./gradlew installDist
```

Gradle installs the frontend dependencies and builds the React app before
including it as a static resource in the backend distribution. Run the resulting
application with `build/install/tee-time-troubadour/bin/tee-time-troubadour`, then
open http://localhost:8080.

Run frontend lint checks with `cd frontend && npm run lint`.
