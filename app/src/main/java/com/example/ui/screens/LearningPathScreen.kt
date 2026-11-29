package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.AutomationFramework
import com.example.data.model.QaCurriculumCatalog
import com.example.data.model.QaLesson
import com.example.data.model.QaTestingTypeGuide
import com.example.data.model.UserProgressProfile
import com.example.ui.components.QaSectionCard
import com.example.ui.components.QaStatusBadge
import com.example.ui.theme.QaPrimary
import com.example.ui.theme.QaSecondary
import com.example.ui.theme.QaSuccess
import com.example.ui.theme.QaWarning

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LearningPathScreen(
    profile: UserProgressProfile,
    onCompleteLesson: (lessonId: String, title: String, xp: Long) -> Unit,
    onLaunchLab: (route: String) -> Unit,
    onOpenAutomation: (AutomationFramework) -> Unit
) {
    var activeLesson by remember { mutableStateOf<QaLesson?>(null) }
    var activeGuide by remember { mutableStateOf<QaTestingTypeGuide?>(null) }
    var checkedSteps by remember { mutableStateOf(setOf<Int>()) }
    var selectedOption by remember { mutableIntStateOf(-1) }
    var checkError by remember { mutableStateOf<String?>(null) }
    var levelFilter by remember { mutableStateOf("All") }

    BackHandler(enabled = activeLesson != null || activeGuide != null) {
        activeLesson = null
        activeGuide = null
        checkedSteps = emptySet()
        selectedOption = -1
        checkError = null
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { Spacer(modifier = Modifier.height(4.dp)) }

        if (activeGuide != null) {
            val guide = activeGuide!!
            item {
                QaSectionCard(
                    title = guide.name,
                    subtitle = "${guide.level} · Step-by-Step QA Playbook",
                    trailing = {
                        OutlinedButton(onClick = {
                            activeGuide = null
                            checkedSteps = emptySet()
                        }) {
                            Text("All Playbooks")
                        }
                    }
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = "How This Testing Process Works",
                                style = MaterialTheme.typography.titleSmall,
                                color = QaSecondary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = guide.howItWorks,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "How To Do It — Step-by-Step (${checkedSteps.size}/${guide.stepByStepProcess.size} completed)",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        guide.stepByStepProcess.forEach { step ->
                            val isChecked = step.stepNumber in checkedSteps
                            Card(
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                                border = BorderStroke(1.dp, if (isChecked) QaSuccess else MaterialTheme.colorScheme.outline)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            checkedSteps = if (isChecked) checkedSteps - step.stepNumber else checkedSteps + step.stepNumber
                                        }
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Checkbox(
                                        checked = isChecked,
                                        onCheckedChange = {
                                            checkedSteps = if (isChecked) checkedSteps - step.stepNumber else checkedSteps + step.stepNumber
                                        }
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Step ${step.stepNumber}: ${step.phase}",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = if (isChecked) QaSuccess else MaterialTheme.colorScheme.onSurface
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = step.instruction,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "Pro Tip: ${step.proTip}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = QaSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = QaSuccess.copy(alpha = 0.14f)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                            Text("Exit Criteria", style = MaterialTheme.typography.labelLarge, color = QaSuccess)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(guide.exitCriteria, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = {
                            if (guide.openSelenium) {
                                onOpenAutomation(AutomationFramework.SELENIUM)
                            } else if (guide.targetRoute == "automation") {
                                onOpenAutomation(AutomationFramework.PLAYWRIGHT)
                            } else {
                                onLaunchLab(guide.targetRoute)
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("launch_guide_lab_button")
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Practice Now in ${guide.toolUsed}")
                    }
                }
            }
        } else if (activeLesson == null) {
            item {
                val filteredTypes = QaCurriculumCatalog.testingTypes.filter {
                    levelFilter == "All" || it.level.equals(levelFilter, ignoreCase = true)
                }
                QaSectionCard(
                    title = "Step-by-Step Testing Process Playbooks",
                    subtitle = "Explore how every testing process works, walk through step-by-step instructions, and launch its live lab"
                ) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("All", "Beginner", "Intermediate", "Advanced").forEach { lvl ->
                            FilterChip(
                                selected = levelFilter == lvl,
                                onClick = { levelFilter = lvl },
                                label = { Text(lvl) }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        filteredTypes.forEach { guide ->
                            Card(
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = guide.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        QaStatusBadge(
                                            text = guide.level.uppercase(),
                                            color = when (guide.level) {
                                                "Beginner" -> QaSuccess
                                                "Intermediate" -> QaSecondary
                                                else -> QaWarning
                                            }
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = guide.summary,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = "Example: ${guide.exampleScenario}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Button(
                                            onClick = {
                                                activeGuide = guide
                                                checkedSteps = emptySet()
                                            },
                                            modifier = Modifier.testTag("playbook_${guide.id}")
                                        ) {
                                            Text("Step-by-Step (${guide.stepByStepProcess.size} steps)")
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                if (guide.openSelenium) {
                                                    onOpenAutomation(AutomationFramework.SELENIUM)
                                                } else if (guide.targetRoute == "automation") {
                                                    onOpenAutomation(AutomationFramework.PLAYWRIGHT)
                                                } else {
                                                    onLaunchLab(guide.targetRoute)
                                                }
                                            }
                                        ) {
                                            Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Open ${guide.toolUsed}")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (activeLesson != null && activeGuide == null) {
            val lesson = activeLesson!!
            val alreadyDone = lesson.id in profile.completedLessonIds
            item {
                QaSectionCard(
                    title = lesson.title,
                    subtitle = "${lesson.durationMinutes} min · +${lesson.xpReward} XP",
                    trailing = {
                        OutlinedButton(onClick = {
                            activeLesson = null
                            selectedOption = -1
                            checkError = null
                        }) {
                            Text("All Modules")
                        }
                    }
                ) {
                    Text(
                        text = lesson.summary,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Key Engineering Takeaways",
                        style = MaterialTheme.typography.titleMedium,
                        color = QaSecondary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    lesson.keyPoints.forEach { pt ->
                        Text(
                            text = "• $pt",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 2.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = "Hands-on Lab Action",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = lesson.practicalTask,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "Knowledge Check",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = lesson.checkQuestion,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    lesson.checkOptions.forEachIndexed { idx, opt ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selectedOption = idx
                                    checkError = null
                                }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = selectedOption == idx,
                                onClick = {
                                    selectedOption = idx
                                    checkError = null
                                }
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(text = opt, style = MaterialTheme.typography.bodyMedium)
                        }
                    }

                    if (checkError != null) {
                        Text(
                            text = checkError!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(top = 6.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = {
                                if (alreadyDone) {
                                    onLaunchLab(lesson.targetRoute)
                                } else if (selectedOption == lesson.correctOptionIndex) {
                                    onCompleteLesson(lesson.id, lesson.title, lesson.xpReward.toLong())
                                    activeLesson = null
                                    selectedOption = -1
                                } else {
                                    checkError = "Not quite — review the key takeaways and select the best QA answer."
                                }
                            },
                            modifier = Modifier.testTag("verify_lesson_button")
                        ) {
                            Text(if (alreadyDone) "Completed ✓" else "Verify & Claim +${lesson.xpReward} XP")
                        }
                        OutlinedButton(onClick = { onLaunchLab(lesson.targetRoute) }) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Open Lab")
                        }
                    }
                }
            }
        } else if (activeGuide == null) {
            items(QaCurriculumCatalog.modules, key = { it.id }) { mod ->
                val doneCount = mod.lessons.count { it.id in profile.completedLessonIds }
                QaSectionCard(
                    title = mod.title,
                    subtitle = mod.subtitle,
                    trailing = {
                        QaStatusBadge("$doneCount/${mod.lessons.size}", if (doneCount == mod.lessons.size) QaSuccess else QaPrimary)
                    }
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        mod.lessons.forEach { lesson ->
                            val isDone = lesson.id in profile.completedLessonIds
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        activeLesson = lesson
                                        selectedOption = -1
                                        checkError = null
                                    },
                                shape = RoundedCornerShape(10.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        modifier = Modifier.weight(1f),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = if (isDone) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                                            contentDescription = if (isDone) "Completed" else "Pending",
                                            tint = if (isDone) QaSuccess else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column {
                                            Text(
                                                text = lesson.title,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = "${lesson.durationMinutes} min · +${lesson.xpReward} XP",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    QaStatusBadge(if (isDone) "DONE" else "START", if (isDone) QaSuccess else QaSecondary)
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        OutlinedButton(onClick = { onLaunchLab(mod.targetRoute) }) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Practice in Simulator")
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }
}
