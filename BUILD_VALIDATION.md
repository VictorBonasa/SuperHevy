# SuperHevy 2.3.1 — corrección de inicio

## Causa corregida

La versión 2.3.0 declaraba `namespace = com.superhevy.app`, aunque las clases Java estaban declaradas en `com.entrenalibre.app`. Esto separaba la clase `R` del paquete que la usa y hacía que el nombre relativo `.MainActivity` pudiera resolverse a un componente distinto del que existe en el código.

La versión 2.3.1 deja la configuración así:

- `namespace`: `com.entrenalibre.app` — coincide con los paquetes Java y la clase `R`.
- Actividad del manifiesto: `com.entrenalibre.app.MainActivity` — nombre completamente cualificado.
- `applicationId`: `com.superhevy.app` — se conserva para actualizar la instalación SuperHevy 2.3.0.
- `versionCode`: `6`.

## Comprobaciones realizadas en este entorno

- Parseo de todos los XML de Android.
- Parseo de los JSON del conector.
- Comprobación de coherencia entre namespace, paquetes Java y actividad lanzadora.
- Comprobación de recursos usados por el icono adaptativo.
- Comprobación de delimitadores Java.
- Prueba de la migración SQLite v2 → v3 y ejecución de las consultas principales con SQLite.
- Integridad del ZIP de entrega.

## Comprobación pendiente

No se ha podido generar ni ejecutar un APK en este entorno: no están instalados Android SDK, Gradle ni un emulador Android. Para la compilación local se requiere Android Studio, Android SDK Platform 35, Android Gradle Plugin 8.7.3, Gradle 8.9 y JDK 17 o superior.
