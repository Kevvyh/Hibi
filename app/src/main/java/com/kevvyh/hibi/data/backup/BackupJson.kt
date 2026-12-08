package com.kevvyh.hibi.data.backup

import com.kevvyh.hibi.data.backup.BackupFormat.Snapshot
import com.kevvyh.hibi.data.backup.BackupFormat.TableData
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

class BackupFormatException(message: String) : Exception(message)

/** Convierte un [Snapshot] a/desde JSON legible. Solo tipos simples: nulo, entero, decimal y texto. */
object BackupJson {
    fun encode(snapshot: Snapshot): String {
        val tables = JSONObject()
        for (table in snapshot.tables) {
            val rows = JSONArray()
            table.rows.forEach { row ->
                val json = JSONArray()
                row.forEach { value ->
                    when (value) {
                        null -> json.put(JSONObject.NULL)
                        is Double -> json.put(if (value.isFinite()) value else 0.0) // JSON no admite NaN/Infinity
                        else -> json.put(value)
                    }
                }
                rows.put(json)
            }
            tables.put(table.name, JSONObject().put("columns", JSONArray(table.columns)).put("rows", rows))
        }
        return JSONObject()
            .put("format", BackupFormat.FORMAT_ID)
            .put("formatVersion", BackupFormat.FORMAT_VERSION)
            .put("schemaVersion", snapshot.schemaVersion)
            .put("appVersion", snapshot.appVersion)
            .put("exportedAtMillis", snapshot.exportedAtMillis)
            .put("tables", tables)
            .toString(1)
    }

    fun decode(text: String): Snapshot {
        try {
            val root = JSONObject(text)
            if (root.optString("format") != BackupFormat.FORMAT_ID) throw BackupFormatException("El archivo no es un respaldo de Hibi.")
            if (root.optInt("formatVersion", -1) != BackupFormat.FORMAT_VERSION) throw BackupFormatException("Formato de respaldo no compatible.")
            val tablesJson = root.getJSONObject("tables")
            val tables = tablesJson.keys().asSequence().map { name ->
                val table = tablesJson.getJSONObject(name)
                val columns = table.getJSONArray("columns").let { a -> List(a.length()) { a.getString(it) } }
                val rowsJson = table.getJSONArray("rows")
                val rows = List(rowsJson.length()) { r ->
                    val row = rowsJson.getJSONArray(r)
                    List(row.length()) { c -> normalize(row.get(c)) }
                }
                TableData(name, columns, rows)
            }.toList()
            return Snapshot(root.getInt("schemaVersion"), root.optString("appVersion"), root.optLong("exportedAtMillis"), tables)
        } catch (e: JSONException) {
            throw BackupFormatException("El archivo está dañado o no es JSON válido.")
        }
    }

    /** Valores no reconocidos pasan tal cual y los rechaza [BackupFormat.validate]. */
    private fun normalize(value: Any?): Any? = when (value) {
        JSONObject.NULL, null -> null
        is Int -> value.toLong()
        is Long -> value
        is Float -> value.toDouble()
        is Double -> value
        is String -> value
        else -> value
    }
}
