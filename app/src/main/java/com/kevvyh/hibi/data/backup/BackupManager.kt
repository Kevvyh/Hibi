package com.kevvyh.hibi.data.backup

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.net.Uri
import androidx.sqlite.db.SupportSQLiteDatabase
import com.kevvyh.hibi.data.HibiDatabase
import com.kevvyh.hibi.data.backup.BackupFormat.Snapshot
import com.kevvyh.hibi.data.backup.BackupFormat.TableData
import com.kevvyh.hibi.data.organization.ReminderRescheduler
import com.kevvyh.hibi.data.settings.HibiSettings
import com.kevvyh.hibi.notifications.Notifications
import com.kevvyh.hibi.security.DatabaseBootstrap
import com.kevvyh.hibi.security.DatabaseKeyManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import net.zetetic.database.sqlcipher.SQLiteDatabase
import java.io.File

sealed class BackupOutcome {
    data class Success(val message: String) : BackupOutcome()
    data class Failure(val message: String) : BackupOutcome()
}

/**
 * Respaldo y restauración en dos formatos:
 *  - JSON legible (sin cifrar: quien tenga el archivo lee todo; la app lo advierte).
 *  - Copia de la base (.hibidb) cifrada con una contraseña que elige la persona; sirve en otro teléfono.
 * Toda restauración valida primero y escribe dentro de UNA transacción: si falla, no cambia nada.
 */
class BackupManager(private val context: Context, private val database: HibiDatabase) {
    private val settings = HibiSettings.get(context)

    suspend fun exportJson(target: Uri): BackupOutcome = guarded("No se pudo exportar el respaldo") {
        val snapshot = readSnapshot { sql -> database.openHelper.readableDatabase.query(sql) }
        val bytes = BackupJson.encode(snapshot).toByteArray(Charsets.UTF_8)
        write(target, bytes)
        settings.markBackup(System.currentTimeMillis())
        BackupOutcome.Success("Respaldo JSON exportado (${snapshot.rowCount} registros).")
    }

    suspend fun importJson(source: Uri): BackupOutcome = guarded("No se pudo importar el respaldo") {
        val bytes = read(source, MAX_JSON_BYTES)
        val snapshot = BackupJson.decode(String(bytes, Charsets.UTF_8))
        apply(snapshot)
    }

    suspend fun exportEncrypted(target: Uri, password: String): BackupOutcome = guarded("No se pudo crear la copia protegida") {
        if (password.length < MIN_PASSWORD) return@guarded BackupOutcome.Failure("La contraseña debe tener al menos $MIN_PASSWORD caracteres.")
        val tmp = File(context.cacheDir, "export-${System.nanoTime()}.hibidb")
        try {
            // Se lee la base viva con una segunda conexión SQLCipher y se vuelca (sqlcipher_export) a un
            // archivo nuevo cifrado con la contraseña de la persona.
            val live = SQLiteDatabase.openOrCreateDatabase(
                context.getDatabasePath(HibiDatabase.DB_NAME),
                DatabaseKeyManager.passphrase(context, context.getDatabasePath(HibiDatabase.DB_NAME)), null, null
            )
            try {
                val version = live.version
                live.rawExecSQL("ATTACH DATABASE '${DatabaseBootstrap.sqlLiteral(tmp.absolutePath)}' AS backup KEY '${DatabaseBootstrap.sqlLiteral(password)}'")
                live.rawExecSQL("SELECT sqlcipher_export('backup')")
                live.rawExecSQL("PRAGMA backup.user_version = $version")
                live.rawExecSQL("DETACH DATABASE backup")
            } finally {
                live.close()
            }
            write(target, tmp.readBytes())
        } finally {
            DatabaseBootstrap.secureDelete(tmp)
        }
        settings.markBackup(System.currentTimeMillis())
        BackupOutcome.Success("Copia protegida creada. Guarda la contraseña: sin ella no se puede abrir.")
    }

    suspend fun restoreEncrypted(source: Uri, password: String): BackupOutcome = guarded("No se pudo restaurar la copia") {
        val tmp = File(context.cacheDir, "restore-${System.nanoTime()}.hibidb")
        try {
            tmp.writeBytes(read(source, MAX_DB_BYTES))
            val snapshot = try {
                val backup = SQLiteDatabase.openOrCreateDatabase(tmp, password, null, null)
                try {
                    // Primera lectura: con contraseña incorrecta falla aquí ("file is not a database").
                    val version = backup.version
                    readSnapshot { sql -> backup.rawQuery(sql, emptyArray<String>()) }.copy(schemaVersion = version)
                } finally {
                    backup.close()
                }
            } catch (e: RuntimeException) {
                return@guarded BackupOutcome.Failure("Contraseña incorrecta o archivo dañado.")
            }
            apply(snapshot)
        } finally {
            DatabaseBootstrap.secureDelete(tmp)
        }
    }

