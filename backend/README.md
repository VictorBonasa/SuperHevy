# SuperHevy Connector Backend

Independent Spring Boot backend for the Android app. Android SQLite remains the offline source of truth; this service stores a per-user snapshot in PostgreSQL and exposes it through a secured REST sync API and MCP Streamable HTTP at `/mcp`.

## Included capabilities

MCP tools:
- `get_user_routines`
- `get_user_workouts`
- `search_exercises`
- `get_user_exercise_history`
- `get_personal_records`
- `get_training_stats`
- `get_progression_suggestion`
- `create_routine`
- `update_routine`

REST:
- `PUT /api/v1/sync/snapshot` uploads the authenticated user's full snapshot.
- `GET /api/v1/sync/snapshot` downloads that user's snapshot.
- `GET /actuator/health` health check.

## Run locally

Requires Java 17+, Maven 3.9+, Docker and Docker Compose.

1. Copy `.env.example` to `.env`.
2. Configure `OAUTH_ISSUER_URI` to a real OIDC issuer that publishes a JWT signing-key set. The issuer must issue access tokens whose `sub` is a stable user ID.
3. Set a long random `DATABASE_PASSWORD`.
4. Run `docker compose up --build`.
5. The MCP endpoint is `http://localhost:8080/mcp`; REST base path is `/api/v1`.

Every request must carry `Authorization: Bearer <access-token>`. The JWT `sub` claim is the tenant key; the service never accepts a user ID supplied by the caller. Never expose the endpoint publicly without TLS.

## Android sync

The Android app must authenticate the user against the same identity provider, then upload the JSON returned by `ConnectorData.exportSnapshot(db)` using an authenticated PUT to `/api/v1/sync/snapshot`. Download and apply remote routine changes only after adding a proper local merge/conflict policy; this backend does not yet push changes into the app automatically.

## Important implementation boundaries

- This initial backend stores a validated snapshot document per user, not normalized workout rows. It is suitable for the first connector iteration; high-volume analytics should move to normalized relational tables.
- Routine creation/update changes the remote snapshot only. It does not update the phone's SQLite database until Android download/merge sync is implemented.
- OAuth is delegated to an external OIDC provider. This repo does not provision users, register ChatGPT/Claude clients, implement a full OAuth authorization server, or issue tokens.
- The Spring AI MCP HTTP transport is protected by Spring Security JWT resource-server validation. Configure the issuer and TLS before exposing it.
- Schema validation currently enforces the schema identifier and required top-level arrays. The JSON Schema file remains the authoritative detailed contract; stricter server-side validation is a follow-up.
- This service is an initial implementation, not yet production-certified. Add migrations (Flyway), rate limits, audit logging, backup/restore, idempotent sync, optimistic conflict resolution, and integration tests before real user data is entrusted to it.

Spring AI MCP Streamable HTTP setup follows the official Spring AI server documentation: https://docs.spring.io/spring-ai/reference/mcp/server/streamable-http.html
