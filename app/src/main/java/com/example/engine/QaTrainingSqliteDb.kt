package com.example.engine

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

data class SqlQueryResult(
    val columns: List<String>,
    val rows: List<List<String>>,
    val rowsAffected: Int = 0,
    val executionMs: Long = 0,
    val error: String? = null
)

data class SqlTableSchema(
    val tableName: String,
    val columns: List<Pair<String, String>> // name to type
)

/**
 * Isolated SQLite training sandbox database for the Database Testing module.
 * Seeded with realistic e-commerce & banking tables containing intentional QA data anomalies.
 */
class QaTrainingSqliteDb(context: Context) : SQLiteOpenHelper(
    context.applicationContext,
    DB_NAME,
    null,
    DB_VERSION
) {
    override fun onCreate(db: SQLiteDatabase) {
        seedDatabase(db)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        resetSandbox(db)
    }

    fun resetSandbox(db: SQLiteDatabase = writableDatabase) {
        db.execSQL("DROP TABLE IF EXISTS transactions")
        db.execSQL("DROP TABLE IF EXISTS payments")
        db.execSQL("DROP TABLE IF EXISTS orders")
        db.execSQL("DROP TABLE IF EXISTS products")
        db.execSQL("DROP TABLE IF EXISTS users")
        seedDatabase(db)
    }

    private fun seedDatabase(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE users (
                id INTEGER PRIMARY KEY,
                name TEXT NOT NULL,
                email TEXT NOT NULL,
                tier TEXT NOT NULL,
                balance REAL NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE products (
                id INTEGER PRIMARY KEY,
                sku TEXT NOT NULL,
                name TEXT NOT NULL,
                price REAL NOT NULL,
                stock INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE orders (
                id INTEGER PRIMARY KEY,
                user_id INTEGER NOT NULL,
                product_id INTEGER NOT NULL,
                qty INTEGER NOT NULL,
                total REAL NOT NULL,
                status TEXT NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE payments (
                id INTEGER PRIMARY KEY,
                order_id INTEGER NOT NULL,
                amount REAL NOT NULL,
                method TEXT NOT NULL,
                payment_status TEXT NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE transactions (
                id INTEGER PRIMARY KEY,
                user_id INTEGER NOT NULL,
                tx_type TEXT NOT NULL,
                amount REAL NOT NULL,
                reference TEXT NOT NULL
            )
            """.trimIndent()
        )

        db.execSQL("INSERT INTO users VALUES (1, 'Ada Lovelace', 'ada@qalab.dev', 'PRO', 1240.00)")
        db.execSQL("INSERT INTO users VALUES (2, 'Alan Turing', 'alan@qalab.dev', 'STANDARD', 430.50)")
        db.execSQL("INSERT INTO users VALUES (3, 'Grace Hopper', 'grace@qalab.dev', 'PRO', 890.00)")

        db.execSQL("INSERT INTO products VALUES (101, 'KB-01', 'Mechanical QA Keyboard', 129.00, 24)")
        db.execSQL("INSERT INTO products VALUES (102, 'LA-02', 'USB-C Logic Analyzer', 89.50, 12)")
        db.execSQL("INSERT INTO products VALUES (103, 'MN-03', '4K Test Monitor', 349.00, 0)")

        // Intentional anomalies:
        // 1) Order 1003 references missing user_id = 99 (orphan record)
        // 2) Order 1004 has status COMPLETED while payment is FAILED
        db.execSQL("INSERT INTO orders VALUES (1001, 1, 101, 1, 129.00, 'COMPLETED')")
        db.execSQL("INSERT INTO orders VALUES (1002, 2, 102, 2, 179.00, 'COMPLETED')")
        db.execSQL("INSERT INTO orders VALUES (1003, 99, 101, 1, 129.00, 'PENDING')")
        db.execSQL("INSERT INTO orders VALUES (1004, 3, 103, 1, 349.00, 'COMPLETED')")

        // Intentional anomaly: Order 1002 has duplicate payments!
        db.execSQL("INSERT INTO payments VALUES (201, 1001, 129.00, 'CARD', 'PAID')")
        db.execSQL("INSERT INTO payments VALUES (202, 1002, 179.00, 'CARD', 'PAID')")
        db.execSQL("INSERT INTO payments VALUES (203, 1002, 179.00, 'CARD', 'PAID')")
        db.execSQL("INSERT INTO payments VALUES (204, 1004, 349.00, 'WIRE', 'FAILED')")

        // Intentional anomaly: Transaction 5003 has negative debit amount (-150.00)
        db.execSQL("INSERT INTO transactions VALUES (5001, 1, 'PURCHASE', 129.00, 'TX-9001')")
        db.execSQL("INSERT INTO transactions VALUES (5002, 2, 'PURCHASE', 179.00, 'TX-9002')")
        db.execSQL("INSERT INTO transactions VALUES (5003, 3, 'TRANSFER', -150.00, 'TX-9003')")
    }

    fun getSchemas(): List<SqlTableSchema> {
        val db = readableDatabase
        val tables = listOf("users", "products", "orders", "payments", "transactions")
        return tables.map { table ->
            val cols = mutableListOf<Pair<String, String>>()
            db.rawQuery("PRAGMA table_info($table)", null).use { cursor ->
                val nameIdx = cursor.getColumnIndex("name")
                val typeIdx = cursor.getColumnIndex("type")
                while (cursor.moveToNext()) {
                    cols.add(cursor.getString(nameIdx) to cursor.getString(typeIdx))
                }
            }
            SqlTableSchema(table, cols)
        }
    }

    fun executeQuery(rawSql: String): SqlQueryResult {
        val trimmed = rawSql.trim().trimEnd(';')
        if (trimmed.isEmpty()) {
            return SqlQueryResult(emptyList(), emptyList(), error = "SQL query cannot be empty")
        }
        val forbidden = listOf("ATTACH", "DETACH", "DROP DATABASE", "VACUUM")
        val upper = trimmed.uppercase()
        if (forbidden.any { upper.contains(it) }) {
            return SqlQueryResult(emptyList(), emptyList(), error = "Statement blocked by isolated sandbox policy")
        }

        val startNs = System.nanoTime()
        return try {
            val db = writableDatabase
            val isRead = upper.startsWith("SELECT") || upper.startsWith("PRAGMA") || upper.startsWith("WITH") || upper.startsWith("EXPLAIN")
            if (isRead) {
                db.rawQuery(trimmed, null).use { cursor ->
                    val cols = cursor.columnNames.toList()
                    val rows = mutableListOf<List<String>>()
                    var count = 0
                    while (cursor.moveToNext() && count < 200) {
                        val row = cols.indices.map { idx ->
                            when (cursor.getType(idx)) {
                                android.database.Cursor.FIELD_TYPE_NULL -> "NULL"
                                android.database.Cursor.FIELD_TYPE_INTEGER -> cursor.getLong(idx).toString()
                                android.database.Cursor.FIELD_TYPE_FLOAT -> cursor.getDouble(idx).toString()
                                else -> cursor.getString(idx).orEmpty()
                            }
                        }
                        rows.add(row)
                        count++
                    }
                    val ms = ((System.nanoTime() - startNs) / 1_000_000L).coerceAtLeast(1L)
                    SqlQueryResult(cols, rows, executionMs = ms)
                }
            } else {
                db.execSQL(trimmed)
                val changes = db.compileStatement("SELECT changes()").simpleQueryForLong().toInt()
                val ms = ((System.nanoTime() - startNs) / 1_000_000L).coerceAtLeast(1L)
                SqlQueryResult(
                    columns = listOf("status", "rows_affected"),
                    rows = listOf(listOf("OK", changes.toString())),
                    rowsAffected = changes,
                    executionMs = ms
                )
            }
        } catch (e: Exception) {
            val ms = ((System.nanoTime() - startNs) / 1_000_000L).coerceAtLeast(1L)
            SqlQueryResult(emptyList(), emptyList(), executionMs = ms, error = e.message ?: "SQL syntax error")
        }
    }

    companion object {
        private const val DB_NAME = "qa_training_sandbox.db"
        private const val DB_VERSION = 1
    }
}
