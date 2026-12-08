package com.kevvyh.hibi.data.backup

/**
 * Modelo y validación del respaldo, sin dependencias de Android para poder probarlo en la JVM.
 * La validación corre ANTES de tocar la base: un respaldo inválido nunca modifica datos.
 */
object BackupFormat {
    const val FORMAT_ID = "hibi-backup"
    const val FORMAT_VERSION = 1
    const val MAX_ROWS = 1_000_000

    data class TableData(val name: String, val columns: List<String>, val rows: List<List<Any?>>)

    data class Snapshot(
        val schemaVersion: Int,
        val appVersion: String,
        val exportedAtMillis: Long,
        val tables: List<TableData>
    ) {
        val rowCount: Int get() = tables.sumOf { it.rows.size }
    }

    private val IDENTIFIER = Regex("[A-Za-z_][A-Za-z0-9_]*")
    private const val CHILD_TABLE = "task_occurrences" // única clave foránea: depende de "tasks"

    /** Inserción: primero las tablas padre. */
    fun insertOrder(tables: List<TableData>): List<TableData> = tables.sortedBy { if (it.name == CHILD_TABLE) 1 else 0 }

    /** Borrado: primero la tabla hija. */
    fun deleteOrder(names: List<String>): List<String> = names.sortedBy { if (it == CHILD_TABLE) 0 else 1 }

    /**
     * @param knownSchema tabla -> columnas, leído de la base real (nunca del archivo).
     * @return lista de problemas; vacía si el respaldo se puede restaurar.
     */
    fun validate(snapshot: Snapshot, expectedSchemaVersion: Int, knownSchema: Map<String, List<String>>): List<String> {
        val problems = mutableListOf<String>()
        if (snapshot.schemaVersion != expectedSchemaVersion) {
            problems += "El respaldo es de la versión de datos ${snapshot.schemaVersion} y esta app usa la $expectedSchemaVersion. Restáuralo con la versión de Hibi que lo creó."
            return problems
        }
        if (snapshot.rowCount > MAX_ROWS) problems += "El respaldo tiene demasiados registros (${snapshot.rowCount})."

        val names = snapshot.tables.map { it.name }
        names.groupBy { it }.filter { it.value.size > 1 }.keys.forEach { problems += "Tabla repetida: $it" }
        names.filterNot { it in knownSchema }.forEach { problems += "Tabla desconocida: $it" }
        knownSchema.keys.filterNot { it in names }.forEach { problems += "Falta la tabla: $it" }

        for (table in snapshot.tables) {
            val known = knownSchema[table.name] ?: continue
            if (!IDENTIFIER.matches(table.name)) { problems += "Nombre de tabla inválido: ${table.name}"; continue }
            if (table.columns.any { !IDENTIFIER.matches(it) }) { problems += "Columna inválida en ${table.name}"; continue }
            if (table.columns.toSet() != known.toSet() || table.columns.size != table.columns.toSet().size) {
                problems += "Las columnas de ${table.name} no coinciden con las de la app."
                continue
            }
            val badRow = table.rows.indexOfFirst { row -> row.size != table.columns.size || row.any { !isAllowedValue(it) } }
            if (badRow >= 0) problems += "Fila ${badRow + 1} de ${table.name} tiene un valor no válido."
        }
        return problems.take(6)
    }

    private fun isAllowedValue(value: Any?): Boolean = when (value) {
        null, is Long, is String -> true
        is Double -> value.isFinite()
        else -> false
    }
}
