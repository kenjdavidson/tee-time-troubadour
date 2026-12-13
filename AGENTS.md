# AGENTS.md

## Coding conventions

- Group command objects for the same domain in a single `*Commands.kt` file.
- Keep each command handler in its own `*Handler.kt` file so the logic stays focused and the file size stays manageable.
- Follow the existing repository style for imports, package layout, and spacing; avoid piling unrelated responsibilities into a single controller or handler file.
- Prefer domain-specific validation and repository access in the handler layer instead of spreading logic across controllers.

## Scope

These conventions apply across the whole project and should be followed for all new domain work and related refactors, not just the event and tee-block areas.
