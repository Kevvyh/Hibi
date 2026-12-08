# Hibi

Hibi es una aplicación Android local-first para reunir universidad, finanzas, organización y progreso físico en un panel personal. La primera versión se construye en Kotlin y Jetpack Compose, con datos locales mediante Room/SQLite.

## Estado

La base Android incluye el tema oscuro, navegación con Hoy al centro y transición celeste. Universidad organiza cursos por semestre, calcula promedios ponderados por créditos, y ofrece detalle con evaluaciones, escenarios, escalas de notas y calculadora rápida. Finanzas permite crear cuentas, registrar ingresos/gastos realizados o planificados, fijar presupuestos mensuales, llevar objetivos con aportes separados y traspasar dinero entre cuentas. Organización permite guardar tareas y eventos, repetirlos semanalmente y conservar el historial de tareas completadas. El progreso físico y el panel Hoy están disponibles; Hoy incluye el **registro diario** (avisos a las 12:00, 16:00 y 22:00 con Sí/No que enlazan el gasto o la actividad realmente guardados). Los **Ajustes** (icono de engranaje en Hoy) reúnen seguridad, notificaciones, respaldo y borrado de datos. El alcance, modelo y arquitectura están en `docs/`.

El identificador Android de la instalación y el archivo SQLite se mantienen internamente para que la actualización conserve los datos locales existentes; el nombre visible de la app y los paquetes Kotlin ahora son Hibi.

## Abrir y compilar

1. Abrir esta carpeta en Android Studio o editarla desde VS Code.
2. Usar el JDK integrado en Android Studio y sincronizar el proyecto Gradle.
3. Ejecutar la configuración `app` en un emulador o dispositivo Android.

El SDK de Android debe estar instalado. No se necesita conexión a Internet para usar la aplicación cuando haya funciones implementadas; la primera sincronización de Gradle puede descargar dependencias.

## Seguridad y privacidad

- Base de datos **cifrada con SQLCipher**; la clave la genera la app y se protege con el Android Keystore. Las bases de versiones anteriores se cifran solas al actualizar.
- **Bloqueo opcional** con huella, rostro o bloqueo de pantalla, y ocultar contenido en "recientes" y capturas.
- **Sin permiso de Internet**: ningún dato sale del teléfono. Sin copias automáticas a la nube.
- **Respaldo** manual: copia `.hibidb` protegida con contraseña (recomendada) o JSON legible (sin cifrar).

Detalles, límites y lista de verificación en [`docs/SEGURIDAD.md`](docs/SEGURIDAD.md) y [`docs/PRIVACIDAD.md`](docs/PRIVACIDAD.md).

## Publicar una versión de release

Ver "Firma y release" en `docs/SEGURIDAD.md`. Resumen: crear un keystore, copiar `keystore.properties.example` a `keystore.properties` (ignorado por git) y ejecutar `./gradlew bundleRelease` o `assembleRelease`.

## Pruebas

`./gradlew testDebugUnitTest` ejecuta las pruebas unitarias (reglas de organización, registro diario, recordatorios, bloqueo, formato de respaldo y validación numérica).

## Decisiones

- Android primero; futura versión Windows por evaluar.
- Kotlin, Jetpack Compose, Room y SQLite.
- Sin cuenta ni servidor remoto en la primera versión.
- Datos cifrados en el dispositivo (SQLCipher) y respaldo manual.
- Diseño oscuro, minimalista y de inspiración japonesa.

## Vista previa en el Honor

El Honor 400 5G es el dispositivo de vista previa principal. Después de cambios en la app, ejecutar desde PowerShell:

```powershell
.\scripts\run-on-honor.ps1
```

El script compila la aplicación, la instala en el Honor conectado y la abre. Se detiene con un mensaje si el teléfono no está conectado y autorizado.

