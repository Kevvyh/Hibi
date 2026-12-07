# LifeOS — Requisitos del producto

**Estado:** borrador para revisión  
**Versión objetivo:** primera versión funcional (V0.1)  
**Plataforma inicial:** Android  
**Idioma de interfaz inicial:** español

## 1. Propósito

LifeOS reúne en un solo lugar la organización académica, las finanzas personales, las actividades diarias y el progreso físico. Busca ayudar a recordar compromisos y mantener un registro práctico, sin exigir formularios largos ni conexión a Internet.

## 2. Personas y contexto de uso

La primera persona usuaria administra su propio dinero, asiste a clases, entrena y quiere mejorar su constancia. La aplicación debe permitir registrar algo rápidamente y consultar un resumen general. El diseño acordado es oscuro, minimalista y con inspiración japonesa, pensado primero para Android.

## 3. Alcance funcional

La primera versión tendrá los cinco módulos siguientes. Cada módulo tendrá una capacidad básica y utilizable; las funciones avanzadas pueden crecer en versiones posteriores.

### Universidad

- Crear y editar semestres y asignaturas.
- Cada asignatura debe guardar obligatoriamente sus condiciones propias: nota mínima de aprobación, nota de eximición, ponderaciones de evaluaciones y, si aplica, asistencia mínima.
- Registrar evaluaciones con nombre, fecha, ponderación y una o más calificaciones.
- Admitir notas entre 1,0 y 7,0, con precisión decimal configurable en la entrada.
- Calcular promedio ponderado actual y estimar la nota necesaria en evaluaciones pendientes para alcanzar un objetivo indicado (por ejemplo, aprobación o eximición).
- Mostrar evaluaciones próximas y permitir configurar recordatorios.

### Finanzas

- Registrar ingresos y gastos realizados, además de gastos planificados.
- Permitir categorías personalizadas e historial consultable.
- Definir presupuestos por categoría y período.
- Crear objetivos de ahorro o compra que permanezcan activos durante meses hasta completarse o cancelarse.
- Mostrar resúmenes y gráficos de ingresos y gastos.
- Un gasto planificado no reduce el saldo ni cuenta como gasto realizado hasta confirmarse.
- El avance de un objetivo no se sumará automáticamente al saldo disponible. Si se registran aportes, deberán quedar diferenciados de gastos para evitar duplicar el dinero.

### Organización

- Crear tareas y eventos con fecha, prioridad, estado y recordatorios opcionales.
- Marcar actividades como completadas y mantener tareas vencidas visibles.
- Reunir en vistas de calendario y próximas actividades las fechas de tareas, eventos, evaluaciones y entrenamientos, conservando su módulo de origen.

### Progreso físico

- Crear rutinas y programar días de entrenamiento.
- Registrar ejercicios, sesiones y resultados (series, repeticiones y peso utilizado).
- Registrar peso corporal y medidas con fecha.
- Marcar sesiones completadas y consultar el historial y estadísticas de evolución.

### Panel y registro diario

- Mostrar resumen del día, próximas actividades y datos útiles de los otros módulos (evaluaciones, pendientes, situación financiera, entrenamientos y objetivos).
- Ofrecer avisos diarios a las 12:00, 16:00 y 22:00 para preguntar qué hizo la persona durante el período correspondiente.
- Permitir responder rápidamente y consultar el historial diario. Los horarios y avisos podrán activarse o desactivarse.
- El panel calculará sus datos desde los módulos; no mantendrá copias duplicadas de ellos.

## 4. Requisitos de calidad

- **Local-first:** funciones centrales disponibles sin Internet y datos almacenados en el dispositivo mediante SQLite/Room.
- **Persistencia:** los datos sobreviven al cierre y reinicio de la aplicación.
- **Integridad:** entradas validadas y operaciones de escritura diseñadas para evitar duplicados y pérdida de datos.
- **Privacidad:** no se enviarán datos a servicios remotos en la primera versión. El almacenamiento local no se presentará como cifrado automáticamente.
- **Mantenibilidad:** separación entre interfaz, reglas de negocio y acceso a datos para facilitar futuras versiones, incluida una posible versión Windows.
- **Usabilidad:** registro frecuente en pocos pasos, diseño adaptable a distintos tamaños de pantalla y tema oscuro.
- **Respaldo:** se debe diseñar una forma de exportar y restaurar los datos antes de considerar estable la versión de uso diario.

## 5. Reglas de negocio iniciales

1. Toda asignatura necesita sus propios parámetros de aprobación/eximición y su esquema de ponderaciones.
2. Una nota debe estar entre 1,0 y 7,0.
3. Las ponderaciones de una asignatura no pueden exceder 100%; el cálculo debe indicar si aún hay porcentaje sin asignar.
4. Una calificación pendiente no equivale a cero.
5. La calculadora debe indicar si el objetivo es alcanzable con el porcentaje pendiente y bajo el máximo de nota 7,0.
6. La asistencia mínima es opcional por asignatura; si no existe, no interviene en el resultado de aprobación.
7. Un gasto planificado no altera el saldo realizado hasta confirmarse.
8. Completar o cancelar un objetivo no elimina sus registros históricos.
9. Las tareas vencidas siguen consultables hasta que se completen o archiven explícitamente.
10. Completar una sesión de entrenamiento genera un registro histórico que no desaparece al editar la rutina.
11. Los recordatorios y registros diarios no deben crear entradas duplicadas al editar una respuesta.

## 6. Fuera del alcance de la primera versión

- Sincronización en la nube o cuentas de usuario.
- Servicios de inteligencia artificial.
- Aplicación Windows simultánea.
- Integración bancaria automática.
- Lector de manga.

## 7. Criterios de aceptación de la V0.1

- Se puede crear una asignatura con condiciones propias, agregar evaluaciones y notas, y ver el promedio y una estimación de nota objetivo.
- Se pueden registrar movimientos reales y planificados, presupuestos y objetivos de compra sin confundir el dinero planificado con el gastado.
- Se pueden crear tareas/eventos y consultar sus fechas junto a las evaluaciones y entrenamientos.
- Se puede programar una rutina, completar una sesión y consultar sesiones y mediciones anteriores.
- El panel resume información guardada en los módulos y permite hacer un registro diario por período.
- Los datos se conservan localmente tras cerrar la aplicación; las funciones centrales no dependen de Internet.

## 8. Decisiones pendientes antes de fijar todos los cálculos

- Regla exacta de redondeo de promedios y nota final, que puede variar por institución.
- Si una evaluación puede tener múltiples componentes o ponderaciones agrupadas (por ejemplo, controles que forman una categoría).
- Si las notas podrán guardarse con uno o dos decimales y cómo se redondeará la nota necesaria sugerida.
- Si el saldo financiero inicial será una sola billetera o varias cuentas/billeteras.
- Formato y ubicación elegidos para respaldo y restauración.
