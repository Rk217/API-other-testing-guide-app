package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import com.example.data.model.BugReportRecord
import com.example.data.model.TestCaseRecord
import com.example.engine.AdvancedQaToolsEngine
import com.example.engine.AdvancedQaToolsEngine.BoundaryFieldType
import com.example.ui.components.MonoCodeBlock
import com.example.ui.components.QaMetricCard
import com.example.ui.components.QaSectionCard
import com.example.ui.components.QaStatusBadge
import com.example.ui.theme.MonoCodeStyle
import com.example.ui.theme.QaError
import com.example.ui.theme.QaPrimary
import com.example.ui.theme.QaSecondary
import com.example.ui.theme.QaSuccess
import com.example.ui.theme.QaWarning
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdvancedQaLabScreen(
    testCases: List<TestCaseRecord>,
    bugs: List<BugReportRecord>,
    latestApiResponseBody: String?,
    onNotify: (String) -> Unit
) {
    var activeTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("BVA & Security", "Schema Diff", "Pairwise", "Quality Gate")

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { Spacer(modifier = Modifier.height(4.dp)) }

        item {
            TabRow(selectedTabIndex = activeTab) {
                tabs.forEachIndexed { idx, label ->
                    Tab(
                        selected = activeTab == idx,
                        onClick = { activeTab = idx },
                        text = { Text(label, maxLines = 1) }
                    )
                }
            }
        }

        when (activeTab) {
            0 -> item { BvaAndSecurityTab(onNotify = onNotify) }
            1 -> item { SchemaDiffTab(latestApiResponseBody = latestApiResponseBody) }
            2 -> item { PairwiseMatrixTab() }
            else -> item { ReleaseQualityGateTab(testCases = testCases, bugs = bugs) }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BvaAndSecurityTab(onNotify: (String) -> Unit) {
    var fieldType by remember { mutableStateOf(BoundaryFieldType.NUMERIC_RANGE) }
    var minText by remember { mutableStateOf("1") }
    var maxText by remember { mutableStateOf("99") }
    val clipboard = LocalClipboardManager.current

    val minVal = minText.toIntOrNull() ?: 1
    val maxVal = maxText.toIntOrNull() ?: 99
    val generated = remember(fieldType, minVal, maxVal) {
        AdvancedQaToolsEngine.generateBoundaryAndEdgeCases(fieldType, minVal, maxVal)
    }

    QaSectionCard(
        title = "Boundary Value & OWASP Test Data Generator",
        subtitle = "Generate deterministic boundary (min-1, min, max, max+1) and security probe inputs"
    ) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            BoundaryFieldType.entries.forEach { t ->
                FilterChip(
                    selected = fieldType == t,
                    onClick = { fieldType = t },
                    label = { Text(t.label) }
                )
            }
        }
        if (fieldType == BoundaryFieldType.NUMERIC_RANGE) {
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = minText,
                    onValueChange = { minText = it.filter { ch -> ch.isDigit() || ch == '-' } },
                    label = { Text("Min Allowed") },
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
                OutlinedTextField(
                    value = maxText,
                    onValueChange = { maxText = it.filter { ch -> ch.isDigit() || ch == '-' } },
                    label = { Text("Max Allowed") },
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            generated.forEach { item ->
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                QaStatusBadge(item.category, if (item.category.contains("Injection") || item.category.contains("XSS")) QaError else QaSecondary)
                                Text(item.label, style = MaterialTheme.typography.labelLarge)
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Payload: ${if (item.value.isEmpty()) "<empty string>" else item.value}",
                                style = MonoCodeStyle,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Expected: ${item.expectedBehavior}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = {
                                clipboard.setText(AnnotatedString(item.value))
                                onNotify("Copied test value to clipboard")
                            }
                        ) {
                            Icon(Icons.Filled.ContentCopy, contentDescription = "Copy test payload")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SchemaDiffTab(latestApiResponseBody: String?) {
    var expectedJson by remember {
        mutableStateOf(
            "{\n  \"id\": 1,\n  \"name\": \"Ada Lovelace\",\n  \"role\": \"Lead QA\",\n  \"active\": true\n}"
        )
    }
    var actualJson by remember {
        mutableStateOf(
            "{\n  \"id\": \"1\",\n  \"name\": \"Ada Lovelace\",\n  \"active\": true,\n  \"debugToken\": \"leak_123\"\n}"
        )
    }
    var diffResult by remember {
        mutableStateOf(AdvancedQaToolsEngine.diffJsonContract(expectedJson, actualJson))
    }

    QaSectionCard(
        title = "API JSON Contract & Schema Diff",
        subtitle = "Detect missing keys, silent type regressions, and undocumented fields",
        trailing = {
            if (!latestApiResponseBody.isNullOrBlank()) {
                OutlinedButton(
                    onClick = {
                        actualJson = latestApiResponseBody
                        diffResult = AdvancedQaToolsEngine.diffJsonContract(expectedJson, actualJson)
                    }
                ) {
                    Text("Load Last API Body")
                }
            }
        }
    ) {
        OutlinedTextField(
            value = expectedJson,
            onValueChange = { expectedJson = it },
            label = { Text("Expected JSON Contract") },
            textStyle = MonoCodeStyle,
            modifier = Modifier.fillMaxWidth(),
            minLines = 5
        )
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(
            value = actualJson,
            onValueChange = { actualJson = it },
            label = { Text("Actual API Response JSON") },
            textStyle = MonoCodeStyle,
            modifier = Modifier.fillMaxWidth(),
            minLines = 5
        )
        Spacer(modifier = Modifier.height(10.dp))
        Button(
            onClick = { diffResult = AdvancedQaToolsEngine.diffJsonContract(expectedJson, actualJson) },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("run_schema_diff_button")
        ) {
            Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Validate JSON Contract")
        }
        Spacer(modifier = Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            QaStatusBadge(
                text = if (diffResult.isMatch) "CONTRACT VALID" else "CONTRACT MISMATCH",
                color = if (diffResult.isMatch) QaSuccess else QaError
            )
            Text("${diffResult.checkedKeys} expected keys audited", style = MaterialTheme.typography.bodySmall)
        }
        Spacer(modifier = Modifier.height(8.dp))
        if (diffResult.findings.isEmpty()) {
            Text("All required keys and types match the contract.", style = MaterialTheme.typography.bodyMedium, color = QaSuccess)
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                diffResult.findings.forEach { finding ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (finding.severity == "ERROR") Icons.Filled.Close else Icons.Filled.Warning,
                            contentDescription = null,
                            tint = if (finding.severity == "ERROR") QaError else QaWarning,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("${finding.path}: ${finding.message}", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

@Composable
private fun PairwiseMatrixTab() {
    var factorA by remember { mutableStateOf("Chrome, Firefox, Safari") }
    var factorB by remember { mutableStateOf("LoggedIn, Guest, Admin") }
    var factorC by remember { mutableStateOf("WiFi, 4G, Offline") }

    val matrix = remember(factorA, factorB, factorC) {
        AdvancedQaToolsEngine.generatePairwiseMatrix(
            "Browser", factorA.split(",").map { it.trim() }.filter { it.isNotEmpty() },
            "Auth Role", factorB.split(",").map { it.trim() }.filter { it.isNotEmpty() },
            "Network", factorC.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        )
    }

    QaSectionCard(
        title = "Pairwise Combinatorial Test Matrix",
        subtitle = "Achieve 100% 2-way parameter coverage with fewer test cases than exhaustive Cartesian runs"
    ) {
        OutlinedTextField(value = factorA, onValueChange = { factorA = it }, label = { Text("Browser values (comma-separated)") }, modifier = Modifier.fillMaxWidth())
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(value = factorB, onValueChange = { factorB = it }, label = { Text("Auth Role values (comma-separated)") }, modifier = Modifier.fillMaxWidth())
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(value = factorC, onValueChange = { factorC = it }, label = { Text("Network values (comma-separated)") }, modifier = Modifier.fillMaxWidth())
        Spacer(modifier = Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            QaStatusBadge("${matrix.rows.size} Pairwise Cases", QaSuccess)
            QaStatusBadge("vs ${matrix.fullCombinations} Full", QaSecondary)
            QaStatusBadge("${matrix.reductionPercent}% Reduced", QaPrimary)
        }
        Spacer(modifier = Modifier.height(10.dp))
        val tableText = buildString {
            appendLine("# | ${matrix.headers.joinToString(" | ")}")
            appendLine("--- | --- | --- | ---")
            matrix.rows.forEach { row ->
                appendLine("${row.index} | ${row.values.joinToString(" | ")}")
            }
        }.trimEnd()
        MonoCodeBlock(code = tableText)
    }
}

@Composable
private fun ReleaseQualityGateTab(
    testCases: List<TestCaseRecord>,
    bugs: List<BugReportRecord>
) {
    var minPassRate by remember { mutableFloatStateOf(85f) }
    var maxCritical by remember { mutableFloatStateOf(0f) }

    val report = remember(testCases, bugs, minPassRate, maxCritical) {
        AdvancedQaToolsEngine.evaluateQualityGate(
            testCases = testCases,
            bugs = bugs,
            minPassRatePercent = minPassRate.toDouble(),
            maxOpenCritical = maxCritical.roundToInt()
        )
    }
    val decisionColor = when (report.decision) {
        "GO" -> QaSuccess
        "CONDITIONAL" -> QaWarning
        else -> QaError
    }

    QaSectionCard(
        title = "Release Readiness Quality Gate",
        subtitle = "Evaluates your live Firestore test cases and bug reports against release thresholds",
        trailing = { QaStatusBadge(report.decision, decisionColor) }
    ) {
        Text("Minimum Required Pass Rate: ${minPassRate.roundToInt()}%", style = MaterialTheme.typography.labelLarge)
        Slider(value = minPassRate, onValueChange = { minPassRate = it }, valueRange = 50f..100f)

        Text("Max Allowed Open Critical Bugs: ${maxCritical.roundToInt()}", style = MaterialTheme.typography.labelLarge)
        Slider(value = maxCritical, onValueChange = { maxCritical = it }, valueRange = 0f..5f, steps = 4)

        Spacer(modifier = Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            QaMetricCard(
                label = "Suite Pass Rate",
                value = "${String.format("%.1f", report.passRatePercent)}%",
                icon = Icons.Filled.CheckCircle,
                accentColor = if (report.passRatePercent >= minPassRate) QaSuccess else QaError,
                subtext = "${testCases.size} total cases",
                modifier = Modifier.weight(1f)
            )
            QaMetricCard(
                label = "Open Critical",
                value = "${report.openCriticalBugs}",
                icon = Icons.Filled.Warning,
                accentColor = if (report.openCriticalBugs <= maxCritical.roundToInt()) QaSuccess else QaError,
                subtext = "${report.openHighBugs} open High bugs",
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Surface(shape = RoundedCornerShape(10.dp), color = decisionColor.copy(alpha = 0.14f)) {
            Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                Text("Gate Verdict: ${report.decision}", style = MaterialTheme.typography.titleSmall, color = decisionColor)
                Spacer(modifier = Modifier.height(4.dp))
                Text(report.summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                if (report.blockers.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    report.blockers.forEach { blocker ->
                        Text("• $blocker", style = MaterialTheme.typography.bodySmall, color = QaError)
                    }
                }
            }
        }
    }
}
