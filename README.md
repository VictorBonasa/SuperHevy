# SuperHevy 2.3.1 — Android

Aplicación Android nativa en Java, con persistencia SQLite local y sin funciones sociales ni límites artificiales de rutinas.

## Funciones
- Rutinas ilimitadas y biblioteca de ejercicios con búsqueda.
- Entrenamientos con series efectivas y series de calentamiento.
- Registro de kg, repeticiones, RPE y estado de finalización.
- Descanso configurable con controles rápidos −15 s / +15 s / Omitir.
- Historial, récords personales, gráficas de evolución, calendario y estadísticas.
- Tema oscuro negro/azul y tema claro.
- Notas técnicas por ejercicio e ilustraciones vectoriales offline.
- Exportación JSON versionada para el futuro conector MCP remoto.

## Pantalla de entrenamiento
La sesión activa utiliza una barra superior compacta con acción Terminar, una lista desplazable de ejercicios y una barra de descanso persistente inferior. Cada ejercicio incluye una ilustración vectorial, última sesión, notas, descanso, series de calentamiento (W), series efectivas, RPE y check de completada.

Las series se guardan en SQLite. El estado de completada puede alternarse y las series pendientes y los calentamientos no participan en el cálculo de PR ni en las gráficas de trabajo efectivo.

## Abrir y compilar
1. Descomprime el ZIP.
2. Abre la carpeta `SuperHevy` desde Android Studio.
3. Espera a que Gradle sincronice el proyecto.
4. Ejecuta **Build → Build APK(s)**.

El APK de depuración se genera en `app/build/outputs/apk/debug/`. Requiere Android Studio con Android Gradle Plugin 8.7.3, Gradle 8.9 y JDK 17 o superior; la plataforma Android SDK 35 debe estar instalada.

## Identidad y compatibilidad
- Nombre mostrado: SuperHevy
- `namespace`: `com.entrenalibre.app` (coincide con el paquete Java y la clase `R`).
- `applicationId`: `com.superhevy.app` (se mantiene para actualizar la instalación 2.3.0 sin cambiar el paquete instalado).
- Versión: 2.3.1 (versionCode 6).

## Conector IA
Android no contiene claves de OpenAI o Anthropic ni llamadas directas a sus API. El proyecto conserva el contrato de exportación de datos para un servidor MCP externo. La conexión remota y sincronización bidireccional siguen siendo trabajo independiente.


## Android account and sync

The Android app supports optional Keycloak login with AppAuth (Authorization Code + PKCE S256). SQLite remains usable without an account and remains the device-side source of truth. The first implementation provides an explicit upload from **Settings → Account and synchronization**; it does not download remote data or merge remote routine edits into SQLite.

Configure the issuer and API base URL in your local Gradle user properties (do not commit environment-specific URLs):

```properties
SUPERHEVY_OIDC_ISSUER=https://YOUR_AUTH_HOST/realms/superhevy
SUPERHEVY_SYNC_API_BASE_URL=https://YOUR_API_HOST
```

The Keycloak Android client must use client ID `superhevy-android`, public-client Authorization Code flow, PKCE S256, redirect URI `com.superhevy.app:/oauth2redirect`, and the optional scope `superhevy-api`. The app stores the AppAuth state in encrypted Android preferences backed by Android Keystore. Use HTTPS endpoints; cleartext traffic is disabled. The sample `example.com` URLs are placeholders and must be replaced before building a usable release.
