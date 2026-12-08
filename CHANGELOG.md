# Cambios

## 0.2.0 (2026-12-08)

### Añadido
- **Ajustes** (engranaje en Hoy): seguridad, notificaciones y registro diario, respaldo y datos, zona de riesgo, acerca de.
- **Base cifrada con SQLCipher**; migración automática de la base sin cifrar de 0.1.x.
- **Bloqueo opcional** con huella/rostro/bloqueo de pantalla; ocultar contenido en recientes y capturas.
- **Registro diario** completo: avisos 12:00/16:00/22:00 con Sí/No, vínculo al gasto o actividad guardados, tarjeta en Hoy, un registro por fecha y período (migración de datos 14 → 15).
- **Respaldo y restauración**: copia `.hibidb` protegida con contraseña y exportación/importación JSON.
- Ícono de la app, ícono de notificaciones, `strings.xml`, reglas de extracción de datos.
- Configuración de release: R8, reducción de recursos y firma por `keystore.properties`.
- Pruebas unitarias: registro diario, recordatorios, bloqueo, formato de respaldo y números.
- Documentación: `docs/SEGURIDAD.md`, `docs/PRIVACIDAD.md`.

### Corregido
- Los recordatorios de tareas/eventos semanales ya no se pierden: se rearman al dispararse y al editar.
- Los recordatorios se reprograman tras reiniciar, actualizar la app y cambiar hora o zona horaria.
- No se avisa de una tarea ya completada ni de actividades borradas (por ejemplo, tras restaurar un respaldo).
- Borrar una asignatura es atómico (evaluaciones, escalas y asignatura en una sola transacción).
- Los campos decimales rechazan `NaN` e `Infinity`.
- Se eliminó código muerto (`ModuleScreen`).
