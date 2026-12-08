# Hibi — Arquitectura técnica inicial

## Plataforma y herramientas

- Android primero, Kotlin y Jetpack Compose.
- Un módulo Gradle `app` en la V0.1 para reducir configuración y facilitar el aprendizaje.
- Room sobre SQLite para persistencia local; sin cuenta, backend ni sincronización.
- Android Studio aporta SDK, emulador y diagnóstico. El código se puede editar desde VS Code.

## Capas dentro de la aplicación

```text
Interfaz Compose
  Pantallas, componentes, navegación y estado visible
        ↓
ViewModels y casos de uso
  Acciones de usuario y reglas de producto
        ↓
Repositorios
  Fuente de datos única por área
        ↓
Room / SQLite
  Entidades, DAO, migraciones y consultas locales
```

La primera estructura organiza los paquetes por responsabilidad (`ui`, `domain`, `data`) dentro del único módulo Android. Si el tamaño del producto lo exige, extraeremos módulos Gradle más adelante.

## Navegación inicial

La barra inferior tendrá cinco destinos: **Universidad**, **Finanzas**, **Hoy** (centrado), **Organización** y **Progreso físico**. Hoy resume las áreas; las fechas de evaluaciones y entrenamientos se consultan desde sus módulos de origen, sin duplicarlas. Los cambios entre pestañas combinan desvanecido y un desenfoque breve. La pestaña Hoy usa celeste claro como acento.

## Persistencia y privacidad

Room es la fuente local de verdad. La primera entidad persistida es Asignatura, incluidas sus reglas obligatorias y asistencia manual. La interfaz observa cambios desde ViewModels y no ejecuta consultas SQL directamente. Los cálculos académicos y financieros vivirán en lógica de dominio para poder verificarlos sin depender de Compose. Las operaciones que afectan varios registros se harán en transacciones.

Las migraciones conservan datos entre versiones (14 → 15 añade `daily_check_ins`). La base está cifrada con SQLCipher; la clave aleatoria se guarda envuelta con una clave del Android Keystore (`security/DatabaseKeyManager`). Una base sin cifrar de versiones 0.1.x se convierte en el primer arranque (`security/DatabaseBootstrap`) verificando el resultado antes de reemplazar y destruir la copia en claro. El respaldo (`data/backup`) exporta/restaura en JSON o en una copia `.hibidb` protegida con contraseña, siempre validando antes y escribiendo en una sola transacción.

## Recordatorios

Los avisos usan `AlarmManager` (alarmas inexactas con permiso de Doze, sin permiso de alarmas exactas) y se reprograman tras reinicio, actualización de la app y cambios de hora o zona (`OrganizationBootReceiver` → `ReminderRescheduler`). Las actividades semanales rearman su siguiente recordatorio al dispararse. El registro diario guardará una respuesta por fecha y período; el detalle afirmativo se enlaza al registro real del módulo para evitar duplicados.

## Primera entrega técnica

1. Proyecto Gradle compilable y tema visual.
2. Navegación entre los cinco destinos y estados vacíos útiles.
3. Persistencia Room y modelos base.
4. Flujos CRUD por módulo, comenzando por Universidad y Organización.
5. Finanzas, progreso físico, panel, notificaciones y respaldo.

Cada entrega mantendrá la app ejecutable y local-first.

