# LifeOS — Modelo de datos inicial

**Estado:** propuesta para revisión  
**Persistencia prevista:** Room sobre SQLite  
**Principio:** los datos tienen un único origen; paneles y resúmenes se calculan a partir de ellos.

## 1. Convenciones

- Cada registro tendrá un identificador estable (UUID) para facilitar relaciones y futuras exportaciones.
- Fechas de calendario se guardarán como fecha local; instantes y recordatorios como fecha/hora con zona horaria del dispositivo.
- Importes monetarios se almacenarán como enteros en la unidad menor de la moneda (por ejemplo, pesos chilenos), evitando errores de coma flotante.
- Las notas y ponderaciones usarán tipos decimales con precisión explícita.
- Los registros importantes se archivarán o cambiarán de estado antes de borrarse, para proteger el historial.

## 2. Entidades y relaciones

```mermaid
erDiagram
    SEMESTRE ||--o{ ASIGNATURA : contiene
    ASIGNATURA ||--|| CONDICIONES_ASIGNATURA : configura
    ASIGNATURA ||--o{ EVALUACION : incluye
    EVALUACION ||--o{ CALIFICACION : recibe
    CATEGORIA ||--o{ MOVIMIENTO_FINANCIERO : clasifica
    PRESUPUESTO }o--|| CATEGORIA : limita
    OBJETIVO_FINANCIERO ||--o{ APORTE_OBJETIVO : registra
    RUTINA ||--o{ EJERCICIO_RUTINA : define
    EJERCICIO ||--o{ EJERCICIO_RUTINA : usa
    RUTINA ||--o{ SESION_ENTRENAMIENTO : programa
    SESION_ENTRENAMIENTO ||--o{ RESULTADO_EJERCICIO : registra
    EJERCICIO ||--o{ RESULTADO_EJERCICIO : mide
    TAREA ||--o{ RECORDATORIO : avisa
    EVENTO ||--o{ RECORDATORIO : avisa
    EVALUACION ||--o{ RECORDATORIO : avisa
    SESION_ENTRENAMIENTO ||--o{ RECORDATORIO : avisa
    PERIODO_DIARIO ||--o{ REGISTRO_DIARIO : agrupa
```

## 3. Entidades propuestas

### Universidad

- **Semestre:** `id`, nombre, fechaInicio, fechaFin, estado.
- **Asignatura:** `id`, `semestreId`, nombre, código opcional, docente opcional, color opcional, estado.
- **CondicionesAsignatura:** `id`, `asignaturaId` único y obligatorio, notaAprobacion, notaEximicion, asistenciaMinima opcional, reglaRedondeo (pendiente de definición).
- **Evaluacion:** `id`, `asignaturaId`, nombre, fecha opcional, ponderacion, estado (pendiente/completada).
- **Calificacion:** `id`, `evaluacionId`, nombreComponente opcional, nota, fechaRegistro. Permite más de una calificación por evaluación si la asignatura combina componentes; confirmar si se requiere en V0.1.

La ponderación se asigna a la evaluación o componente según la decisión pendiente. La suma aplicable no puede superar 100%. Las evaluaciones sin calificación siguen siendo pendientes, no notas cero.

### Finanzas

- **Categoria:** `id`, nombre, tipo (ingreso/gasto/ambos), archivada.
- **MovimientoFinanciero:** `id`, tipo (ingreso/gasto), estado (planificado/realizado/cancelado), importe, `categoriaId`, fechaPlanificada, fechaReal, descripción, nota opcional.
- **Presupuesto:** `id`, `categoriaId`, inicioPeriodo, finPeriodo, limite.
- **ObjetivoFinanciero:** `id`, nombre, importeObjetivo, fechaCreacion, fechaObjetivo opcional, estado (activo/completado/cancelado), descripción opcional.
- **AporteObjetivo:** `id`, `objetivoId`, importe, fecha, movimientoId opcional. Si se vincula a un movimiento, ese vínculo representa una transferencia/asignación y no un gasto de consumo.

Decisión de alcance sugerida: el primer modelo puede partir con una sola billetera lógica. Añadir múltiples cuentas requeriría entidad `Cuenta` y reglas de transferencia explícitas.

