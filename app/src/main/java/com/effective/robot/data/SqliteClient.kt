package com.effective.robot.data

import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class SqliteClient(private val context: Context) {
    suspend fun execute(dbName: String, sql: String): DbQueryResponse {
        return withContext(Dispatchers.IO) {
            val db = context.openOrCreateDatabase(dbName, Context.MODE_PRIVATE, null)
            try {
                val trimmed = sql.trim()
                if (trimmed.isBlank()) {
                    return@withContext DbQueryResponse(error = "SQL is empty.")
                }
                val lower = trimmed.lowercase()
                return@withContext if (returnsRows(lower)) {
                    val cursor = db.rawQuery(trimmed, null)
                    cursor.use { buildResponseFromCursor(it) }
                } else {
                    db.execSQL(trimmed)
                    val rowCount = runCatching {
                        db.compileStatement("SELECT changes()").simpleQueryForLong().toInt()
                    }.getOrDefault(0)
                    DbQueryResponse(rowCount = rowCount)
                }
            } catch (e: Exception) {
                DbQueryResponse(error = e.message ?: "Unknown error")
            } finally {
                db.close()
            }
        }
    }

    private fun returnsRows(sql: String): Boolean {
        return sql.startsWith("select") ||
            sql.startsWith("pragma") ||
            sql.startsWith("with") ||
            sql.startsWith("explain")
    }

    private fun buildResponseFromCursor(cursor: Cursor): DbQueryResponse {
        val columns = cursor.columnNames.toList()
        val rows = mutableListOf<Map<String, String>>()
        while (cursor.moveToNext()) {
            val row = LinkedHashMap<String, String>()
            for (i in columns.indices) {
                val value = when (cursor.getType(i)) {
                    Cursor.FIELD_TYPE_NULL -> ""
                    Cursor.FIELD_TYPE_INTEGER -> cursor.getLong(i).toString()
                    Cursor.FIELD_TYPE_FLOAT -> cursor.getDouble(i).toString()
                    Cursor.FIELD_TYPE_BLOB -> "<blob>"
                    else -> cursor.getString(i) ?: ""
                }
                row[columns[i]] = value
            }
            rows.add(row)
        }
        return DbQueryResponse(
            columns = columns,
            rows = rows,
            rowCount = rows.size
        )
    }
}
