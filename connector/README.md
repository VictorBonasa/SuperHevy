# SuperHevy MCP Connector — contrato inicial

Este directorio describe el servicio externo que conecta SuperHevy con ChatGPT, Claude y otros clientes MCP. No es una función de chat dentro de Android.

## Componentes

- **Android:** base de datos local y exportación con esquema `com.superhevy.training.v1`.
- **Sync API:** servicio HTTPS que recibe snapshots de la app y sincroniza los cambios aprobados por el conector.
- **MCP server:** servidor remoto Streamable HTTP publicado en `https://<dominio>/mcp`.
- **Authorization server:** OAuth 2.1 para autenticar al usuario y limitar permisos.

No se deben compartir claves de OpenAI o Anthropic con SuperHevy. Esas credenciales pertenecen a cada proveedor/asistente y son gestionadas por sus propias aplicaciones.

## Herramientas MCP previstas

### Lectura

- `get_user_profile`: unidades y preferencias de entrenamiento.
- `search_exercises`: buscar ejercicios por nombre o grupo muscular.
- `get_user_routines`: listar rutinas y sus ejercicios.
- `get_user_workouts`: consultar sesiones, paginadas y filtradas por fechas.
- `get_user_exercise_history`: series y evolución de un ejercicio en un rango de fechas.
- `get_personal_records`: peso máximo, repeticiones máximas y 1RM estimado.
- `get_training_stats`: frecuencia, volumen y duración por semana/mes.
- `get_training_calendar`: días con entrenamientos.
- `get_progression_suggestion`: última marca y sugerencia calculada por la aplicación.

### Escritura

- `create_routine`: crear una rutina.
- `update_routine`: editar nombre, ejercicios, orden y parámetros de series.
- `create_custom_exercise`: añadir un ejercicio personalizado.

Las propuestas de nuevas rutinas deben mostrarse primero como vista previa. El guardado exige confirmación del usuario, salvo petición expresa de ejecución directa. Las herramientas de escritura necesitan scope independiente de lectura.

## Seguridad mínima para producción

- OAuth 2.1 y tokens de corta duración; no un token global compartido entre usuarios.
- Scopes separados: `training:read`, `routines:write`, `exercises:write`.
- HTTPS obligatorio; no publicar el servicio sobre HTTP ni sobre la IP privada del móvil.
- Aislamiento estricto por usuario y validación de propiedad de cada rutina/sesión.
- Auditoría de operaciones de escritura y revocación desde la cuenta.
- Cifrado en tránsito y en reposo; minimización de datos enviados al modelo.
- Sincronización bidireccional con resolución de conflictos por ID y `updated_at`/versión.

## Flujo de datos previsto

1. La app inicia sesión en SuperHevy Sync mediante OAuth del propio servicio.
2. La app sincroniza cambios locales hacia Sync API y descarga cambios remotos validados.
3. El servidor MCP usa la misma capa de dominio/repositorio, no accede directamente al SQLite del teléfono.
4. ChatGPT o Claude inicia OAuth con el servidor MCP y el usuario autoriza los scopes solicitados.
5. El servidor devuelve datos solo del usuario autenticado y aplica las operaciones de escritura con confirmación.

## Esquema

El exportador Android implementa `com.superhevy.training.v1`. La forma exacta del snapshot se documenta en `contract.json` y debe mantenerse compatible o versionarse al introducir cambios incompatibles.

## Estado

Este documento y el contrato son una base de integración, no un endpoint operativo. Para publicar el conector aún hay que implementar y desplegar Sync API, MCP Streamable HTTP, OAuth 2.1, sincronización bidireccional y pruebas de autorización en ChatGPT y Claude.
