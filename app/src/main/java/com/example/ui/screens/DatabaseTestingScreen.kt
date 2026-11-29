package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.engine.SqlQueryResult
import com.example.engine.SqlTableSchema
import com.example.ui.components.EnvironmentNoticeBanner
import com.example.ui.components.QaSectionCard
import com.example.ui.components.QaStatusBadge
import com.example.ui.theme.MonoCodeStyle
import com.example.ui.theme.QaError
import com.example.ui.theme.QaPrimary
import com.example.ui.theme.QaSecondary
import com.example.ui.theme.QaSuccess

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DatabaseTestingScreen(
    schemas: List<SqlTableSchema>,
    sqlResult: SqlQueryResult?,
    onExecuteSql: (sql: String, challengeId: String?) -> Unit,
    onResetDb: () -> Unit
) {
    var sqlText by remember { mutableStateOf("SELECT * FROM orders;") }
    var activeChallengeId by remember { mutableStateOf<String?>(null) }

    val quickQueries = listOf(
        Triple("View Users", "SELECT * FROM users;", null),
        Triple("Find Orphan Orders", "SELECT o.id, o.user_id, o.total FROM orders o LEFT JOIN users u ON o.user_id = u.id WHERE u.id IS NULL;", "weekly_sql_audit"),
        Triple("Duplicate Payments", "SELECT order_id, COUNT(*) AS payment_count FROM payments GROUP BY order_id HAVING COUNT(*) > 1;", "weekly_sql_audit"),
        Triple("Negative Transactions", "SELECT * FROM transactions WHERE amount <= 0;", "weekly_sql_audit"),
        Triple("Order/Payment Mismatch", "SELECT o.id AS order_id, o.status AS order_status, p.payment_status FROM orders o JOIN payments p ON o.id = p.order_id WHERE o.status = 'COMPLETED' AND p.payment_status = 'FAILED';", "weekly_sql_audit")
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { Spacer(modifier = Modifier.height(4.dp)) }

        item {
            QaSectionCard(
                title = "SQLite Database Testing Lab",
                subtitle = "Isolated training database (qa_training_sandbox.db) with seeded data anomalies",
                trailing = {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        EnvironmentNoticeBanner(isSimulated = false, label = "REAL SQLITE")
                    }
                }
            ) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    quickQueries.forEach { (label, query, chId) ->
                        FilterChip(
                            selected = sqlText == query,
                            onClick = {
                                sqlText = query
                                activeChallengeId = chId
                            },
                            label = { Text(label) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = sqlText,
                    onValueChange = {
                        sqlText = it
                        activeChallengeId = null
                    },
                    label = { Text("SQL Editor (SELECT, INSERT, UPDATE, DELETE, JOIN, GROUP BY)") },
                    textStyle = MonoCodeStyle,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sql_editor_input"),
                    minLines = 4
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { onExecuteSql(sqlText, activeChallengeId) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("execute_sql_button")
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Execute SQL")
                    }
                    OutlinedButton(onClick = onResetDb) {
                        Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Reset DB")
                    }
                }
            }
        }

        if (sqlResult != null) {
            item {
                QaSectionCard(
                    title = "Query Output",
                    subtitle = "${sqlResult.rows.size} row(s) · ${sqlResult.executionMs}ms",
                    trailing = {
                        QaStatusBadge(if (sqlResult.error == null) "OK" else "SQL ERROR", if (sqlResult.error == null) QaSuccess else QaError)
                    }
                ) {
                    if (sqlResult.error != null) {
                        Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.errorContainer) {
                            Text(
                                text = sqlResult.error,
                                style = MonoCodeStyle,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    } else if (sqlResult.columns.isEmpty()) {
                        Text("Query executed with 0 columns.", style = MaterialTheme.typography.bodyMedium)
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                        ) {
                            Row(modifier = Modifier.padding(vertical = 6.dp)) {
                                sqlResult.columns.forEach { col ->
                                    Text(
                                        text = col.uppercase(),
                                        style = MonoCodeStyle.copy(fontWeight = FontWeight.Bold),
                                        color = QaSecondary,
                                        modifier = Modifier.width(120.dp)
                                    )
                                }
                            }
                            HorizontalDivider()
                            sqlResult.rows.forEach { row ->
                                Row(modifier = Modifier.padding(vertical = 6.dp)) {
                                    row.forEach { cell ->
                                        Text(
                                            text = cell,
                                            style = MonoCodeStyle,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.width(120.dp)
                                        )
                                    }
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                            }
                        }
                    }
                }
            }
        }

        // Schema Viewer
        item {
            QaSectionCard(
                title = "Database Schema Viewer",
                subtitle = "Tap any table to preview its rows"
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    schemas.forEach { table ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(table.tableName, style = MonoCodeStyle.copy(fontWeight = FontWeight.Bold), color = QaPrimary)
                                    OutlinedButton(onClick = {
                                        val q = "SELECT * FROM ${table.tableName};"
                                        sqlText = q
                                        onExecuteSql(q, null)
                                    }) { Text("Browse") }
                                }
                                Text(
                                    text = table.columns.joinToString(" · ") { "${it.first}:${it.second}" },
                                    style = MonoCodeStyle,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }
}
