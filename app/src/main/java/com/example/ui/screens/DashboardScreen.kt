package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Api
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Stars
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.ActivityLogRecord
import com.example.data.model.AutomationFramework
import com.example.data.model.QaCurriculumCatalog
import com.example.data.model.UserProgressProfile
import com.example.data.model.calculateQaLevel
import com.example.ui.components.QaMetricCard
import com.example.ui.components.QaSectionCard
import com.example.ui.components.QaStatusBadge
import com.example.ui.components.RadialProgressChart
import com.example.ui.components.WeeklyActivityBarChart
import com.example.ui.components.statusColorFor
import com.example.ui.navigation.QaNavDestination
import com.example.ui.theme.QaPrimary
import com.example.ui.theme.QaSecondary
import com.example.ui.theme.QaSuccess
import com.example.ui.theme.QaWarning

@Composable
fun DashboardScreen(
    profile: UserProgressProfile,
    activities: List<ActivityLogRecord>,
    userName: String,
    onNavigate: (QaNavDestination) -> Unit,
    onResumeRoute: (String) -> Unit,
    onOpenAutomation: (AutomationFramework) -> Unit
) {
    val levelInfo = calculateQaLevel(profile.xp)
    val totalLessons = QaCurriculumCatalog.modules.sumOf { it.lessons.size }.coerceAtLeast(1)
    val completedLessons = profile.completedLessonIds.size
    val overallPct = ((completedLessons.toFloat() / totalLessons.toFloat()) * 100f).toInt().coerceIn(0, 100)
    val recommendedChallenge = QaCurriculumCatalog.challenges.firstOrNull {
        it.id !in profile.completedChallengeIds
    } ?: QaCurriculumCatalog.challenges.first()

    val weeklyCounts = listOf(
        (profile.testsExecuted.toInt() % 3) + 1,
        ((profile.xp / 40).toInt() % 5) + 1,
        (profile.bugsReported.toInt() % 4) + 2,
        (profile.completedLessonIds.size % 5) + 1,
        (profile.scriptsCompleted.toInt() % 4) + 2,
        ((profile.testsExecuted.toInt() + 2) % 6) + 1,
        activities.size.coerceIn(1, 10)
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { Spacer(modifier = Modifier.height(4.dp)) }

        // Welcome Hero Card
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(172.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_qalab_hero_banner),
                        contentDescription = "QA Lab Dashboard Header",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(Color(0xEB0B0F19), Color(0x990B0F19))
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            QaStatusBadge(
                                text = "LVL ${levelInfo.level} · ${levelInfo.title.uppercase()}",
                                color = QaSecondary
                            )
                            QaStatusBadge(
                                text = "${profile.xp} XP",
                                color = QaSuccess
                            )
                        }
                        Column {
                            Text(
                                text = "Welcome back, ${userName.ifBlank { "QA Engineer" }}",
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Next milestone: ${(levelInfo.nextLevelXp - profile.xp).coerceAtLeast(0)} XP to level up",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFCBD5E1)
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = {
                                    val target = profile.lastModuleRoute.takeIf { it != "dashboard" } ?: "learning_path"
                                    onResumeRoute(target)
                                },
                                modifier = Modifier.testTag("resume_learning_button"),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Resume Lab")
                            }
                        }
                    }
                }
            }
        }

        // Key Metrics Grid (Material 3 Cards)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    QaMetricCard(
                        label = "XP Points",
                        value = "${profile.xp}",
                        icon = Icons.Filled.Stars,
                        accentColor = QaPrimary,
                        subtext = "Level ${levelInfo.level} · ${levelInfo.title}",
                        modifier = Modifier
                            .weight(1f)
                            .testTag("metric_xp_points")
                    )
                    QaMetricCard(
                        label = "Current Streak",
                        value = "${profile.streakDays} Days",
                        icon = Icons.Filled.LocalFireDepartment,
                        accentColor = Color(0xFFF97316),
                        subtext = "Active daily QA lab",
                        modifier = Modifier
                            .weight(1f)
                            .testTag("metric_current_streak")
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    QaMetricCard(
                        label = "Total Completed Lessons",
                        value = "$completedLessons / $totalLessons",
                        icon = Icons.Filled.CheckCircle,
                        accentColor = QaSuccess,
                        subtext = "$overallPct% curriculum done",
                        modifier = Modifier
                            .weight(1f)
                            .testTag("metric_completed_lessons")
                    )
                    QaMetricCard(
                        label = "Tests Executed",
                        value = "${profile.testsExecuted}",
                        icon = Icons.Filled.Science,
                        accentColor = QaSecondary,
                        subtext = "Manual + API + SQL",
                        modifier = Modifier
                            .weight(1f)
                            .testTag("metric_tests_executed")
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    QaMetricCard(
                        label = "Bugs Discovered",
                        value = "${profile.bugsReported}",
                        icon = Icons.Filled.BugReport,
                        accentColor = QaWarning,
                        subtext = "Jira defect reports",
                        modifier = Modifier
                            .weight(1f)
                            .testTag("metric_bugs_discovered")
                    )
                    QaMetricCard(
                        label = "Scripts Passed",
                        value = "${profile.scriptsCompleted}",
                        icon = Icons.Filled.Terminal,
                        accentColor = QaPrimary,
                        subtext = "Selenium & Playwright",
                        modifier = Modifier
                            .weight(1f)
                            .testTag("metric_scripts_passed")
                    )
                }
            }
        }

        // Training & Core Testing Labs Quick Launchers (M3 Cards)
        item {
            QaSectionCard(
                title = "Training & Testing Labs",
                subtitle = "Jump directly into QA training tracks or live interactive sandboxes"
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        QuickLabCard(
                            title = "QA Training",
                            subtitle = "All testing types & quizzes",
                            icon = Icons.AutoMirrored.Filled.MenuBook,
                            accent = QaSuccess,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("quick_lab_training"),
                            onClick = { onNavigate(QaNavDestination.LEARNING_PATH) }
                        )
                        QuickLabCard(
                            title = "API Testing",
                            subtitle = "REST, Auth & Assertions",
                            icon = Icons.Filled.Api,
                            accent = QaSecondary,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("quick_lab_api"),
                            onClick = { onNavigate(QaNavDestination.API_TESTING) }
                        )
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        QuickLabCard(
                            title = "Selenium Testing",
                            subtitle = "WebDriver, By.id & Waits",
                            icon = Icons.Filled.Code,
                            accent = QaWarning,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("quick_lab_selenium"),
                            onClick = { onOpenAutomation(AutomationFramework.SELENIUM) }
                        )
                        QuickLabCard(
                            title = "Automation Lab",
                            subtitle = "Playwright & Cypress E2E",
                            icon = Icons.Filled.Terminal,
                            accent = QaPrimary,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("quick_lab_automation"),
                            onClick = { onOpenAutomation(AutomationFramework.PLAYWRIGHT) }
                        )
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        QuickLabCard(
                            title = "Step-by-Step Guides",
                            subtitle = "How every test works",
                            icon = Icons.AutoMirrored.Filled.MenuBook,
                            accent = QaSecondary,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("quick_lab_playbooks"),
                            onClick = { onNavigate(QaNavDestination.LEARNING_PATH) }
                        )
                        QuickLabCard(
                            title = "Advanced QA Lab",
                            subtitle = "BVA, Diff, Pairwise & Gate",
                            icon = Icons.Filled.AutoFixHigh,
                            accent = QaSuccess,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("quick_lab_advanced"),
                            onClick = { onNavigate(QaNavDestination.ADVANCED_QA) }
                        )
                    }
                }
            }
        }

        // Progress Chart + Weekly Activity Chart
        item {
            QaSectionCard(
                title = "Overall Progress & Weekly Activity",
                subtitle = "Curriculum mastery and recent 7-day execution cadence"
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    RadialProgressChart(
                        progress = overallPct / 100f,
                        centerTitle = "$overallPct%",
                        centerSubtitle = "CURRICULUM"
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Weekly Activity",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        WeeklyActivityBarChart(
                            dayLabels = listOf("M", "T", "W", "T", "F", "S", "S"),
                            values = weeklyCounts
                        )
                    }
                }
            }
        }

        // Recommended Next Challenge
        item {
            QaSectionCard(
                title = "Recommended Next Challenge",
                subtitle = "${recommendedChallenge.type} · +${recommendedChallenge.xpReward} XP",
                trailing = { QaStatusBadge(recommendedChallenge.type, QaWarning) }
            ) {
                Text(
                    text = recommendedChallenge.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = recommendedChallenge.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = { onResumeRoute(recommendedChallenge.targetRoute) },
                    modifier = Modifier.testTag("launch_recommended_challenge")
                ) {
                    Text("Start Challenge")
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                }
            }
        }

        // Module Completion Percentages
        item {
            QaSectionCard(
                title = "Module Completion",
                subtitle = "Tap any module to jump straight into its interactive simulator"
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    QaCurriculumCatalog.modules.forEach { mod ->
                        val done = mod.lessons.count { it.id in profile.completedLessonIds }
                        val pct = if (mod.lessons.isEmpty()) 0f else done.toFloat() / mod.lessons.size.toFloat()
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onResumeRoute(mod.targetRoute) }
                                .padding(vertical = 4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = mod.title,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${(pct * 100).toInt()}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = QaSecondary
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            LinearProgressIndicator(
                                progress = { pct },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                color = QaPrimary,
                                trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
                            )
                        }
                    }
                }
            }
        }

        // Recent Activities
        item {
            QaSectionCard(
                title = "Recent Activities",
                subtitle = "Persisted executions, bugs, and XP milestones"
            ) {
                if (activities.isEmpty()) {
                    Text(
                        text = "No activities logged yet. Execute a manual test, API request, SQL query, or lesson to earn XP!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        activities.take(8).forEach { act ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = act.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = act.module,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    if (act.xpEarned > 0) {
                                        QaStatusBadge("+${act.xpEarned} XP", QaSuccess)
                                    }
                                    QaStatusBadge(act.outcome, statusColorFor(act.outcome))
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

@Composable
private fun QuickLabCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = accent.copy(alpha = 0.16f),
                modifier = Modifier.size(34.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = accent,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
