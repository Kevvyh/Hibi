# Hibi

Hibi es una aplicación Android local-first para reunir universidad, finanzas, organización y progreso físico en un panel personal. La primera versión se construye en Kotlin y Jetpack Compose, con datos locales mediante Room/SQLite.

## Estado

La base Android incluye el tema oscuro, navegación con Hoy al centro y transición celeste. Universidad organiza cursos por semestre, calcula promedios ponderados por créditos, y ofrece detalle con evaluaciones, escenarios, escalas de notas y calculadora rápida. Finanzas permite crear cuentas, registrar ingresos/gastos realizados o planificados, fijar presupuestos mensuales, llevar objetivos con aportes separados y traspasar dinero entre cuentas. Organización permite guardar tareas y eventos, repetirlos semanalmente y conservar el historial de tareas completadas. El progreso físico y las funciones avanzadas del panel siguen en desarrollo. El alcance, modelo y arquitectura están en `docs/`.

El identificador Android de la instalación y el archivo SQLite se mantienen internamente para que la actualización conserve los datos locales existentes; el nombre visible de la app y los paquetes Kotlin ahora son Hibi.

## Abrir y compilar

1. Abrir esta carpeta en Android Studio o editarla desde VS Code.
2. Usar el JDK integrado en Android Studio y sincronizar el proyecto Gradle.
3. Ejecutar la configuración `app` en un emulador o dispositivo Android.

El SDK de Android debe estar instalado. No se necesita conexión a Internet para usar la aplicación cuando haya funciones implementadas; la primera sincronización de Gradle puede descargar dependencias.

## Decisiones

- Android primero; futura versión Windows por evaluar.
- Kotlin, Jetpack Compose, Room y SQLite.
- Sin cuenta ni servidor remoto en la primera versión.
- Diseño oscuro, minimalista y de inspiración japonesa.

## Vista previa en el Honor

El Honor 400 5G es el dispositivo de vista previa principal. Después de cambios en la app, ejecutar desde PowerShell:

```powershell
.\scripts\run-on-honor.ps1
```

El script compila la aplicación, la instala en el Honor conectado y la abre. Se detiene con un mensaje si el teléfono no está conectado y autorizado.

