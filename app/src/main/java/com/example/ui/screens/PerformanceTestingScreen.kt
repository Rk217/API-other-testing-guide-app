package com.example.ui.screens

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.engine.PerformanceTestResult
import com.example.ui.components.EnvironmentNoticeBanner
import com.example.ui.components.LatencyLineChart
import com.example.ui.components.QaMetricCard
import com.example.ui.components.QaSectionCard
import com.example.ui.theme.QaError
import com.example.ui.theme.QaPrimary
import com.example.ui.theme.QaSecondary
import com.example.ui.theme.QaSuccess
import com.example.ui.theme.QaWarning
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PerformanceTestingScreen(
    result: PerformanceTestResult?,
    isRunning: Boolean,
    onRunTest: (virtualUsers: Int, requestsPerUser: Int, endpoint: String, isStressMode: Boolean) -> Unit
) {
    var virtualUsers by remember { mutableFloatStateOf(5f) }
    var requestsPerUser by remember { mutableFloatStateOf(6f) }
    var isStressMode by remember { mutableStateOf(false) }
    val endpoints = listOf("/api/users", "/api/products", "/api/delay?ms=40", "/api/orders")
    var selectedEndpoint by remember { mutableStateOf(endpoints.first()) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { Spacer(modifier = Modifier.height(4.dp)) }

        item {
            QaSectionCard(
                title = "Load & Stress Test Configurator",
                subtitle = "Executes real concurrent OkHttp requests against the Local Controlled Backend",
                trailing = { EnvironmentNoticeBanner(isSimulated = true, label = "LOCAL SANDBOX SERVER") }
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = !isStressMode, onClick = { isStressMode = false }, label = { Text("Load Test") })
                    FilterChip(selected = isStressMode, onClick = { isStressMode = true }, label = { Text("Stress Test") })
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text("Target Endpoint", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    endpoints.forEach { ep ->
                        FilterChip(selected = selectedEndpoint == ep, onClick = { selectedEndpoint = ep }, label = { Text(ep) })
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text("Virtual Users (VUs): ${virtualUsers.roundToInt()}", style = MaterialTheme.typography.labelLarge)
                Slider(value = virtualUsers, onValueChange = { virtualUsers = it }, valueRange = 1f..20f, steps = 18)

                Text("Requests per VU: ${requestsPerUser.roundToInt()} (Total: ${virtualUsers.roundToInt() * requestsPerUser.roundToInt()})", style = MaterialTheme.typography.labelLarge)
                Slider(value = requestsPerUser, onValueChange = { requestsPerUser = it }, valueRange = 2f..20f, steps = 17)

                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = { onRunTest(virtualUsers.roundToInt(), requestsPerUser.roundToInt(), selectedEndpoint, isStressMode) },
                    enabled = !isRunning,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("run_performance_test_button")
                ) {
                    if (isRunning) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Executing Concurrent VUs...")
                    } else {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Execute Performance Test")
                    }
                }
            }
        }

        if (result != null) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        QaMetricCard(
                            label = "Avg Latency",
                            value = "${String.format("%.1f", result.avgLatencyMs)} ms",
                            icon = Icons.Filled.Timer,
                            accentColor = QaPrimary,
                            subtext = "Min ${result.minLatencyMs}ms / Max ${result.maxLatencyMs}ms",
                            modifier = Modifier.weight(1f)
                        )
                        QaMetricCard(
                            label = "Throughput",
                            value = "${String.format("%.1f", result.throughputRps)}/s",
                            icon = Icons.Filled.Bolt,
                            accentColor = QaSuccess,
                            subtext = "${result.totalRequests} requests in ${result.durationMs}ms",
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        QaMetricCard(
                            label = "p95 Latency",
                            value = "${result.p95LatencyMs} ms",
                            icon = Icons.Filled.Speed,
                            accentColor = QaSecondary,
                            subtext = result.modeLabel,
                            modifier = Modifier.weight(1f)
                        )
                        QaMetricCard(
                            label = "Error Rate",
                            value = "${String.format("%.1f", result.errorPercent)}%",
                            icon = Icons.Filled.Warning,
                            accentColor = if (result.errorPercent > 0.0) QaError else QaWarning,
                            subtext = if (result.endpoint.contains("/orders")) "401 expected w/o auth" else "HTTP failures",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            item {
                QaSectionCard(
                    title = "Measured Request Latency Timeline (ms)",
                    subtitle = "Last ${result.latencySamplesMs.size} real loopback HTTP responses"
                ) {
                    LatencyLineChart(samplesMs = result.latencySamplesMs)
                }
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }
}
