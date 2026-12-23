# SuperHevy MCP Connector

Backend independiente en `backend/`, basado en Spring Boot, Spring AI MCP Streamable HTTP y PostgreSQL. La app Android conserva SQLite como base local y sincroniza snapshots JSON versionados.

## MCP endpoint

`/mcp` — Streamable HTTP, protegido por JWT de un proveedor OIDC externo.

Herramientas implementadas:
- `get_user_routines`
- `get_user_workouts`
- `search_exercises`
- `get_user_exercise_history`
- `get_personal_records`
- `get_training_stats`
- `get_progression_suggestion`
- `create_routine`
- `update_routine`

Las herramientas de escritura solo deben invocarse después de que el usuario revise y confirme la operación.

## API de sincronización

- `PUT /api/v1/sync/snapshot`: recibe el snapshot de la app Android.
- `GET /api/v1/sync/snapshot`: descarga el snapshot remoto del usuario autenticado.

La identidad se obtiene exclusivamente del claim JWT `sub`; nunca se acepta un user ID enviado por el cliente.

## Desarrollo y despliegue

Consulta [backend/README.md](../backend/README.md). El proyecto incluye Dockerfile y Docker Compose para PostgreSQL y el servicio. Es necesario configurar un issuer OIDC real y HTTPS antes de conectar clientes externos.

## Límites de esta primera versión

El backend guarda snapshots completos por usuario. La sincronización Android de vuelta al dispositivo requiere implementar merge y resolución de conflictos; el backend todavía no puede actualizar directamente el SQLite local. Antes de producción deben añadirse migraciones de esquema, auditoría, rate limiting, backup, validación JSON Schema completa e integración OAuth con registro de clientes MCP.