### Organización y notificaciones

- **Tarea:** `id`, título, descripción opcional, fechaVencimiento opcional, prioridad, estado, fechaCreación, fechaCompletada opcional.
- **Evento:** `id`, título, descripción opcional, inicio, fin opcional, ubicación opcional, reglaRecurrencia opcional.
- **Recordatorio:** `id`, tipoOrigen, idOrigen, fechaHora, habilitado, estado. Como la fuente puede pertenecer a varios módulos, su integridad se valida en la capa de dominio; alternativa más estricta: tablas de recordatorio separadas por tipo de origen.
- **PreferenciaRecordatorio:** `id`, tipo (registro diario/evaluación/actividad), horaLocal, habilitada, díasSemana opcional.

Las evaluaciones conservan su fecha en `Evaluacion`; las sesiones en `SesionEntrenamiento`; el calendario consulta esas fechas y no crea una segunda copia de cada elemento.

### Progreso físico

- **Rutina:** `id`, nombre, descripción opcional, activa.
- **Ejercicio:** `id`, nombre, grupoMuscular opcional, descripción opcional.
- **EjercicioRutina:** `id`, `rutinaId`, `ejercicioId`, orden, seriesObjetivo opcional, repeticionesObjetivo opcional, descansoSegundos opcional.
- **SesionEntrenamiento:** `id`, `rutinaId` opcional, fechaHoraProgramada, fechaHoraInicio opcional, fechaHoraFin opcional, estado (programada/completada/omitida), nota opcional.
- **ResultadoEjercicio:** `id`, `sesionId`, `ejercicioId`, númeroSerie, repeticiones, peso opcional, nota opcional.
- **MedicionCorporal:** `id`, fecha, peso opcional, unidadPeso, medidas opcionales (por ejemplo, cintura), nota opcional.

### Registro diario y panel

- **PeriodoDiario:** `id`, tipo (mediodía/tarde/cierre), horaPreferida. Las horas iniciales serán 12:00, 16:00 y 22:00.
- **RegistroDiario:** `id`, fechaLocal, `periodoId`, respuesta, fechaRegistro, único por combinación de fecha y período.
- **Panel:** no requiere tabla propia. Sus tarjetas se derivan de asignaturas, movimientos, objetivos, tareas, eventos, sesiones y registros diarios.

## 4. Restricciones e índices

- Claves foráneas desde entidades hijas a sus padres; eliminar/archivar una asignatura no debe borrar accidentalmente su historial.
- Índices por fecha en evaluaciones, tareas, eventos, movimientos, sesiones y mediciones.
- Única condición académica por asignatura; la creación de la asignatura y sus condiciones se guardará como una operación atómica.
- Nota dentro de [1,0, 7,0]; ponderación no negativa; suma de ponderaciones aplicables ≤ 100%.
- Importe de movimiento y objetivo mayor que cero; importe del aporte no negativo.
- Una respuesta diaria por fecha y período; editar la respuesta actualiza esa fila.
- Estados y tipos se representarán con valores cerrados validados por la aplicación.

## 5. Relaciones principales en texto

- Un semestre contiene muchas asignaturas; cada asignatura tiene exactamente una configuración académica y puede tener muchas evaluaciones.
- Una evaluación puede tener cero o varias calificaciones; las pendientes no equivalen a cero.
- Un movimiento pertenece a una categoría; un presupuesto se define por categoría y período.
- Un objetivo tiene muchos aportes; cada aporte puede vincularse a un movimiento para conservar trazabilidad sin duplicar gasto.
- Una rutina organiza ejercicios; sus sesiones y resultados mantienen el historial aun si la rutina cambia.
- Las fechas académicas y físicas son la fuente que usa el calendario y el panel.

## 6. Pendientes de validar

1. Redondeo académico y cálculo de aprobación cuando existe asistencia mínima.
2. Evaluaciones con componentes internos y su relación con la ponderación global.
3. Una o varias billeteras/cuentas financieras.
4. Reglas de recurrencia para eventos y sesiones.
5. Estrategia de borrado: archivo lógico y exportación/restauración.
6. Si el registro diario será texto libre breve o tendrá campos rápidos por módulo además de texto.
