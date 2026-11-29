package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.data.model.PracticalProjectSpec
import com.example.data.model.QaCurriculumCatalog
import com.example.data.model.UserProgressProfile
import com.example.ui.components.QaSectionCard
import com.example.ui.components.QaStatusBadge
import com.example.ui.theme.QaPrimary
import com.example.ui.theme.QaSecondary
import com.example.ui.theme.QaSuccess
import com.example.ui.theme.QaWarning

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PracticalProjectsScreen(
    profile: UserProgressProfile,
    onCompleteProject: (projectId: String, title: String, xp: Long) -> Unit,
    onOpenToolRoute: (String) -> Unit
) {
    var selectedProject by remember { mutableStateOf<PracticalProjectSpec?>(null) }
    var checkedDefects by remember { mutableStateOf(setOf<Int>()) }
    var selectedAnswer by remember { mutableIntStateOf(-1) }
    var evalError by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { Spacer(modifier = Modifier.height(4.dp)) }

        if (selectedProject != null) {
            val proj = selectedProject!!
            val isCompleted = proj.id in profile.completedProjectIds
            item {
                QaSectionCard(
                    title = proj.title,
                    subtitle = "${proj.domain} · ${proj.difficulty} · +${proj.xpReward} XP",
                    trailing = {
                        OutlinedButton(onClick = {
                            selectedProject = null
                            checkedDefects = emptySet()
                            selectedAnswer = -1
                            evalError = null
                        }) { Text("All Projects") }
                    }
                ) {
                    Text(proj.overview, style = MaterialTheme.typography.bodyMedium)
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("Requirements", style = MaterialTheme.typography.titleMedium, color = QaSecondary)
                    proj.requirements.forEach { req ->
                        Text("• $req", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(vertical = 2.dp))
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("Test Scenarios", style = MaterialTheme.typography.titleMedium, color = QaPrimary)
                    proj.testScenarios.forEachIndexed { idx, sc ->
                        Text("${idx + 1}. $sc", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(vertical = 2.dp))
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("Hidden Defects Verification Checklist", style = MaterialTheme.typography.titleMedium, color = QaWarning)
                    proj.hiddenDefects.forEachIndexed { idx, defect ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    checkedDefects = if (idx in checkedDefects) checkedDefects - idx else checkedDefects + idx
                                }
                        ) {
                            Checkbox(
                                checked = idx in checkedDefects || isCompleted,
                                onCheckedChange = {
                                    checkedDefects = if (it) checkedDefects + idx else checkedDefects - idx
                                }
                            )
                            Text(defect, style = MaterialTheme.typography.bodySmall)
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text("Open Project Tooling:", style = MaterialTheme.typography.labelMedium)
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        proj.recommendedTools.forEach { toolName ->
                            val route = when (toolName) {
                                "Manual Testing" -> "manual"
                                "API Testing" -> "api"
                                "Database Testing" -> "database"
                                "Bug Reporting" -> "bugs"
                                "Automation Testing" -> "automation"
                                "Performance Testing" -> "performance"
                                "CI/CD Testing" -> "cicd"
                                else -> "test_mgmt"
                            }
                            OutlinedButton(onClick = { onOpenToolRoute(route) }) { Text(toolName) }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Text("Final Capstone Assessment", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(proj.assessmentQuestion, style = MaterialTheme.typography.bodyMedium)
                    proj.assessmentOptions.forEachIndexed { idx, opt ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selectedAnswer = idx
                                    evalError = null
                                },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = selectedAnswer == idx, onClick = {
                                selectedAnswer = idx
                                evalError = null
                            })
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(opt, style = MaterialTheme.typography.bodySmall)
                        }
                    }

                    if (evalError != null) {
                        Text(evalError!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = {
                            if (isCompleted) {
                                evalError = "Capstone already completed!"
                            } else if (checkedDefects.size < proj.hiddenDefects.size) {
                                evalError = "Verify all ${proj.hiddenDefects.size} hidden defects in the checklist first."
                            } else if (selectedAnswer != proj.assessmentCorrectIndex) {
                                evalError = "Select the correct final assessment answer to complete the project."
                            } else {
                                onCompleteProject(proj.id, proj.title, proj.xpReward.toLong())
                                selectedProject = null
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (isCompleted) "Capstone Completed ✓" else "Complete Project & Claim +${proj.xpReward} XP")
                    }
                }
            }
        } else {
            items(QaCurriculumCatalog.practicalProjects, key = { it.id }) { proj ->
                val done = proj.id in profile.completedProjectIds
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            selectedProject = proj
                            checkedDefects = emptySet()
                            selectedAnswer = -1
                            evalError = null
                        },
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(proj.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                            QaStatusBadge(if (done) "COMPLETED" else "+${proj.xpReward} XP", if (done) QaSuccess else QaPrimary)
                        }
                        Text(proj.overview, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            proj.recommendedTools.forEach { QaStatusBadge(it, QaSecondary) }
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }
}
