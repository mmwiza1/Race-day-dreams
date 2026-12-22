package org.racedaydreams.coach

import java.sql.DriverManager
import org.racedaydreams.storage.SqlDatabase
import org.racedaydreams.storage.SqlValue

/** Real SQLite for coordinator tests; the storage module's tests have the same small adapter. */
internal class JdbcDatabase(url: String) : SqlDatabase {
    private val connection = DriverManager.getConnection(url)
    private var depth = 0

    private fun bind(statement: java.sql.PreparedStatement, arguments: List<SqlValue>) {
        arguments.forEachIndexed { i, value ->
            when (value) {
                SqlValue.Null -> statement.setObject(i + 1, null)
                is SqlValue.Integer -> statement.setLong(i + 1, value.value)
                is SqlValue.Real -> statement.setDouble(i + 1, value.value)
                is SqlValue.Text -> statement.setString(i + 1, value.value)
                is SqlValue.Blob -> statement.setBytes(i + 1, value.value.toByteArray())
            }
        }
    }

    override fun execute(sql: String, arguments: List<SqlValue>) {
        connection.prepareStatement(sql).use {
            bind(it, arguments)
            it.executeUpdate()
        }
    }

    override fun query(sql: String, arguments: List<SqlValue>): List<List<SqlValue>> =
        connection.prepareStatement(sql).use { statement ->
            bind(statement, arguments)
            statement.executeQuery().use { cursor ->
                buildList {
                    while (cursor.next()) add(
                        (1..cursor.metaData.columnCount).map { column ->
                            when (val value = cursor.getObject(column)) {
                                null -> SqlValue.Null
                                is Int -> SqlValue.Integer(value.toLong())
                                is Long -> SqlValue.Integer(value)
                                is Double -> SqlValue.Real(value)
                                is String -> SqlValue.Text(value)
                                is ByteArray -> SqlValue.Blob(value.toList())
                                else -> error("Unexpected SQLite value")
                            }
                        }
                    )
                }
            }
        }

    override fun <T> transaction(block: () -> T): T {
        val level = depth++
        execute(if (level == 0) "BEGIN IMMEDIATE" else "SAVEPOINT nested_$level")
        try {
            val result = block()
            execute(if (level == 0) "COMMIT" else "RELEASE nested_$level")
            return result
        } catch (error: Throwable) {
            if (level == 0) execute("ROLLBACK")
            else {
                execute("ROLLBACK TO nested_$level")
                execute("RELEASE nested_$level")
            }
            throw error
        } finally {
            depth--
        }
    }

    override fun close() = connection.close()
}