    // ---- núcleo ---------------------------------------------------------------------------------

    private suspend fun apply(snapshot: Snapshot): BackupOutcome {
        val db = database.openHelper.writableDatabase
        val schema = currentSchema(db)
        val problems = BackupFormat.validate(snapshot, db.version, schema)
        if (problems.isNotEmpty()) return BackupOutcome.Failure(problems.joinToString("\n"))

        db.beginTransaction()
        try {
            BackupFormat.deleteOrder(schema.keys.toList()).forEach { db.execSQL("DELETE FROM `$it`") }
            for (table in BackupFormat.insertOrder(snapshot.tables)) {
                for (row in table.rows) {
                    val values = ContentValues()
                    table.columns.forEachIndexed { i, column ->
                        when (val v = row[i]) {
                            null -> values.putNull(column)
                            is Long -> values.put(column, v)
                            is Double -> values.put(column, v)
                            is String -> values.put(column, v)
                        }
                    }
                    // Nombres de tabla/columna verificados contra la base real en validate(); valores enlazados.
                    check(db.insert(table.name, android.database.sqlite.SQLiteDatabase.CONFLICT_ABORT, values) != -1L) { "No se pudo insertar en ${table.name}" }
                }
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        database.invalidationTracker.refreshVersionsAsync()
        // Las alarmas del respaldo anterior ya no corresponden: se reprograman desde los datos restaurados.
        Notifications.ensureChannels(context)
        ReminderRescheduler.rescheduleAll(context)
        return BackupOutcome.Success("Restauración completa (${snapshot.rowCount} registros).")
    }

    private fun currentSchema(db: SupportSQLiteDatabase): Map<String, List<String>> =
        tableNames { sql -> db.query(sql) }.associateWith { name ->
            db.query("SELECT * FROM `$name` LIMIT 0").use { it.columnNames.toList() }
        }

    private fun tableNames(query: (String) -> Cursor): List<String> =
        query("SELECT name FROM sqlite_master WHERE type = 'table' AND name NOT LIKE 'sqlite_%' AND name NOT LIKE 'android_%' AND name <> 'room_master_table' ORDER BY name")
            .use { c -> buildList { while (c.moveToNext()) add(c.getString(0)) } }

    private fun readSnapshot(query: (String) -> Cursor): Snapshot {
        val tables = tableNames(query).map { name ->
            query("SELECT * FROM `$name`").use { c ->
                val columns = c.columnNames.toList()
                val rows = buildList {
                    while (c.moveToNext()) {
                        add(columns.indices.map { i ->
                            when (c.getType(i)) {
                                Cursor.FIELD_TYPE_NULL -> null
                                Cursor.FIELD_TYPE_INTEGER -> c.getLong(i)
                                Cursor.FIELD_TYPE_FLOAT -> c.getDouble(i)
                                Cursor.FIELD_TYPE_STRING -> c.getString(i)
                                else -> throw IllegalStateException("Tipo no soportado en $name.${columns[i]}")
                            }
                        })
                    }
                }
                TableData(name, columns, rows)
            }
        }
        return Snapshot(
            schemaVersion = database.openHelper.readableDatabase.version,
            appVersion = runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull().orEmpty(),
            exportedAtMillis = System.currentTimeMillis(),
            tables = tables
        )
    }

    private fun write(target: Uri, bytes: ByteArray) {
        // "wt" trunca: sin esto un archivo existente más largo dejaría basura al final.
        val out = context.contentResolver.openOutputStream(target, "wt") ?: error("No se pudo abrir el destino")
        out.use { it.write(bytes) }
    }

    private fun read(source: Uri, maxBytes: Int): ByteArray {
        val input = context.contentResolver.openInputStream(source) ?: error("No se pudo abrir el archivo")
        input.use {
            val buffer = java.io.ByteArrayOutputStream()
            val chunk = ByteArray(16 * 1024)
            while (true) {
                val n = it.read(chunk)
                if (n < 0) break
                buffer.write(chunk, 0, n)
                if (buffer.size() > maxBytes) throw BackupFormatException("El archivo es demasiado grande para ser un respaldo de Hibi.")
            }
            return buffer.toByteArray()
        }
    }

    private suspend fun guarded(failure: String, block: suspend () -> BackupOutcome): BackupOutcome =
        withContext(Dispatchers.IO) {
            try {
                block()
            } catch (e: BackupFormatException) {
                BackupOutcome.Failure(e.message ?: failure)
            } catch (e: Exception) {
                BackupOutcome.Failure("$failure. Tus datos no se modificaron.")
            }
        }

    companion object {
        const val MIN_PASSWORD = 10
        private const val MAX_JSON_BYTES = 64 * 1024 * 1024
        private const val MAX_DB_BYTES = 256 * 1024 * 1024
    }
}
