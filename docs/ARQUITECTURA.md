# LifeOS — Arquitectura técnica inicial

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

Las migraciones conservarán datos entre versiones. Antes de V1 se añadirá exportación/restauración; la base local por sí sola no se considera cifrada.

## Recordatorios

Los avisos usarán los mecanismos del sistema Android y se reprogramarán después de reinicios y cambios de hora. El registro diario guardará una respuesta por fecha y período; el detalle afirmativo se enlaza al registro real del módulo para evitar duplicados.

## Primera entrega técnica

1. Proyecto Gradle compilable y tema visual.
2. Navegación entre los cinco destinos y estados vacíos útiles.
3. Persistencia Room y modelos base.
4. Flujos CRUD por módulo, comenzando por Universidad y Organización.
5. Finanzas, progreso físico, panel, notificaciones y respaldo.

Cada entrega mantendrá la app ejecutable y local-first.

