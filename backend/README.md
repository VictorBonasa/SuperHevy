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

1. Copy `.env.example` to `.env` and replace all four example passwords with unique random values.
2. Run `docker compose up --build -d` from this directory. The stack starts PostgreSQL, Keycloak and the connector.
3. Open Keycloak Admin Console at `http://localhost:8180` and sign in with the bootstrap admin credentials from `.env`.
4. Select the imported `superhevy` realm. Create a user, set an email and assign a permanent password under **Credentials** (disable temporary password for local testing).
5. The Android public client is preconfigured as `superhevy-android` with Authorization Code + PKCE (S256), redirect URI `com.superhevy.app:/oauth2redirect`, and no password grant.
6. Verify realm discovery at `http://localhost:8180/realms/superhevy/.well-known/openid-configuration`.
7. The MCP endpoint is `http://localhost:8080/mcp`; REST base path is `/api/v1`.

For local Docker, the connector retrieves signing keys from the internal Keycloak service URL (`OAUTH_JWK_SET_URI`) while validating the exact public token issuer (`OAUTH_ISSUER_URI`). Both must match the realm configuration and token `iss`. For deployment, use HTTPS and set `KEYCLOAK_HOSTNAME`, `OAUTH_ISSUER_URI` and `OAUTH_JWK_SET_URI` to your real public issuer and an address reachable from the connector container. Do not use `start-dev` or HTTP in production.

Every API/MCP request must carry `Authorization: Bearer <access-token>`. The JWT `sub` claim is the tenant key; the service never accepts a user ID supplied by the caller. Create separate OIDC clients for MCP hosts in Keycloak; do not reuse the Android public client or expose client secrets in the app.

## Android sync

Keycloak is included as the development identity provider. The realm import creates the Android public OIDC client with PKCE and a custom URI scheme. The Android app itself does not yet contain the AppAuth login/token-refresh flow or automatic snapshot upload/download. Until that client integration is implemented, use a test access token obtained through a PKCE-capable OIDC client to exercise the API. SQLite remains the offline source of truth; remote routine changes must not be applied until a local merge/conflict policy exists.

## Important implementation boundaries

- This initial backend stores a validated snapshot document per user, not normalized workout rows. It is suitable for the first connector iteration; high-volume analytics should move to normalized relational tables.
- Routine creation/update changes the remote snapshot only. It does not update the phone's SQLite database until Android download/merge sync is implemented.
- Keycloak is provisioned for local development through Docker Compose and an imported realm. Production still requires TLS, hardened Keycloak deployment, user lifecycle policy, client registration for each MCP host, and secrets management. The repo does not automatically register ChatGPT/Claude clients.
- The Spring AI MCP HTTP transport is protected by Spring Security JWT resource-server validation. Configure the issuer and TLS before exposing it.
- Server-side validation enforces the v1 structure, allowed fields, value ranges and collection-size limits before persistence.
- PostgreSQL schema changes are managed by Flyway; Hibernate runs in validation mode. Unit tests cover valid and malformed snapshots. Rate limits, audit logging, backup/restore, idempotent sync, optimistic conflict resolution and database-backed integration tests remain required before production.

Spring AI MCP Streamable HTTP setup follows the official Spring AI server documentation: https://docs.spring.io/spring-ai/reference/mcp/server/streamable-http.html
