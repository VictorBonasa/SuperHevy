# SuperHevy 2.3.1 — corrección de arranque

- Corregido el `namespace` de Android para que coincida con el paquete Java `com.entrenalibre.app`.
- Fijado el nombre completo de `MainActivity` en el manifiesto para evitar que Android resuelva una clase inexistente.
- Se mantiene `applicationId com.superhevy.app` para que esta versión pueda actualizar la instalación 2.3.0.
- Incrementados `versionCode` y `versionName`.


## Interfaz de entrenamiento
- Barra superior compacta para la sesión activa, separada de la navegación general.
- Pantalla de sesión con fondo negro, superficies gris carbón y azul eléctrico, siguiendo las referencias visuales aportadas.
- Barra inferior persistente para descanso, con controles −15 s, +15 s y Omitir.
- Tarjetas por ejercicio con ilustración vectorial offline, nombre, nota, descanso y resumen de series.
- Tabla de series con número, rendimiento anterior, kg, repeticiones, RPE y estado de finalización.
- Las series completadas se muestran en verde; las de calentamiento se identifican con W y tono ámbar.
- Acciones separadas para añadir calentamientos y series efectivas.
- Pulsación larga sobre una serie para cambiar su estado o eliminarla.
- Notas técnicas por ejercicio y selector de duración de descanso.

## Datos y lógica
- Migración SQLite v2 → v3 con campos `is_warmup`, `completed` y `rpe`.
- Los calentamientos y las series pendientes quedan excluidos de récords personales y gráficas.
- Los valores de la sesión anterior aparecen en la columna ANTERIOR.
- El registro de series conserva peso, repeticiones, RPE, tipo y estado.

## Marca y biblioteca
- Nueva marca SuperHevy.
- Nuevo icono de aplicación con mancuerna y monograma SH.
- Biblioteca y selector de ejercicios con búsqueda, grupo muscular e ilustraciones vectoriales.
