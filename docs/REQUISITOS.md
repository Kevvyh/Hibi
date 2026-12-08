# Hibi — Requisitos del producto

**Estado:** borrador para revisión  
**Versión objetivo:** primera versión funcional (V0.1)  
**Plataforma inicial:** Android  
**Idioma de interfaz inicial:** español

## 1. Propósito

Hibi reúne en un solo lugar la organización académica, las finanzas personales, las actividades diarias y el progreso físico. Busca ayudar a recordar compromisos y mantener un registro práctico, sin exigir formularios largos ni conexión a Internet.

## 2. Personas y contexto de uso

La primera persona usuaria administra su propio dinero, asiste a clases, entrena y quiere mejorar su constancia. La aplicación debe permitir registrar algo rápidamente y consultar un resumen general. El diseño acordado es oscuro, minimalista y con inspiración japonesa, pensado primero para Android.

## 3. Alcance funcional

La primera versión tendrá los cinco módulos siguientes. Cada módulo tendrá una capacidad básica y utilizable; las funciones avanzadas pueden crecer en versiones posteriores.

### Universidad

- **Vista de semestre:** cambiar de semestre desde una barra horizontal o crear uno con «+»; no permite nombres duplicados (sin distinguir mayúsculas/minúsculas). Permite borrar semestres vacíos. Para proteger notas y evaluaciones, no permite borrar un semestre con cursos asociados. Muestra el promedio ponderado en escala chilena 1,0–7,0 usando créditos cuando existan, estado y fecha de actualización. «Tus cursos» permite alternar entre cuadrícula y lista; cada curso muestra nombre, cantidad de evaluaciones, promedio/estado y créditos cuando estén configurados. Permite agregar cursos.
- **Detalle del curso:** mostrar nombre, acciones para editar o eliminar, promedio actual, créditos, porcentaje evaluado y barra de avance. Sus únicas pestañas internas son «Evaluaciones», «Escenarios» y «Escalas».
- **Condiciones por asignatura:** cada curso configura obligatoriamente su nota aprobatoria y nota de eximición; puede configurar asistencia mínima y porcentaje actual de asistencia manual. También configura precisión decimal y redondeo.
- **Evaluaciones:** solo evaluaciones directas, cada una con nombre, nota opcional, ponderación y fecha opcional. Permitir agregar, editar y eliminar; una nota nueva reemplaza la vigente. La edición puede convertir puntaje usando una escala asociada.
- **Examen:** componente separado de las evaluaciones directas, editable o eliminable, con ponderación y nota opcional entre 1,0 y 7,0. Se combina con el promedio previo usando promedio previo × (100% − ponderación del examen) + nota del examen × ponderación del examen.
- **Escenarios:** simular el promedio con evaluaciones pendientes y mostrar qué nota se necesita para aprobar o eximirse, indicando cuando el objetivo no es alcanzable.
- **Escalas de notas:** crear, asociar, editar y borrar escalas con puntaje total, nota mínima/máxima, nota aprobatoria, exigencia, incremento y fórmula. La fórmula inicial es «Estándar (Chile)»; también se ofrece una fórmula lineal. Permitir calcular/ver conversiones y consultar escalas guardadas.
- **Calculadora rápida:** filas dinámicas de nota y ponderación, botones «Nueva nota» y «Agregar examen», resumen de promedio y ponderación total, y acciones para guardar/fijar o limpiar.
- Las notas admiten el rango 1,0–7,0; evaluaciones pendientes no equivalen a cero ni participan del promedio. Los datos académicos se almacenan localmente.

### Finanzas

- Registrar ingresos y gastos realizados, además de gastos planificados.
- Permitir crear y administrar la cantidad de billeteras o cuentas que cada usuario necesite, además de categorías personalizadas e historial consultable. Los traspasos entre billeteras no cuentan como ingreso ni gasto.
- Definir presupuestos por categoría y período.
- Crear objetivos de ahorro o compra que permanezcan activos durante meses hasta completarse o cancelarse.
- Mostrar resúmenes y gráficos de ingresos y gastos.
- Un gasto planificado no reduce el saldo ni cuenta como gasto realizado hasta confirmarse.
- El avance de un objetivo no se sumará automáticamente al saldo disponible. Si se registran aportes, deberán quedar diferenciados de gastos para evitar duplicar el dinero.

### Organización

