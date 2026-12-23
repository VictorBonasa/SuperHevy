# SuperHevy 2.5.0 — Android

Aplicación Android nativa en Java, con persistencia SQLite local y sin funciones sociales ni límites artificiales de rutinas.

## Funciones

- Rutinas ilimitadas y biblioteca de ejercicios con búsqueda.
- Entrenamientos con series efectivas y series de calentamiento.
- Registro de kg, repeticiones, RPE y estado de finalización.
- Descanso configurable con controles rápidos −15 s / +15 s / Omitir.
- Historial, récords personales, gráficas de evolución, calendario y estadísticas.
- Tema oscuro negro/azul y tema claro.
- Notas técnicas por ejercicio e ilustraciones vectoriales offline.
- Exportación de una o varias sesiones a JSON e importación local de entrenamientos generados por una IA.

## Intercambio de entrenamientos con IA

Desde **Configuración → Datos de entrenamiento** puedes:

1. Seleccionar una o varias sesiones y guardarlas en un archivo JSON para adjuntarlo a una IA.
2. Elegir un archivo JSON con un entrenamiento generado, revisar su resumen y confirmar la importación.

La aplicación no se conecta a servicios de IA ni envía tus datos. La exportación e importación se realizan en el dispositivo. La importación añade una sesión nueva al historial; no modifica sesiones ni rutinas existentes.

### Formato JSON

El archivo de exportación utiliza el formato `superhevy.workouts` versión 1. Para importar una sesión generada, la IA debe devolver un JSON con `format: "superhevy.workout"`, `version: 1` y una estructura como esta:

```json
{
  "format": "superhevy.workout",
  "version": 1,
  "name": "Torso",
  "date": "2026-12-23",
  "duration_ms": 0,
  "exercises": [
    {
      "name": "Press banca",
      "sets": [
        {"reps": 8, "weight_kg": 60, "warmup": false, "completed": true, "rpe": 8},
        {"reps": 10, "weight_kg": 50, "warmup": false, "completed": true, "rpe": 9}
      ]
    }
  ]
}
```

Campos de serie: `reps` y `weight_kg` son obligatorios; `warmup` y `completed` son opcionales (por defecto `false` y `true`); `rpe` es opcional, de 0 a 10. La fecha puede indicarse como `date_epoch_ms` o como `date` en formato `yyyy-MM-dd`. Se importa exactamente un entrenamiento por archivo.

## Abrir y compilar

1. Descomprime el ZIP.
2. Abre la carpeta `SuperHevy` desde Android Studio.
3. Espera a que Gradle sincronice el proyecto.
4. Ejecuta **Build → Build APK(s)**.

El APK de depuración se genera en `app/build/outputs/apk/debug/`. Requiere Android Studio con Android Gradle Plugin 8.7.3, Gradle 8.9 y JDK 17 o superior; la plataforma Android SDK 35 debe estar instalada.

## Identidad y compatibilidad

- Nombre mostrado: SuperHevy
- `namespace`: `com.entrenalibre.app`.
- `applicationId`: `com.superhevy.app` (se mantiene para actualizar la instalación anterior).
- Versión: 2.5.0 (versionCode 8).

SQLite sigue siendo la única base de datos de la aplicación y los datos permanecen en el dispositivo.
