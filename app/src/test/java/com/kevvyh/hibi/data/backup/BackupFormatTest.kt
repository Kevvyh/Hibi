package com.kevvyh.hibi.data.backup

import com.kevvyh.hibi.data.backup.BackupFormat.Snapshot
import com.kevvyh.hibi.data.backup.BackupFormat.TableData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupFormatTest {
    private val schema = mapOf(
        "tasks" to listOf("id", "title", "weight"),
        "task_occurrences" to listOf("taskId", "completed")
    )

    private fun snapshot(
        version: Int = 15,
        tasksColumns: List<String> = listOf("id", "title", "weight"),
        taskRows: List<List<Any?>> = listOf(listOf("a", "Estudiar", 1.5)),
        extra: List<TableData> = emptyList()
    ) = Snapshot(
        schemaVersion = version, appVersion = "0.2.0", exportedAtMillis = 1L,
        tables = listOf(
            TableData("tasks", tasksColumns, taskRows),
            TableData("task_occurrences", listOf("taskId", "completed"), listOf(listOf("a", 1L)))
        ) + extra
    )

    @Test fun validSnapshotHasNoProblems() {
        assertTrue(BackupFormat.validate(snapshot(), 15, schema).isEmpty())
    }

    @Test fun rejectsOtherSchemaVersion() {
        val problems = BackupFormat.validate(snapshot(version = 14), 15, schema)
        assertEquals(1, problems.size)
        assertTrue(problems[0].contains("14"))
    }

    @Test fun rejectsUnknownAndMissingTables() {
        val unknown = BackupFormat.validate(snapshot(extra = listOf(TableData("evil", listOf("x"), emptyList()))), 15, schema)
        assertTrue(unknown.any { it.contains("evil") })
        val missing = Snapshot(15, "0.2.0", 1L, listOf(TableData("tasks", listOf("id", "title", "weight"), emptyList())))
        assertTrue(BackupFormat.validate(missing, 15, schema).any { it.contains("task_occurrences") })
    }

    @Test fun rejectsColumnMismatchAndInjectionAttempts() {
        assertTrue(BackupFormat.validate(snapshot(tasksColumns = listOf("id", "title")), 15, schema).isNotEmpty())
        val injected = snapshot(tasksColumns = listOf("id", "title", "weight) VALUES (1); DROP TABLE tasks;--"))
        assertTrue(BackupFormat.validate(injected, 15, schema).isNotEmpty())
    }

    @Test fun rejectsBadValuesAndRowWidth() {
        assertTrue(BackupFormat.validate(snapshot(taskRows = listOf(listOf("a", "t", Double.NaN))), 15, schema).isNotEmpty())
        assertTrue(BackupFormat.validate(snapshot(taskRows = listOf(listOf("a", "t", Double.POSITIVE_INFINITY))), 15, schema).isNotEmpty())
        assertTrue(BackupFormat.validate(snapshot(taskRows = listOf(listOf("a", "t"))), 15, schema).isNotEmpty())
        assertTrue(BackupFormat.validate(snapshot(taskRows = listOf(listOf("a", "t", listOf(1)))), 15, schema).isNotEmpty())
    }

    @Test fun acceptsNullsAndIntegers() {
        assertTrue(BackupFormat.validate(snapshot(taskRows = listOf(listOf("a", null, 3L))), 15, schema).isEmpty())
    }

    @Test fun restoreOrderRespectsForeignKey() {
        val tables = snapshot().tables
        assertEquals("tasks", BackupFormat.insertOrder(tables.reversed()).first().name)
        assertEquals("task_occurrences", BackupFormat.deleteOrder(listOf("tasks", "task_occurrences")).first())
    }
}
