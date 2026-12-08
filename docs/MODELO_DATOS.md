# Hibi — Modelo de datos inicial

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
    ASIGNATURA ||--o{ COMPONENTE_EVALUACION : incluye
    ASIGNATURA ||--o{ ESCALA_NOTAS : configura
    BILLETERA ||--o{ MOVIMIENTO_FINANCIERO : registra
    BILLETERA ||--o{ TRASPASO : origen
    BILLETERA ||--o{ TRASPASO : destino
    CATEGORIA ||--o{ MOVIMIENTO_FINANCIERO : clasifica
    CATEGORIA ||--o{ PRESUPUESTO : limita
    OBJETIVO_FINANCIERO ||--o{ APORTE_OBJETIVO : registra
    RUTINA ||--o{ EJERCICIO_RUTINA : define
    EJERCICIO ||--o{ EJERCICIO_RUTINA : usa
    RUTINA ||--o{ SESION_ENTRENAMIENTO : programa
    SESION_ENTRENAMIENTO ||--o{ RESULTADO_EJERCICIO : registra
    EJERCICIO ||--o{ RESULTADO_EJERCICIO : mide
    PERIODO_DIARIO ||--o{ REGISTRO_DIARIO : agrupa
    REGISTRO_DIARIO o|--o{ MOVIMIENTO_FINANCIERO : vincula
    REGISTRO_DIARIO o|--o{ TAREA : vincula
    REGISTRO_DIARIO o|--o{ SESION_ENTRENAMIENTO : vincula
```

## 3. Entidades propuestas

### Universidad

- **Semestre:** `id`, nombre, indicador de semestre actual y fecha de creación. Una persona puede crear y seleccionar varios semestres; los nombres se validan sin distinguir mayúsculas/minúsculas. Solo se elimina un semestre vacío para evitar perder cursos y sus evaluaciones.
- **Asignatura/curso:** `id`, `semestreId`, nombre, créditos opcionales, nota de aprobación, nota de eximición, asistencia mínima opcional, porcentaje de asistencia actual opcional ingresado manualmente, precisión decimal, regla de redondeo y fechas de creación/actualización.
- **Evaluación directa:** `id`, `asignaturaId`, nombre, ponderación, nota vigente opcional y fecha de evaluación opcional. Editar la nota reemplaza su valor; no se guarda historial de intentos. Las evaluaciones pendientes no equivalen a cero ni participan en el promedio.
- **Examen de aprobación:** un componente separado por asignatura, con ponderación independiente y nota opcional. La nota final es promedio previo × (100% − ponderación del examen) + nota del examen × ponderación del examen.
- **Escala de notas:** `id`, `asignaturaId`, nombre, puntaje total, nota mínima/máxima, nota aprobatoria, exigencia porcentual, incremento y fórmula (Estándar Chile o Lineal). Cada escala pertenece a un curso y puede usarse para convertir puntajes.
- **Calculadora rápida:** filas temporales de nota/porcentaje y opción de fijarlas en preferencias locales del dispositivo; no forman parte del promedio de una asignatura.

El promedio del curso normaliza por el peso de las evaluaciones directas que ya tienen nota. El porcentaje evaluado se informa por separado. El promedio semestral pondera los promedios de curso por sus créditos; los cursos sin créditos usan ponderación unitaria. Las proyecciones simulan notas pendientes sin guardarlas. El redondeo y la precisión se leen desde la configuración de cada curso. La asistencia actual es un porcentaje manual; no se almacenan marcas por clase.

### Finanzas

- **Cuenta/billetera:** `id`, nombre único, moneda (CLP), archivada y fecha de creación. Se pueden crear tantas como se necesiten.
- **Categoría:** `id`, nombre, tipo (ingreso/gasto/ambos) y fecha de creación. Se crea o reutiliza al registrar un movimiento.
- **Movimiento financiero:** `id`, tipo (ingreso/gasto), estado (planificado/realizado), monto en pesos enteros, `walletId`, `categoryId` opcional, descripción, fecha y nota opcional.
- **Traspaso:** `id`, cuenta origen/destino, monto, fecha y nota opcional. Descuenta del origen y suma al destino, pero no se considera ingreso ni gasto.
- **Presupuesto mensual:** `id`, nombre de categoría, límite, mes de aplicación y cuenta opcional (nulo aplica a todas).
- **Objetivo de ahorro/compra:** `id`, nombre, monto meta, fecha objetivo opcional y estado (activo/completado/cancelado).
- **Aporte al objetivo:** `id`, `goalId`, monto, fecha y nota opcional. Su suma determina el avance del objetivo y se mantiene aparte del saldo y los gastos de las cuentas.

Los movimientos planificados no modifican el saldo real hasta confirmarse. Los presupuestos comparan el límite mensual con gastos realizados de esa categoría. Los traspasos entre cuentas modifican sus saldos individuales, pero no el saldo consolidado ni los totales de ingresos/gastos. Los aportes a objetivos no se suman al saldo disponible ni se registran como gastos de consumo.

### Organización

- **Tarea:** `id`, título, descripción opcional, fechaVencimiento, horaVencimiento opcional, prioridad, repetición semanal opcional, archivada, fechaCreación.
- **OcurrenciaTarea:** `tareaId`, fechaVencimiento, completada. Se conserva cada fecha completada aunque la tarea se repita.
- **Evento:** `id`, título, descripción opcional, inicio, término opcional, ubicación opcional, repetición semanal opcional.
- **SerieRecurrente:** `id`, tipoOrigen, inicio, frecuencia semanal, díasSemana, fechaFin opcional, activa, versión. Sin fechaFin sigue hasta que la persona la edite o desactive. Los cambios crean una versión nueva con fecha de vigencia, sin alterar el historial anterior.
- **Recordatorio:** `id`, tipoOrigen, idOrigen, fechaHora, desplazamiento respecto al inicio de la actividad. La referencia de origen se valida en la capa de dominio; al editar o quitar una actividad, sus avisos se actualizan o cancelan.
- **PreferenciaRecordatorio:** `id`, tipo (registro diario/evaluación/actividad), horaLocal, habilitada, díasSemana opcional.

Las evaluaciones conservan su fecha en su componente y las sesiones en su entidad; el calendario consulta esas fechas sin crear copias.

### Progreso físico

- **Rutina (`workout_routines`):** `id`, nombre, descripción, días de la semana y estado activo. Los días se repiten cada semana mientras la rutina siga activa; editar los días cambia las repeticiones futuras.
- **Ejercicio de rutina (`routine_exercises`):** `id`, `routineId`, nombre, posición, series objetivo, repeticiones objetivo y peso objetivo opcional. El calendario semanal muestra estos valores; al marcar una sesión como realizada, se copian al historial.
- **Sesión (`workout_sessions`):** `id`, `routineId` opcional, nombre de rutina guardado como referencia histórica, fecha, estado y nota. El historial permanece aunque se edite o elimine la rutina.
- **Resultado de ejercicio (`exercise_results`):** `id`, `sessionId`, nombre del ejercicio guardado, series, repeticiones y peso utilizado opcional.
- **Perfil físico (`physical_profile`):** altura en centímetros para calcular el IMC junto al último peso registrado.
- **Historial de peso (`body_measurements`):** `id`, fecha y peso registrado. Los campos de medidas anteriores se conservan en el esquema para no perder datos ya guardados.

### Registro diario y panel

- **PeriodoDiario:** `id`, tipo (mediodía/tarde/cierre), horaPreferida. Los horarios iniciales son 12:00, 16:00 y 22:00.
- **RegistroDiario:** `id`, fechaLocal, `periodoId`, respuesta (sí/no), detalle opcional, fechaRegistro, referencia al registro creado opcional. Solo una fila por fecha y período. Si responde Sí, el flujo breve registra el detalle en el módulo correspondiente y guarda el vínculo; si responde No, conserva esa respuesta.
- **Implementación (v15):** tabla `daily_check_ins` (`id` = `<díaEpoch>:<período>`, único por fecha y período; `answer` YES/NO; `linkedType` MOVEMENT/TASK/NONE; `linkedId`; `note`). Un Sí con gasto crea o actualiza un movimiento realizado; con actividad, una tarea completada ese día. Cambiar de tipo no borra el registro anterior.
- **Panel:** no requiere tabla propia. Sus tarjetas se derivan de asignaturas, movimientos, objetivos, tareas, eventos, sesiones y registros diarios.

### Calendario y series recurrentes

Las tareas, eventos y rutinas admiten una serie semanal activa sin fecha final. Al cambiarla se registra una nueva versión efectiva desde una fecha; las sesiones y ocurrencias pasadas y completadas permanecen intactas. El usuario puede pausar o desactivar la serie.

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
- Una asignatura usa evaluaciones normales directas y puede tener un examen de aprobación. Las pendientes no equivalen a cero.
- Un movimiento pertenece a una billetera y categoría; se permiten múltiples billeteras. Los traspasos entre ellas no alteran el total de ingresos/gastos. Un presupuesto se define por categoría, período y billetera opcional.
- Un objetivo tiene muchos aportes; cada aporte puede vincularse a un movimiento para conservar trazabilidad sin duplicar gasto.
- Una rutina organiza ejercicios y puede tener una serie semanal indefinida. Cambiar la programación crea una versión con nueva fecha de vigencia y conserva sesiones completadas y ocurrencias anteriores.
- Las fechas académicas y físicas son la fuente que usa el calendario y el panel.

## 6. Decisiones cerradas y pendientes

1. **Cerrado:** redondeo y precisión configurables por asignatura.
2. **Cerrado:** evaluaciones normales directas, más un examen de aprobación opcional ponderado sobre el promedio previo.
3. **Cerrado:** el usuario puede crear tantas billeteras/cuentas como necesite; los traspasos se modelan por separado.
4. **Cerrado:** registro diario Sí/No; un Sí abre el registro breve en el módulo que corresponda y enlaza ese registro.
5. **Cerrado:** repetición semanal sin fecha de término hasta que el usuario la edite o desactive; se conserva el historial anterior.
6. **Cerrado:** cada evaluación directa guarda una sola nota vigente, opcional. Editar la nota reemplaza la anterior; una evaluación pendiente no participa en el promedio.
7. **Parcial:** el formato de exportación/restauración quedó cerrado (JSON versionado y copia `.hibidb`; la ubicación la elige la persona). **Pendiente:** estrategia de archivo lógico.
8. **Cerrado:** la asistencia se ingresa como porcentaje actual manual por asignatura; no se registran clases individuales.




