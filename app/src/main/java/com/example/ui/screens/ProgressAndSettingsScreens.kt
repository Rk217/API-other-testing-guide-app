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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.ActivityLogRecord
import com.example.data.model.QaCurriculumCatalog
import com.example.data.model.UserProgressProfile
import com.example.data.model.calculateQaLevel
import com.example.ui.components.QaSectionCard
import com.example.ui.components.QaStatusBadge
import com.example.ui.components.statusColorFor
import com.example.ui.theme.QaError
import com.example.ui.theme.QaPrimary
import com.example.ui.theme.QaSecondary
import com.example.ui.theme.QaSuccess
import com.example.ui.theme.QaWarning

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MyProgressScreen(
    profile: UserProgressProfile,
    activities: List<ActivityLogRecord>,
    onLaunchChallengeRoute: (String) -> Unit
) {
    val level = calculateQaLevel(profile.xp)
    val levelSpan = (level.nextLevelXp - level.minXp).coerceAtLeast(1L)
    val levelProgress = ((profile.xp - level.minXp).toFloat() / levelSpan.toFloat()).coerceIn(0f, 1f)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { Spacer(modifier = Modifier.height(4.dp)) }

        item {
            QaSectionCard(
                title = "Level ${level.level}: ${level.title}",
                subtitle = "${profile.xp} XP · ${level.nextLevelXp - profile.xp} XP to Level ${(level.level + 1).coerceAtMost(6)}",
                trailing = { QaStatusBadge("${profile.streakDays}d Streak", QaWarning) }
            ) {
                LinearProgressIndicator(
                    progress = { levelProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(9.dp)
                        .clip(RoundedCornerShape(5.dp)),
                    color = QaPrimary,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
                )
                Spacer(modifier = Modifier.height(10.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    QaStatusBadge("Lessons ${profile.completedLessonIds.size}", QaSuccess)
                    QaStatusBadge("Challenges ${profile.completedChallengeIds.size}", QaSecondary)
                    QaStatusBadge("Projects ${profile.completedProjectIds.size}/4", QaPrimary)
                }
            }
        }

        item {
            QaSectionCard(title = "Daily & Weekly Challenges") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    QaCurriculumCatalog.challenges.forEach { ch ->
                        val done = ch.id in profile.completedChallengeIds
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
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        QaStatusBadge(ch.type, if (ch.type == "DAILY") QaWarning else QaSecondary)
                                        QaStatusBadge("+${ch.xpReward} XP", QaSuccess)
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(ch.title, style = MaterialTheme.typography.labelLarge)
                                    Text(ch.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                if (done) {
                                    QaStatusBadge("DONE", QaSuccess)
                                } else {
                                    OutlinedButton(onClick = { onLaunchChallengeRoute(ch.targetRoute) }) { Text("Go") }
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            QaSectionCard(
                title = "Achievements (${profile.unlockedAchievements.size}/${QaCurriculumCatalog.achievements.size})"
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    QaCurriculumCatalog.achievements.forEach { ach ->
                        val unlocked = ach.id in profile.unlockedAchievements
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(
                                    imageVector = Icons.Filled.EmojiEvents,
                                    contentDescription = null,
                                    tint = if (unlocked) QaWarning else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(ach.title, style = MaterialTheme.typography.labelLarge)
                                    Text(ach.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            QaStatusBadge(if (unlocked) ach.badgeCode else "LOCKED", if (unlocked) QaSuccess else MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        item {
            QaSectionCard(title = "Execution & Failure History") {
                if (activities.isEmpty()) {
                    Text("No history recorded yet.", style = MaterialTheme.typography.bodyMedium)
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        activities.forEach { act ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(act.title, style = MaterialTheme.typography.bodyMedium)
                                    Text(act.module, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                QaStatusBadge(act.outcome, statusColorFor(act.outcome))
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
fun SettingsScreen(
    userEmail: String,
    darkThemeEnabled: Boolean,
    mockServerUrl: String,
    onToggleTheme: (Boolean) -> Unit,
    onResetMockApi: () -> Unit,
    onResetSqliteDb: () -> Unit,
    onSignOut: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { Spacer(modifier = Modifier.height(4.dp)) }

        item {
            QaSectionCard(title = "Appearance", subtitle = "Dark developer theme is active by default") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Dark Mode", style = MaterialTheme.typography.titleMedium)
                        Text("Switch between Dark and Light QA Lab themes", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(
                        checked = darkThemeEnabled,
                        onCheckedChange = onToggleTheme,
                        modifier = Modifier.testTag("theme_toggle_switch")
                    )
                }
            }
        }

        item {
            QaSectionCard(title = "Controlled Training Sandboxes") {
                Text("Local Loopback Mock API: $mockServerUrl", style = MaterialTheme.typography.bodySmall, color = QaSecondary)
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onResetMockApi, modifier = Modifier.weight(1f)) {
                        Text("Reset Mock API")
                    }
                    OutlinedButton(onClick = onResetSqliteDb, modifier = Modifier.weight(1f)) {
                        Text("Reset SQLite DB")
                    }
                }
            }
        }

        item {
            QaSectionCard(title = "Account & Cloud Sync", subtitle = "Synced with Firebase Firestore") {
                Text("Signed in as: ${userEmail.ifBlank { "Google Account" }}", style = MaterialTheme.typography.bodyMedium)
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = onSignOut,
                    colors = ButtonDefaults.buttonColors(containerColor = QaError),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sign_out_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Sign Out")
                }
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }
}