- Crear tareas y eventos con fecha, prioridad, estado y recordatorios opcionales. Permitir repeticiones semanales que continúan hasta que la persona las cambie o desactive.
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
- Cada aviso comienza con una respuesta Sí/No. Si responde Sí, la aplicación abre el breve flujo para registrar o justificar el gasto o actividad correspondiente y lo guarda en su módulo, vinculado al registro diario para no duplicarlo. Si responde No, conserva esa respuesta. Los horarios y avisos podrán activarse o desactivarse.
- El panel calculará sus datos desde los módulos; no mantendrá copias duplicadas de ellos.

## 4. Requisitos de calidad

- **Local-first:** funciones centrales disponibles sin Internet y datos almacenados en el dispositivo mediante SQLite/Room.
- **Persistencia:** los datos sobreviven al cierre y reinicio de la aplicación.
- **Integridad:** entradas validadas y operaciones de escritura diseñadas para evitar duplicados y pérdida de datos.
- **Privacidad:** no se enviarán datos a servicios remotos en la primera versión. La base local está cifrada (SQLCipher) y la app lo indica en Ajustes; el bloqueo de la app es opcional y los respaldos JSON se advierten como no cifrados.
- **Mantenibilidad:** separación entre interfaz, reglas de negocio y acceso a datos para facilitar futuras versiones, incluida una posible versión Windows.
- **Usabilidad:** registro frecuente en pocos pasos, diseño adaptable a distintos tamaños de pantalla y tema oscuro.
- **Respaldo:** implementado en Ajustes > Respaldo y datos: copia `.hibidb` protegida con contraseña (mínimo 10 caracteres) y exportación/importación JSON. Restaurar reemplaza todos los datos en una transacción y solo acepta respaldos de la misma versión de datos.

## 5. Reglas de negocio iniciales

1. Toda asignatura necesita sus propios parámetros de aprobación/eximición y su esquema de ponderaciones.
2. Una nota debe estar entre 1,0 y 7,0.
3. El redondeo y la precisión de notas se configuran por asignatura. Las ponderaciones de evaluaciones directas deben sumar como máximo 100%. El examen de aprobación tiene una ponderación independiente y combina su nota con el promedio previo: promedio previo × (100% − ponderación del examen) + nota del examen × ponderación del examen.
4. Una evaluación pendiente no equivale a cero y queda fuera del promedio hasta tener nota. El promedio ponderado se calcula con las notas disponibles y se redondea según la configuración de la asignatura.
5. La calculadora debe indicar si el objetivo es alcanzable con el porcentaje pendiente y bajo el máximo de nota 7,0.
6. La asistencia mínima y el porcentaje actual son opcionales por asignatura y se ingresan manualmente; no se registra asistencia clase por clase. Si no hay umbral configurado, la asistencia no interviene en el resultado de aprobación.
7. Un gasto planificado no altera el saldo realizado hasta confirmarse.
8. Completar o cancelar un objetivo no elimina sus registros históricos.
9. Las tareas vencidas siguen consultables hasta que se completen o archiven explícitamente.
10. Completar una sesión de entrenamiento genera un registro histórico que no desaparece al editar la rutina.
11. Los recordatorios y registros diarios no deben crear entradas duplicadas al editar una respuesta. La respuesta Sí debe enlazar al movimiento o actividad ya guardado en su módulo.
12. Las repeticiones semanales siguen activas hasta que el usuario las cambie o desactive; editar una rutina no altera las sesiones ya completadas.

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

## 8. Decisiones cerradas y aspectos configurables

- El redondeo y la precisión decimal se configuran por asignatura, para ajustarse a las condiciones de cada curso.
- El esquema académico usa evaluaciones directas y puede incluir un examen de aprobación con ponderación independiente. Una evaluación puede estar pendiente; cada evaluación conserva una única nota vigente y corregirla reemplaza la anterior. La nota final combina el promedio de evaluaciones normales con el examen según su porcentaje.
- Cada usuario puede crear tantas billeteras o cuentas como necesite.
- La asistencia, cuando se use, se registra como porcentaje manual por asignatura; no se marca cada clase.
- El registro diario comienza con una respuesta Sí/No. Un Sí abre un paso breve para registrar o justificar el gasto o actividad correspondiente en su módulo; un No conserva la respuesta.
- Tareas, eventos y rutinas podrán repetirse semanalmente sin fecha de término hasta que la persona cambie o desactive la repetición.
- **Cerrado:** respaldo en JSON y en copia protegida `.hibidb`; la persona elige la ubicación con el selector de archivos del sistema.



