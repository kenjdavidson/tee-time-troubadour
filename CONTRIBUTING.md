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
export PII_ENCRYPTION_KEY="<stable-32-byte-hex-key>"
./gradlew run
```

Keep the signing secret stable across restarts if existing tokens should remain
valid. In production, supply a strong, randomly generated secret through
`JWT_GENERATOR_SIGNATURE_SECRET`; do not commit it.
Generate `PII_ENCRYPTION_KEY` once with `openssl rand -hex 32` and store it
securely. The same key is required for every application start and migration,
including local development. Keep a recoverable, access-controlled copy of each
key version separate from the database and its backups.

Key rotation is a planned data migration, not a matter of replacing the
environment secret. The current ciphertext and email lookup hashes do not
contain a key version, and the application accepts one active key. To rotate:

1. Generate a new 32-byte key and store it as a new secret version. Keep the
   current key available to the rotation process as the old key.
2. Back up the database and both keys, then stop application writes and login
   traffic for the migration window.
3. Run a reviewed rotation migration/tool configured with both keys. It must
   decrypt every non-null profile field with the old key, encrypt it with the
   new key, and recompute each credential email lookup hash with the new key.
   The existing V3 migration does not perform key rotation.
4. Verify the migrated values and test login before configuring the application
   and future migrations with the new key. Keep the old key and matching
   recoverable backup available until rollback is no longer required and all
   retained database backups have been handled under the retention policy.
5. Retire the old key only after that verification and retention period. A
   rollback must restore a matching database backup and key; do not point the
   new application at old-key ciphertext.

If the old key is unavailable but still protected by a KMS or secret provider,
restore/decrypt that exact key version and verify it before starting rotation.
If the key is lost, the ciphertext cannot be decrypted and email lookup hashes
cannot be recomputed; there is no recovery by replacing it with a new key.
Restore a database backup together with its matching key, if available.
Otherwise the affected profile data and login identities are unrecoverable.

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

Run backend Kotest tests with `./gradlew test -x npmBuild`. Tests use a fixed
test-only key unless `PII_ENCRYPTION_KEY` is provided. The exclusion keeps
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
run the **Database Migration** workflow manually before deploying the new
application. Configure the same stable `PII_ENCRYPTION_KEY` as a production
environment secret for the workflow and in the application environment.
The workflow runs `./gradlew flywayMigrate -x npmBuild`; the frontend build is
not needed for database migrations.

Migration V3 encrypts existing profile data and replaces credential emails with
keyed lookup hashes. Back up the database and key before migrating and stop
application writes until the migration and deployment finish. SQLite enables
secure deletion for the old tables. PostgreSQL MVCC, SQLite journals/WAL, and
existing backups or replicas can retain historical plaintext: follow the
database provider's secure retention, compaction and backup disposal procedures
before claiming that historical copies have been purged. Do not discard the
only recoverable backup until the migrated data and login have been verified.

## Backend layers

- **API:** `src/main/openapi/tee-times.yml` is the source of truth. Gradle
  generates reactive Kotlin server interfaces and models under
  `build/generated/openapi` during compilation. Implement API routes in a
  handwritten Micronaut controller and delegate to an injected service or
  command handler; do not edit generated files. The profile controller reads
  PATCH as raw JSON so explicit nulls remain distinguishable from omitted fields. The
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

### DDD review and suggested next steps

This is a review of the current event, tee-block, and user models, not a
description of changes already implemented. Feature-focused packages and
command handlers provide useful application boundaries. Registration saves
profile and credential together in a transaction, and the database backs
some rules with foreign keys, uniqueness, and a positive-spacing check.
However, the mapped data classes are mostly records; handlers and services
currently own much of the behavior. A database relationship alone does not
establish an aggregate.

Suggested priorities:

1. **Decide aggregate boundaries from business invariants.**
   [`TeeBlock`](src/main/kotlin/com/kenjdavidson/teetimes/events/TeeBlock.kt)
   refers to an event, but has its own
   [repository](src/main/kotlin/com/kenjdavidson/teetimes/events/TeeBlockRepository.kt)
   and is changed independently. Discuss whether event dates, block dates,
   or overlapping blocks must be consistent, including when an event changes
   or is deleted; these rules are not established by the current model. If
   blocks must be consistent with an event in one transaction, consider an
   Event aggregate that controls those changes. Otherwise, keep separate
   aggregates referenced by identity and explicitly handle any cross-aggregate
   consistency and concurrent updates. Avoid loading every block through Event
   unless the chosen invariants require it.
2. **Make existing invariants part of the model.**
   [`Event`](src/main/kotlin/com/kenjdavidson/teetimes/events/Event.kt) and
   `TeeBlock` can currently be constructed or copied without validation;
   [event](src/main/kotlin/com/kenjdavidson/teetimes/events/EventValidation.kt)
   and [tee-block](src/main/kotlin/com/kenjdavidson/teetimes/events/TeeBlockValidation.kt)
   validation is called separately by handlers and throws HTTP exceptions.
   Consider factories and domain operations that enforce the current name,
   date-range, time-range, and positive-spacing rules on both creation and
   update. Translate domain errors to HTTP responses at the API boundary.
   Preserve existing behavior, including allowed equal start and end values,
   unless requirements change.
3. **Introduce value objects where they express rules.** Event dates are
   already `LocalDate` in
   [commands](src/main/kotlin/com/kenjdavidson/teetimes/events/EventCommands.kt)
   but strings in persistence models. Consider a date range and a tee-block
   time range or positive spacing type, using `LocalDate`/`LocalTime` rather
   than repeated parsing. [EmailAddress.kt](src/main/kotlin/com/kenjdavidson/teetimes/users/EmailAddress.kt)
   currently contains normalization and validation functions, not a value
   object; a validated email type could keep those rules together. Map typed
   values at API and persistence boundaries, and add types only where they
   clarify a real domain concept.
4. **Align persistence with the chosen boundaries.** The current
   [event repository](src/main/kotlin/com/kenjdavidson/teetimes/events/EventRepository.kt)
   is a Micronaut Data `CrudRepository`, while
   [profile updates](src/main/kotlin/com/kenjdavidson/teetimes/users/UpdateProfileService.kt)
   combine validation, encryption, and SQL. Once aggregate boundaries are
   clear, consider narrow domain-oriented repository interfaces with JDBC
   adapters and separate persistence mappings; retain dedicated queries for
   lists rather than forcing reads through aggregates. A typed profile update
   operation could separate domain rules from encryption and SQL, while
   preserving omitted-versus-null PATCH semantics and the existing privacy
   protections. Keep transactions and database constraints as safeguards;
   don't assume application validation alone handles concurrent writes.
5. **Define event delivery only when needed.**
   [`RegisterUserHandler`](src/main/kotlin/com/kenjdavidson/teetimes/users/RegisterUserHandler.kt)
   publishes `UserRegistered` after calling the transactional registration
   service. The in-process event is not a durable delivery guarantee, and an
   enclosing transaction could affect commit timing. If a consumer needs
   committed state or reliable delivery, explicitly choose after-commit
   handling or a transactional outbox according to its requirements.

Implement incrementally after agreeing on the rules: start with tests for
existing create/update invariants and invalid-state rejection, then add tests
for any agreed cross-aggregate and concurrency rules. Keep repository integration
tests for transaction rollback, constraints, and mapping against the supported
databases, and retain HTTP tests for response codes, PATCH semantics, and
privacy. Existing [event handler tests](src/test/kotlin/com/kenjdavidson/teetimes/events/EventHandlersTest.kt)
and [user account tests](src/test/kotlin/com/kenjdavidson/teetimes/users/UserAccountsTest.kt)
are starting points. Preserve the current API and stored-data compatibility;
plan explicit migrations if persistence representations change.

## Accounts and authentication

Create an account in the UI or with `POST /api/users` using `email` and
`password`. Passwords must be at least 12 characters and at most 72 UTF-8 bytes.
Micronaut Security's `POST /api/login` accepts `username` (the email) and `password`
and returns a one-hour access token. Send it in the `Authorization` header
using the `Bearer` scheme when calling `GET /api/users/me` to retrieve the
current profile. `PATCH /api/users/me` updates only provided fields; explicit
null clears optional fields (including `contact_info`), while given_name and
surname cannot be null or blank. New profiles default both names to the email.
Contact phone types are `home` or `mobile`. Updating a handicap automatically
sets `handicap_updated_at`, unless an explicit date-time or null is supplied;
unrelated profile edits leave it unchanged.
Email, names, date of birth, display name, contact details and handicap values
are encrypted in stored profiles; credential email lookups use a keyed hash.
The UI keeps the session only in memory; reloading or signing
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
