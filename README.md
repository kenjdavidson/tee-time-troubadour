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
