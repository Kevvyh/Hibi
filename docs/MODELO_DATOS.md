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
    ASIGNATURA ||--o{ COMPONENTE_EVALUACION : incluye
    COMPONENTE_EVALUACION ||--o{ COMPONENTE_EVALUACION : agrupa
    COMPONENTE_EVALUACION ||--o{ CALIFICACION : recibe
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

- **Semestre:** `id`, nombre, fechaInicio, fechaFin, estado.
- **Asignatura:** `id`, `semestreId`, nombre, código opcional, docente opcional, color opcional, estado.
- **CondicionesAsignatura:** `id`, `asignaturaId` único y obligatorio, notaAprobacion, notaEximicion, asistenciaMinima opcional, porcentajeAsistenciaActual opcional (ingresado manualmente), precisiónDecimal y reglaRedondeo configurables por asignatura.
- **ComponenteEvaluacion:** `id`, `asignaturaId`, `parentId` opcional, tipo (directa/grupo), nombre, pesoRelativo, fecha opcional, estado.
- **Calificacion:** `id`, `componenteEvaluacionId`, nota, fechaRegistro, comentario opcional, seleccionadaVigente opcional. Cada evaluación puede tener varios intentos. Por defecto cuenta el intento más reciente; el usuario puede elegir otro intento como vigente. Cada intento se puede editar o borrar si se ingresó incorrectamente.

Los componentes forman un árbol. Un componente de tipo grupo puede contener evaluaciones y otros grupos; su peso expresa cuánto aporta al padre. Una evaluación directa es una hoja calificable. Así se combinan notas directas con categorías como “controles”, cuyos componentes se promedian dentro del peso del grupo. Los pesos de componentes hermanos no pueden superar 100%. Una hoja pendiente no equivale a nota cero. El promedio usa la nota seleccionada de cada hoja; si no hay selección manual, usa la más reciente. El usuario puede editar o borrar intentos erróneos. El redondeo y la precisión se leen desde la configuración de la asignatura. La asistencia actual es un porcentaje manual; no se almacenan marcas por clase.

### Finanzas

- **Billetera:** `id`, nombre, tipo opcional, moneda, archivada. Cada usuario puede crear la cantidad que necesite; no hay un máximo fijo.
- **Categoria:** `id`, nombre, tipo (ingreso/gasto/ambos), archivada.
- **MovimientoFinanciero:** `id`, tipo (ingreso/gasto), estado (planificado/realizado/cancelado), importe, `billeteraId`, `categoriaId`, fechaPlanificada, fechaReal, descripción, nota opcional.
- **Traspaso:** `id`, `billeteraOrigenId`, `billeteraDestinoId`, importe, fecha, nota opcional. No cuenta como ingreso ni gasto consolidado.
- **Presupuesto:** `id`, `categoriaId`, inicioPeriodo, finPeriodo, limite, `billeteraId` opcional (nulo significa todas las billeteras).
- **ObjetivoFinanciero:** `id`, nombre, importeObjetivo, fechaCreacion, fechaObjetivo opcional, estado (activo/completado/cancelado), descripción opcional.
- **AporteObjetivo:** `id`, `objetivoId`, importe, fecha, `traspasoId` opcional, nota opcional. Puede vincularse a una transferencia/asignación y no representa automáticamente un gasto de consumo.

El gasto planificado no modifica el saldo real hasta confirmarse. Los traspasos entre billeteras no aumentan ingresos ni gastos.

### Organización

- **Tarea:** `id`, título, descripción opcional, fechaVencimiento opcional, prioridad, estado, fechaCreación, fechaCompletada opcional, `serieRecurrenteId` opcional.
- **Evento:** `id`, título, descripción opcional, inicio, fin opcional, ubicación opcional, `serieRecurrenteId` opcional.
- **SerieRecurrente:** `id`, tipoOrigen, inicio, frecuencia semanal, díasSemana, fechaFin opcional, activa, versión. Sin fechaFin sigue hasta que la persona la edite o desactive. Los cambios crean una versión nueva con fecha de vigencia, sin alterar el historial anterior.
- **Recordatorio:** `id`, tipoOrigen, idOrigen, fechaHora, habilitado, estado. La referencia de origen se valida en la capa de dominio.
- **PreferenciaRecordatorio:** `id`, tipo (registro diario/evaluación/actividad), horaLocal, habilitada, díasSemana opcional.

Las evaluaciones conservan su fecha en su componente y las sesiones en su entidad; el calendario consulta esas fechas sin crear copias.

### Progreso físico

- **Rutina:** `id`, nombre, descripción opcional, activa, `serieRecurrenteId` opcional.
- **Ejercicio:** `id`, nombre, grupoMuscular opcional, descripción opcional.
- **EjercicioRutina:** `id`, `rutinaId`, `ejercicioId`, orden, seriesObjetivo opcional, repeticionesObjetivo opcional, descansoSegundos opcional.
- **SesionEntrenamiento:** `id`, `rutinaId` opcional, fechaHoraProgramada, fechaHoraInicio opcional, fechaHoraFin opcional, estado (programada/completada/omitida), nota opcional.
- **ResultadoEjercicio:** `id`, `sesionId`, `ejercicioId`, númeroSerie, repeticiones, peso opcional, nota opcional.
- **MedicionCorporal:** `id`, fecha, peso opcional, unidadPeso, medidas opcionales (por ejemplo, cintura), nota opcional.

### Registro diario y panel

- **PeriodoDiario:** `id`, tipo (mediodía/tarde/cierre), horaPreferida. Los horarios iniciales son 12:00, 16:00 y 22:00.
- **RegistroDiario:** `id`, fechaLocal, `periodoId`, respuesta (sí/no), detalle opcional, fechaRegistro, referencia al registro creado opcional. Solo una fila por fecha y período. Si responde Sí, el flujo breve registra el detalle en el módulo correspondiente y guarda el vínculo; si responde No, conserva esa respuesta.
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
- Una asignatura puede mezclar evaluaciones directas y grupos de componentes; los pesos se calculan entre hermanos y se propagan por el árbol. Las pendientes no equivalen a cero.
- Un movimiento pertenece a una billetera y categoría; se permiten múltiples billeteras. Los traspasos entre ellas no alteran el total de ingresos/gastos. Un presupuesto se define por categoría, período y billetera opcional.
- Un objetivo tiene muchos aportes; cada aporte puede vincularse a un movimiento para conservar trazabilidad sin duplicar gasto.
- Una rutina organiza ejercicios y puede tener una serie semanal indefinida. Cambiar la programación crea una versión con nueva fecha de vigencia y conserva sesiones completadas y ocurrencias anteriores.
- Las fechas académicas y físicas son la fuente que usa el calendario y el panel.

## 6. Decisiones cerradas y pendientes

1. **Cerrado:** redondeo y precisión configurables por asignatura.
2. **Cerrado:** modelo mixto de evaluaciones directas y grupos ponderados jerárquicamente.
3. **Cerrado:** el usuario puede crear tantas billeteras/cuentas como necesite; los traspasos se modelan por separado.
4. **Cerrado:** registro diario Sí/No; un Sí abre el registro breve en el módulo que corresponda y enlaza ese registro.
5. **Cerrado:** repetición semanal sin fecha de término hasta que el usuario la edite o desactive; se conserva el historial anterior.
6. **Cerrado:** cada evaluación conserva los intentos; el más reciente cuenta por defecto, el usuario puede elegir cuál queda vigente y editar o borrar un intento equivocado.
7. **Pendiente:** estrategia de archivo lógico y formato/ubicación de exportación y restauración.
8. **Cerrado:** la asistencia se ingresa como porcentaje actual manual por asignatura; no se registran clases individuales.




