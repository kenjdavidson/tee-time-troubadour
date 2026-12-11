# Development and contribution guide

## Development environments

The project requires JDK 17 and Node.js 20.19+, 22.13+, or 24+ with npm.
The Gradle wrapper supplies Gradle; SQLite is included through JDBC and does
not require a separate server or CLI.

### GitHub Codespaces

Create a Codespace from the repository's **Code** menu and open it in the
browser or VS Code. The shared devcontainer installs Java 17, Node 24, and VS
Code Java and Kotlin extensions, creates `.local-data`, and installs frontend
dependencies. After creation, start both servers as described below. Open the
forwarded **Frontend development server** port (5173) from the Ports tab; its
`/api` requests are proxied to the backend on port 8080. Keep forwarded ports
private unless you intend to share access. Vite uses port 5173 in Codespaces
and will report an error if it is already in use.

Existing containers with the old `fwcd.kotlin` extension should uninstall or
disable it when switching to Kotlin by JetBrains to avoid duplicate language
features. Rebuild the container to apply the updated extension configuration.

### Local devcontainer

Install Docker, VS Code, and the Dev Containers extension. Open the repository
in VS Code and select **Dev Containers: Reopen in Container**. The same setup,
forwarded ports, and startup commands apply. Open http://localhost:5173 after
starting both servers.

### Local development with IntelliJ IDEA

Open the repository root in IntelliJ IDEA as a Gradle project and use JDK 17
for Gradle. Install Node.js and npm locally, then use the IDE's terminal to run
the commands below. This option does not require Docker or VS Code; SQLite uses
the same local database file.

### Starting the application

These commands also work outside a container with the prerequisites installed.
From the repository root, start the backend:

```sh
mkdir -p .local-data
export JWT_GENERATOR_SIGNATURE_SECRET="$(openssl rand -hex 32)"
./gradlew run
```

Keep the signing secret stable across restarts if existing tokens should remain
valid. In production, supply a strong, randomly generated secret through
`JWT_GENERATOR_SIGNATURE_SECRET`; do not commit it.

In another terminal, start the frontend:

```sh
cd frontend
npm ci
npm run dev
```

The devcontainer already runs `npm ci` on creation; rerun it after dependency
changes. Vite normally serves http://localhost:5173 with hot reload. The
frontend uses React Router framework mode with client-side rendering. The
backend serves the SPA shell for direct requests to `/login` and `/profile`;
add new frontend page paths to `SpaController` when adding routes.

## Tests and lint

Run backend Kotest tests with `./gradlew test -x npmBuild`. The exclusion keeps
backend tests independent of the frontend production build. Run frontend React
Testing Library tests with `cd frontend && npm ci && npm test`. Run frontend
lint checks with `cd frontend && npm run lint`.

The pull request workflow runs each unit test suite only when its files change.
Both checks are always reported, including when a suite does not need to run.
To require them before merging, configure the branch protection rule or
ruleset for the target branch to require **Backend unit tests** and
**Frontend unit tests**. GitHub repository settings cannot be enforced by the
workflow file itself.

## Database and migrations

Local development uses the SQLite datasource at
`.local-data/tee-time-troubadour.db` and runs Flyway on startup. The database
file is ignored by Git and persists in the workspace until removed; deleting a
Codespace also deletes its workspace. Production uses PostgreSQL and expects
`DATABASE_URL`, `DATABASE_USERNAME`, and `DATABASE_PASSWORD` as environment
variables or GitHub Actions secrets. Production disables app-level migrations;
the release workflow runs `./gradlew flywayMigrate` when a `v*` tag is pushed.

## Backend layers

- **API:** `src/main/openapi/tee-times.yml` is the source of truth. Gradle
  generates reactive Kotlin server interfaces and models under
  `build/generated/openapi` during compilation. For each API, implement the
  generated interface in a handwritten Micronaut controller and delegate to an
  injected service or command handler; do not edit generated files. The
  `/api/login` endpoint is provided by Micronaut Security.
- **Service and domain:** represent requests to change state as `Command`s and
  implement `CommandHandler<C, R>` in services, returning reactive types such
  as Reactor `Mono` or `Flux` when appropriate. Represent domain facts as
  `DomainEvent`s. Services can publish events using Micronaut's
  `ApplicationEventPublisher` and consumers can use `@EventListener`. These
  events are in-process, not durable or automatically tied to a database
  transaction; delivery guarantees must be designed with each use case.
- **Persistence:** Micronaut Data JDBC entities and repositories use the
  configured datasource, which supports SQLite locally and PostgreSQL in
  production. Account registration writes the profile and local credentials
  together through a transactional account service.

Run `./gradlew generateServerOpenApiApis generateServerOpenApiModels` to
generate the API without building the application.

## Accounts and authentication

Create an account in the UI or with `POST /api/users` using `email` and
`password`. Passwords must be at least 12 characters and at most 72 UTF-8 bytes.
Micronaut Security's `POST /api/login` accepts `username` (the email) and `password`
and returns a one-hour access token. Send it in the `Authorization` header
using the `Bearer` scheme when calling `GET /api/users/me` to retrieve the
current profile. The UI keeps the session only in memory; reloading or signing
out requires another login. Tokens are not revoked on sign-out and remain valid
until they expire.

Every new account has the `USER` role. An operator can grant `ADMIN` by updating
`user_profiles.role` for the intended profile directly in the database; never
grant it based solely on a user-supplied email. Role changes are reflected in
new tokens, so existing tokens retain their previous roles until expiry.
Credentials are separate from profiles; future provider identities must be
linked explicitly and securely, not automatically merged by email.

Deploy behind HTTPS and configure rate limiting for registration and login at
the gateway. Email addresses are not verified and password reset is not yet
available.

## Events API

Authenticated users can list and create events at `/api/events` and retrieve,
partially update, or delete an event at `/api/events/{id}` using GET, PATCH, and
DELETE. All authenticated users can access all events; there are no ownership
or role restrictions. Create requests require `name`, `description` (Markdown
text), `event_type` (`season`, `tournament`, `match`, `league`, `outing`, or
`other`), `start_date`, and `end_date` (ISO dates). Names must not be blank
and the end date cannot precede the start date. PATCH accepts any subset of
these fields; omitted or null fields remain unchanged.

## Deployment build

From the repository root, run:

```sh
./gradlew installDist
```

Gradle installs the frontend dependencies and builds the React app before
including it as a static resource in the backend distribution. Run the resulting
application with `build/install/tee-time-troubadour/bin/tee-time-troubadour`,
then open http://localhost:8080.
