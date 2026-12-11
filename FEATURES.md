# Current features

- Account registration with email and password.
- Email and password sign-in, viewing the current profile and role, and sign-out.
- Authenticated event CRUD API with Markdown descriptions and partial updates.
- Local SQLite storage with automatic migrations; PostgreSQL configuration for
  production.

The UI session is kept in memory and is lost on reload. Event management is
currently API-only; scheduling tee times is not yet implemented. See the
[contribution guide](CONTRIBUTING.md) for authentication details and limitations.
