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
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.AutomationFramework
import com.example.data.model.SavedAutomationScript
import com.example.engine.AdvancedQaToolsEngine
import com.example.engine.AutomationExecutionReport
import com.example.engine.AutomationRunnerEngine
import com.example.ui.components.EnvironmentNoticeBanner
import com.example.ui.components.MonoCodeBlock
import com.example.ui.components.QaSectionCard
import com.example.ui.components.QaStatusBadge
import com.example.ui.components.statusColorFor
import com.example.ui.theme.MonoCodeStyle
import com.example.ui.theme.QaError
import com.example.ui.theme.QaPrimary
import com.example.ui.theme.QaSecondary
import com.example.ui.theme.QaSuccess

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AutomationTestingScreen(
    engine: AutomationRunnerEngine,
    initialFramework: AutomationFramework,
    onFrameworkChange: (AutomationFramework) -> Unit,
    savedScripts: List<SavedAutomationScript>,
    report: AutomationExecutionReport?,
    onRunScript: (title: String, framework: AutomationFramework, code: String, saveToCloud: Boolean) -> Unit
) {
    var framework by remember { mutableStateOf(initialFramework) }
    var title by remember { mutableStateOf("${initialFramework.label} Login Suite") }
    var code by remember { mutableStateOf(engine.defaultTemplate(initialFramework)) }
    var locatorQuery by remember { mutableStateOf("#login-button") }
    val matchedNodes = remember(locatorQuery) { engine.inspectSelector(locatorQuery) }

    LaunchedEffect(initialFramework) {
        if (framework != initialFramework) {
            framework = initialFramework
            val preset = engine.presetsFor(initialFramework).first()
            title = preset.title
            code = preset.code
        }
    }

    val presets = remember(framework) { engine.presetsFor(framework) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { Spacer(modifier = Modifier.height(4.dp)) }

        item {
            QaSectionCard(
                title = "Automation & Selenium Studio",
                subtitle = "Mobile sandbox runner evaluates Playwright, Selenium WebDriver & Cypress step-by-step",
                trailing = { EnvironmentNoticeBanner(isSimulated = true, label = "SANDBOX SIMULATION") }
            ) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AutomationFramework.entries.forEach { fw ->
                        FilterChip(
                            selected = framework == fw,
                            onClick = {
                                framework = fw
                                onFrameworkChange(fw)
                                val first = engine.presetsFor(fw).first()
                                title = first.title
                                code = first.code
                            },
                            label = { Text(fw.label) },
                            modifier = Modifier.testTag("framework_chip_${fw.name.lowercase()}")
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Training Scenarios (${framework.label})",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    presets.forEach { preset ->
                        FilterChip(
                            selected = title == preset.title && code == preset.code,
                            onClick = {
                                title = preset.title
                                code = preset.code
                            },
                            label = { Text(preset.title) }
                        )
                    }
                }
                if (framework == AutomationFramework.SELENIUM) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = "Selenium WebDriver Quick Reference",
                                style = MaterialTheme.typography.labelLarge,
                                color = QaSecondary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Locators: By.id(\"username\"), By.cssSelector(\"#login-button\"), By.xpath(\"//button[@data-testid='add-to-cart']\") · Waits: WebDriverWait(...) · Assertions: assertTrue(driver.getCurrentUrl().contains(\"dashboard\"))",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Test Script Title") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it },
                    label = { Text("${framework.label} Script") },
                    textStyle = MonoCodeStyle,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("automation_code_editor"),
                    minLines = 8
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { onRunScript(title, framework, code, true) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("run_automation_button")
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Run & Save Script")
                    }
                    OutlinedButton(
                        onClick = {
                            code = engine.defaultTemplate(framework).replace("#login-button", "#broken-btn").replace("By.id(\"login-button\")", "By.id(\"broken-btn\")")
                        }
                    ) {
                        Text("Debug Broken Test")
                    }
                }
            }
        }

        if (report != null) {
            item {
                QaSectionCard(
                    title = "Execution Report (${report.framework.label})",
                    subtitle = "Final URL: ${report.finalUrl} · ${report.durationMs}ms",
                    trailing = {
                        QaStatusBadge(if (report.passed) "PASSED" else "FAILED", if (report.passed) QaSuccess else QaError)
                    }
                ) {
                    report.logs.forEach { step ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (step.passed) Icons.Filled.CheckCircle else Icons.Filled.Close,
                                contentDescription = null,
                                tint = if (step.passed) QaSuccess else QaError,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text("${step.stepNumber}. ${step.command}", style = MonoCodeStyle)
                                Text(step.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                        Text(
                            text = "Diagnostic Hint: ${report.hint}",
                            style = MaterialTheme.typography.bodySmall,
                            color = QaSecondary,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }
        }

        // Locator & XPath / CSS Playground
        item {
            QaSectionCard(
                title = "CSS, XPath & TestID Locator Inspector",
                subtitle = "Test selectors against the simulated AUT DOM nodes"
            ) {
                OutlinedTextField(
                    value = locatorQuery,
                    onValueChange = { locatorQuery = it },
                    label = { Text("Enter CSS selector or XPath (e.g. #username, //button[@id='login-button'])") },
                    textStyle = MonoCodeStyle,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                val resilience = remember(locatorQuery) { AdvancedQaToolsEngine.scoreLocatorResilience(locatorQuery) }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = if (matchedNodes.isEmpty()) "0 DOM matches" else "Matched ${matchedNodes.size} node: ${matchedNodes.joinToString { it.label }}",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (matchedNodes.isEmpty()) QaError else QaSuccess,
                        modifier = Modifier.weight(1f)
                    )
                    QaStatusBadge(
                        text = "Resilience ${resilience.score}/100 · ${resilience.rating}",
                        color = if (resilience.score >= 85) QaSuccess else if (resilience.score >= 60) QaSecondary else QaError
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = resilience.advice,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                engine.simulatedDomNodes.forEach { node ->
                    Text(
                        text = "<${node.tag}> css=${node.cssSelector} | xpath=${node.xpath}",
                        style = MonoCodeStyle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 2.dp)
                    )
                }
            }
        }

        // Local Execution Agent Architecture
        item {
            QaSectionCard(
                title = "Local Playwright Execution Agent Architecture",
                subtitle = "How real Chromium headless execution pairs with QA Lab"
            ) {
                MonoCodeBlock(
                    code = """
[Android QA Lab Client] --(WebSocket/HTTP)--> [Local Node.js Runner Agent]
                                                    |--> npx playwright test --reporter=json
                                                    |--> Headless Chromium / WebDriver
                                                    '--> Streams JUnit/Trace logs back to QA Lab
                    """.trimIndent()
                )
            }
        }

        if (savedScripts.isNotEmpty()) {
            item {
                QaSectionCard(title = "Saved Scripts (${savedScripts.size})") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        savedScripts.forEach { s ->
                            Card(
                                shape = RoundedCornerShape(10.dp),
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
                                        Text(s.title, style = MaterialTheme.typography.labelLarge)
                                        Text(s.framework, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        QaStatusBadge(s.lastStatus, statusColorFor(s.lastStatus))
                                        OutlinedButton(onClick = {
                                            framework = AutomationFramework.safeParse(s.framework)
                                            title = s.title
                                            code = s.code
                                        }) { Text("Load") }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }
}
