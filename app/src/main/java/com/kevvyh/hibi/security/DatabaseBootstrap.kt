package com.kevvyh.hibi.security

import android.content.Context
import com.kevvyh.hibi.data.HibiDatabase
import net.zetetic.database.sqlcipher.SQLiteDatabase
import java.io.File
import java.io.RandomAccessFile

/**
 * Convierte la base SQLite sin cifrar de versiones anteriores (0.1.x) a SQLCipher la primera vez que se
 * abre la app. Orden pensado para no perder datos:
 *  1. exporta a un archivo nuevo cifrado (la base original no se toca);
 *  2. abre el archivo nuevo y comprueba versión y tablas;
 *  3. recién entonces intercambia los archivos y destruye la copia sin cifrar.
 * Si algo falla antes del paso 3, la base original sigue intacta y se reintenta en el próximo inicio.
 */
object DatabaseBootstrap {
    private val SQLITE_MAGIC = "SQLite format 3\u0000".toByteArray(Charsets.US_ASCII)
    private val SIDE_SUFFIXES = listOf("-wal", "-shm", "-journal")

    fun isPlainSqlite(file: File): Boolean {
        if (!file.exists() || file.length() < SQLITE_MAGIC.size) return false
        return file.inputStream().use { input ->
            val header = ByteArray(SQLITE_MAGIC.size)
            input.read(header) == header.size && header.contentEquals(SQLITE_MAGIC)
        }
    }

    fun prepare(context: Context, passphrase: String) {
        val db = context.getDatabasePath(HibiDatabase.DB_NAME)
        val old = File(db.parentFile, db.name + ".plain-old")
        // Recuperación: la app se cerró justo entre los dos renombrados.
        if (!db.exists() && old.exists()) old.renameTo(db)
        // Limpieza: una migración anterior terminó pero quedó la copia sin cifrar.
        if (old.exists() && db.exists() && !isPlainSqlite(db)) secureDelete(old)
        if (isPlainSqlite(db)) migrate(db, passphrase)
    }

    private fun migrate(db: File, passphrase: String) {
        val dir = requireNotNull(db.parentFile)
        val tmp = File(dir, db.name + ".enc-tmp")
        val old = File(dir, db.name + ".plain-old")
        removeWithSidecars(tmp)
        try {
            val version: Int
            val plain = SQLiteDatabase.openOrCreateDatabase(db, "", null, null)
            try {
                version = plain.version
                plain.rawExecSQL("ATTACH DATABASE '${sqlLiteral(tmp.absolutePath)}' AS encrypted KEY '${sqlLiteral(passphrase)}'")
                plain.rawExecSQL("SELECT sqlcipher_export('encrypted')")
                plain.rawExecSQL("PRAGMA encrypted.user_version = $version")
                plain.rawExecSQL("DETACH DATABASE encrypted")
            } finally {
                plain.close()
            }
            verify(tmp, passphrase, version, db)

            // Intercambio. Si se interrumpe entre las dos líneas, prepare() lo recupera.
            old.delete()
            check(db.renameTo(old)) { "No se pudo apartar la base original" }
            check(tmp.renameTo(db)) { "No se pudo activar la base cifrada" }
            SIDE_SUFFIXES.forEach { File(dir, db.name + it).delete() }
            SIDE_SUFFIXES.forEach { File(dir, old.name + it).delete() }
            secureDelete(old)
        } catch (e: Exception) {
            removeWithSidecars(tmp)
            throw DatabaseUnavailableException(
                "No se pudo cifrar la base de datos. Tus datos siguen intactos; reintenta o libera espacio de almacenamiento.",
                keyLost = false, cause = e
            )
        }
    }

    private fun verify(encrypted: File, passphrase: String, expectedVersion: Int, original: File) {
        val opened = SQLiteDatabase.openOrCreateDatabase(encrypted, passphrase, null, null)
        try {
            check(opened.version == expectedVersion) { "La versión de la base cifrada no coincide" }
            val tables = opened.compileStatement("SELECT count(*) FROM sqlite_master WHERE type = 'table'").simpleQueryForLong()
            check(tables > 0) { "La base cifrada quedó vacía" }
        } finally {
            opened.close()
        }
        check(original.exists()) { "Desapareció la base original" }
    }

    /** Borra la base y sus archivos auxiliares (para "Borrar todos los datos" y pérdida de clave). */
    fun deleteDatabaseFiles(context: Context) {
        val db = context.getDatabasePath(HibiDatabase.DB_NAME)
        removeWithSidecars(db)
        removeWithSidecars(File(db.parentFile, db.name + ".plain-old"))
        removeWithSidecars(File(db.parentFile, db.name + ".enc-tmp"))
    }

    private fun removeWithSidecars(file: File) {
        SIDE_SUFFIXES.forEach { File(file.parentFile, file.name + it).let(::secureDelete) }
        secureDelete(file)
    }

    /** Sobrescribe con ceros antes de borrar. En memoria flash es "mejor esfuerzo", no una garantía. */
    fun secureDelete(file: File) {
        if (!file.exists()) return
        runCatching {
            RandomAccessFile(file, "rws").use { raf ->
                val zeros = ByteArray(8192)
                var left = raf.length()
                raf.seek(0)
                while (left > 0) {
                    val n = minOf(left, zeros.size.toLong()).toInt()
                    raf.write(zeros, 0, n)
                    left -= n
                }
            }
        }
        file.delete()
    }

    fun sqlLiteral(value: String): String = value.replace("'", "''")
}
