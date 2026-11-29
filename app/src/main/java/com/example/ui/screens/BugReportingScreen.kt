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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import com.example.data.model.BugPriority
import com.example.data.model.BugReportRecord
import com.example.data.model.BugSeverity
import com.example.data.model.BugStatus
import com.example.engine.BugEvaluationFeedback
import com.example.ui.components.QaSectionCard
import com.example.ui.components.QaStatusBadge
import com.example.ui.components.statusColorFor
import com.example.ui.theme.QaPrimary
import com.example.ui.theme.QaSuccess
import com.example.ui.theme.QaWarning
import com.example.ui.viewmodel.BugDraftPrefill

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BugReportingScreen(
    bugs: List<BugReportRecord>,
    prefill: BugDraftPrefill?,
    lastEval: BugEvaluationFeedback?,
    onClearPrefill: () -> Unit,
    onSubmitBug: (
        existingId: String,
        title: String,
        description: String,
        steps: String,
        expected: String,
        actual: String,
        environment: String,
        severity: BugSeverity,
        priority: BugPriority,
        status: BugStatus,
        linkedTestCaseId: String,
        attachmentNote: String
    ) -> Unit,
    onUpdateStatus: (BugReportRecord, BugStatus) -> Unit,
    onDeleteBug: (String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var steps by remember { mutableStateOf("1. Open target screen\n2. Enter test input\n3. Trigger action") }
    var expected by remember { mutableStateOf("") }
    var actual by remember { mutableStateOf("") }
    var environment by remember { mutableStateOf("QA Lab Android 15 · Simulator v1.0") }
    var severity by remember { mutableStateOf(BugSeverity.HIGH) }
    var priority by remember { mutableStateOf(BugPriority.P1) }
    var status by remember { mutableStateOf(BugStatus.NEW) }
    var linkedTcId by remember { mutableStateOf("") }
    var attachmentNote by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf<BugStatus?>(null) }

    LaunchedEffect(prefill) {
        if (prefill != null) {
            title = prefill.title
            description = prefill.description
            steps = prefill.steps
            expected = prefill.expected
            actual = prefill.actual
            linkedTcId = prefill.linkedTestCaseId
        }
    }

    val filteredBugs = if (statusFilter == null) bugs else bugs.filter { it.status == statusFilter!!.name }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { Spacer(modifier = Modifier.height(4.dp)) }

        if (lastEval != null) {
            item {
                QaSectionCard(
                    title = "Bug Report Quality Evaluation: ${lastEval.score}/100",
                    subtitle = lastEval.verdict,
                    trailing = {
                        QaStatusBadge(
                            "${lastEval.score}%",
                            if (lastEval.score >= 80) QaSuccess else QaWarning
                        )
                    }
                ) {
                    if (lastEval.suggestions.isEmpty()) {
                        Text(
                            "Excellent! Every reproduction, environment, and severity/priority field meets Jira triage standards.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = QaSuccess
                        )
                    } else {
                        lastEval.suggestions.forEach { tip ->
                            Text("• $tip", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        item {
            QaSectionCard(
                title = "Create Jira Bug Report",
                subtitle = if (linkedTcId.isNotBlank()) "Linked to Test Case: $linkedTcId" else "Completeness & clarity automatically graded for XP",
                trailing = {
                    if (prefill != null) {
                        OutlinedButton(onClick = {
                            onClearPrefill()
                            title = ""
                            description = ""
                            expected = ""
                            actual = ""
                            linkedTcId = ""
                        }) { Text("Clear Draft") }
                    }
                }
            ) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Bug Title *") }, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Description *") }, modifier = Modifier.fillMaxWidth(), minLines = 2)
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(value = steps, onValueChange = { steps = it }, label = { Text("Steps to Reproduce *") }, modifier = Modifier.fillMaxWidth(), minLines = 3)
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(value = expected, onValueChange = { expected = it }, label = { Text("Expected Result *") }, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(value = actual, onValueChange = { actual = it }, label = { Text("Actual Result *") }, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(value = environment, onValueChange = { environment = it }, label = { Text("Environment *") }, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(value = attachmentNote, onValueChange = { attachmentNote = it }, label = { Text("Screenshot / Log Attachment Note") }, modifier = Modifier.fillMaxWidth())

                Spacer(modifier = Modifier.height(10.dp))
                Text("Severity", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BugSeverity.entries.forEach { s ->
                        FilterChip(selected = severity == s, onClick = { severity = s }, label = { Text(s.name) })
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text("Priority", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BugPriority.entries.forEach { p ->
                        FilterChip(selected = priority == p, onClick = { priority = p }, label = { Text(p.name) })
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = {
                        if (title.trim().length >= 3 && description.isNotBlank() && steps.isNotBlank() && expected.isNotBlank() && actual.isNotBlank()) {
                            onSubmitBug("", title, description, steps, expected, actual, environment, severity, priority, status, linkedTcId, attachmentNote)
                            title = ""
                            description = ""
                            expected = ""
                            actual = ""
                            linkedTcId = ""
                            attachmentNote = ""
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("submit_bug_report_button")
                ) {
                    Icon(Icons.Filled.BugReport, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Submit Bug Report")
                }
            }
        }

        // Bug Status Filter
        item {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(selected = statusFilter == null, onClick = { statusFilter = null }, label = { Text("All (${bugs.size})") })
                BugStatus.entries.forEach { st ->
                    FilterChip(selected = statusFilter == st, onClick = { statusFilter = st }, label = { Text(st.label) })
                }
            }
        }

        if (filteredBugs.isEmpty()) {
            item {
                QaSectionCard(title = "No Bug Reports Found") {
                    Text(
                        "Inspect an intentional defect in Manual Testing or SQL anomalies in Database Testing, then file a detailed Jira report above.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(filteredBugs, key = { it.id }) { bug ->
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(bug.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                            IconButton(onClick = { onDeleteBug(bug.id) }) {
                                Icon(Icons.Filled.Delete, contentDescription = "Delete bug", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            QaStatusBadge(BugStatus.safeParse(bug.status).label, statusColorFor(bug.status))
                            QaStatusBadge(bug.severity, statusColorFor(bug.severity))
                            QaStatusBadge(bug.priority, statusColorFor(bug.priority))
                            QaStatusBadge("Score ${bug.qualityScore}%", QaPrimary)
                        }
                        Text(bug.description, style = MaterialTheme.typography.bodyMedium)
                        Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("Expected: ${bug.expectedResult}", style = MaterialTheme.typography.bodySmall, color = QaSuccess)
                                Text("Actual: ${bug.actualResult}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                                Text("Env: ${bug.environment}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Text("Transition Workflow Status:", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            BugStatus.entries.forEach { target ->
                                FilterChip(
                                    selected = bug.status == target.name,
                                    onClick = { onUpdateStatus(bug, target) },
                                    label = { Text(target.label) }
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
