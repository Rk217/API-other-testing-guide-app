package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.QaCurriculumCatalog
import com.example.ui.components.EnvironmentNoticeBanner
import com.example.ui.components.MonoCodeBlock
import com.example.ui.components.QaSectionCard
import com.example.ui.components.QaStatusBadge
import com.example.ui.theme.QaError
import com.example.ui.theme.QaPrimary
import com.example.ui.theme.QaSecondary
import com.example.ui.theme.QaSuccess
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun CicdTestingScreen(
    onPipelineComplete: (passed: Boolean) -> Unit
) {
    var selectedStepIndex by remember { mutableIntStateOf(0) }
    var simulateFailure by remember { mutableStateOf(false) }
    var pipelineLogs by remember { mutableStateOf<List<Pair<String, Boolean>>>(emptyList()) }
    var isRunning by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    val steps = QaCurriculumCatalog.cicdYamlSteps

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { Spacer(modifier = Modifier.height(4.dp)) }

        item {
            QaSectionCard(
                title = "CI/CD Quality Pipeline Simulator",
                subtitle = "Git workflows, GitHub Actions YAML, automated test stages & artifact reporting",
                trailing = { EnvironmentNoticeBanner(isSimulated = true, label = "LOCAL RUNNER SIM") }
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = !simulateFailure, onClick = { simulateFailure = false }, label = { Text("Clean PR Build") })
                    FilterChip(selected = simulateFailure, onClick = { simulateFailure = true }, label = { Text("Inject Test Regression") })
                }
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = {
                        if (isRunning) return@Button
                        isRunning = true
                        pipelineLogs = emptyList()
                        scope.launch {
                            val stages = listOf(
                                "Stage 1: Git Checkout & Node 20 Setup" to true,
                                "Stage 2: Static Lint & Typecheck Gate" to true,
                                "Stage 3: API Contract & Unit Tests" to !simulateFailure,
                                "Stage 4: Upload JUnit & Playwright Artifacts (if: always())" to true
                            )
                            for ((label, ok) in stages) {
                                delay(280)
                                pipelineLogs = pipelineLogs + (label to ok)
                                if (!ok) {
                                    delay(220)
                                    pipelineLogs = pipelineLogs + ("Stage 4: Upload Failure Trace & Report (if: always())" to true)
                                    break
                                }
                            }
                            isRunning = false
                            onPipelineComplete(!simulateFailure)
                        }
                    },
                    enabled = !isRunning,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("run_cicd_pipeline_button")
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isRunning) "Running Pipeline..." else "Trigger GitHub Actions Pipeline")
                }

                if (pipelineLogs.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    pipelineLogs.forEach { (stage, passed) ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(vertical = 4.dp)
                        ) {
                            Icon(
                                imageVector = if (passed) Icons.Filled.CheckCircle else Icons.Filled.Close,
                                contentDescription = null,
                                tint = if (passed) QaSuccess else QaError,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stage, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }

        item {
            QaSectionCard(
                title = "Annotated GitHub Actions Workflow",
                subtitle = "Tap any stage below to inspect the YAML & QA rationale"
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    steps.forEachIndexed { idx, step ->
                        val active = idx == selectedStepIndex
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedStepIndex = idx },
                            shape = RoundedCornerShape(10.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh
                            ),
                            border = BorderStroke(1.dp, if (active) QaPrimary else MaterialTheme.colorScheme.outline)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("${idx + 1}. ${step.stepName}", style = MaterialTheme.typography.labelLarge)
                                    QaStatusBadge("YAML", QaSecondary)
                                }
                                if (active) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    MonoCodeBlock(code = step.yamlSnippet)
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(step.explanation, style = MaterialTheme.typography.bodySmall)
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
