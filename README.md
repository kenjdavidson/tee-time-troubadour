# Tee Time Troubadour

Scaffolding for a tee time, tournament, and match scheduling application.
The backend uses Kotlin and Micronaut; the frontend uses React, TypeScript,
Material UI, React Router, and Redux Toolkit.

## Requirements

- JDK 17
- Node.js 20.19+, 22.13+, or 24+ (and npm)

## Local development

Start the backend from the repository root:

```sh
mkdir -p .local-data
export JWT_GENERATOR_SIGNATURE_SECRET="$(openssl rand -hex 32)"
./gradlew run
```

Keep the signing secret stable across restarts if existing tokens should remain
valid. In production, supply a strong, randomly generated secret through
`JWT_GENERATOR_SIGNATURE_SECRET`; do not commit it.

In another terminal, start the frontend development server:

```sh
cd frontend
npm ci
npm run dev
```

Vite prints its local URL (normally http://localhost:5173). Changes to the
frontend are reloaded by the development server.
The frontend uses React Router framework mode with client-side rendering. The
backend serves the SPA shell for direct requests to `/login` and `/profile`;
add new frontend page paths to `SpaController` when adding routes.

## Unit tests

Run backend Kotest tests with `./gradlew test -x npmBuild`. The exclusion keeps
backend tests independent of the frontend production build. Run frontend React
Testing Library tests with `cd frontend && npm ci && npm test`.

The pull request workflow runs each unit test suite only when its files change.
Both checks are always reported, including when a suite does not need to run.
To require them before merging, configure the branch protection rule or
ruleset for the target branch to require **Backend unit tests** and
**Frontend unit tests**. GitHub repository settings cannot be enforced by the
workflow file itself.

## Database and migrations

The backend now ships with a default local SQLite profile and a production PostgreSQL profile. Local development runs Flyway automatically on startup; production disables the app-level migration step so tagged-release migrations can run explicitly in CI/CD.

- Local development: uses the JDBC SQLite datasource at `.local-data/tee-time-troubadour.db` via `application-local.yml` and runs Flyway on startup.
- Production: expects `DATABASE_URL`, `DATABASE_USERNAME`, and `DATABASE_PASSWORD` to be supplied as environment variables or GitHub Actions secrets.
- Release migrations: run with `./gradlew flywayMigrate` from the GitHub Action workflow in `.github/workflows/migrate-database.yml` when a `v*` tag is pushed.

## Backend layers

- **API:** `src/main/openapi/tee-times.yml` is the source of truth. Gradle
  generates reactive Kotlin server interfaces and models under
  `build/generated/openapi` during compilation. For each API, implement the generated
  interface in a handwritten Micronaut controller and delegate to an injected
  service or command handler; do not edit generated files. The `/api/login` endpoint
  is provided by Micronaut Security.
- **Service and domain:** represent requests to change state as `Command`s and
  implement `CommandHandler<C, R>` in services, returning reactive types such as
  Reactor `Mono` or `Flux` when appropriate. Represent domain facts as
  `DomainEvent`s. Services can publish events using Micronaut's
  `ApplicationEventPublisher` and consumers can use `@EventListener`. These
  events are in-process, not durable or automatically tied to a database
  transaction; delivery guarantees must be designed with each use case.
- **Persistence:** Micronaut Data JDBC entities and repositories use the
  configured datasource, which supports SQLite locally and PostgreSQL in
  production. Account registration writes the profile and local credentials
  together through a transactional account service.

## Accounts and authentication

Create an account in the UI or with `POST /api/users` using `email` and
`password`. Passwords must be at least 12 characters and at most 72 UTF-8 bytes.
Micronaut Security's `POST /api/login` accepts `username` (the email) and `password`
and returns a one-hour access token. Send it in the `Authorization` header
using the `Bearer` scheme when calling
`GET /api/users/me` to retrieve the current profile. The UI keeps the session
only in memory; reloading or signing out requires another login. Tokens are not
revoked on sign-out and remain valid until they expire.

Every new account has the `USER` role. An operator can grant `ADMIN` by updating
`user_profiles.role` for the intended profile directly in the database; never
grant it based solely on a user-supplied email. Role changes are reflected in
new tokens, so existing tokens retain their previous roles until expiry.
Credentials are separate from profiles; future provider identities must be
linked explicitly and securely, not automatically merged by email.

Deploy behind HTTPS and configure rate limiting for registration and login at
the gateway. Email addresses are not verified and password reset is not yet
available.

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
