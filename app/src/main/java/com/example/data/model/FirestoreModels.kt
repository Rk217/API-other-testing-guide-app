package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class TestCaseStatus {
    PENDING, PASS, FAIL, BLOCKED;

    companion object {
        fun safeParse(raw: String): TestCaseStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

enum class BugSeverity {
    CRITICAL, HIGH, MEDIUM, LOW;

    companion object {
        fun safeParse(raw: String): BugSeverity =
            entries.firstOrNull { it.name == raw } ?: MEDIUM
    }
}

enum class BugPriority {
    P0, P1, P2, P3;

    companion object {
        fun safeParse(raw: String): BugPriority =
            entries.firstOrNull { it.name == raw } ?: P2
    }
}

enum class BugStatus(val label: String) {
    NEW("New"),
    OPEN("Open"),
    IN_PROGRESS("In Progress"),
    FIXED("Fixed"),
    RETEST("Retest"),
    CLOSED("Closed"),
    REOPENED("Reopened");

    companion object {
        fun safeParse(raw: String): BugStatus =
            entries.firstOrNull { it.name == raw } ?: NEW
    }
}

enum class HttpMethodType {
    GET, POST, PUT, PATCH, DELETE;

    companion object {
        fun safeParse(raw: String): HttpMethodType =
            entries.firstOrNull { it.name == raw } ?: GET
    }
}

enum class ApiAuthType(val label: String) {
    NONE("No Auth"),
    BASIC("Basic Auth"),
    BEARER("Bearer Token"),
    API_KEY("API Key");

    companion object {
        fun safeParse(raw: String): ApiAuthType =
            entries.firstOrNull { it.name == raw } ?: NONE
    }
}

enum class AutomationFramework(val label: String) {
    PLAYWRIGHT("Playwright"),
    SELENIUM("Selenium WebDriver"),
    CYPRESS("Cypress");

    companion object {
        fun safeParse(raw: String): AutomationFramework =
            entries.firstOrNull { it.name == raw } ?: PLAYWRIGHT
    }
}

enum class ScriptRunStatus {
    READY, PASSED, FAILED;

    companion object {
        fun safeParse(raw: String): ScriptRunStatus =
            entries.firstOrNull { it.name == raw } ?: READY
    }
}

enum class ActivityOutcome {
    PASS, FAIL, INFO;

    companion object {
        fun safeParse(raw: String): ActivityOutcome =
            entries.firstOrNull { it.name == raw } ?: INFO
    }
}

data class QaLevelInfo(
    val level: Int,
    val title: String,
    val minXp: Long,
    val nextLevelXp: Long
) {
    val progressFraction: Float
        get() = if (nextLevelXp <= minXp) 1f
        else ((minXp).let { 0f }) // computed externally with xp
}

fun calculateQaLevel(xp: Long): QaLevelInfo = when {
    xp < 150 -> QaLevelInfo(1, "QA Beginner", 0, 150)
    xp < 400 -> QaLevelInfo(2, "Manual Tester", 150, 400)
    xp < 750 -> QaLevelInfo(3, "API Tester", 400, 750)
    xp < 1200 -> QaLevelInfo(4, "Automation Tester", 750, 1200)
    xp < 1800 -> QaLevelInfo(5, "QA Engineer", 1200, 1800)
    else -> QaLevelInfo(6, "Advanced QA Engineer", 1800, 2500)
}

@Keep
@IgnoreExtraProperties
data class UserProgressProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val xp: Long = 0L,
    val streakDays: Long = 1L,
    val testsExecuted: Long = 0L,
    val bugsReported: Long = 0L,
    val scriptsCompleted: Long = 0L,
    val darkThemeEnabled: Boolean = true,
    val completedLessonIds: List<String> = emptyList(),
    val completedChallengeIds: List<String> = emptyList(),
    val unlockedAchievements: List<String> = emptyList(),
    val completedProjectIds: List<String> = emptyList(),
    val lastModuleRoute: String = "dashboard",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TestCaseRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val scenario: String = "",
    val steps: String = "",
    val testData: String = "",
    val expectedResult: String = "",
    val status: String = TestCaseStatus.PENDING.name,
    val comment: String = "",
    val moduleTag: String = "Manual Testing",
    val projectId: String = "",
    val linkedBugId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BugReportRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val description: String = "",
    val stepsToReproduce: String = "",
    val expectedResult: String = "",
    val actualResult: String = "",
    val environment: String = "",
    val severity: String = BugSeverity.MEDIUM.name,
    val priority: String = BugPriority.P2.name,
    val status: String = BugStatus.NEW.name,
    val linkedTestCaseId: String = "",
    val attachmentNote: String = "",
    val qualityScore: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SavedApiRequest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val folderName: String = "Default Collection",
    val method: String = HttpMethodType.GET.name,
    val url: String = "",
    val headersText: String = "",
    val queryParamsText: String = "",
    val authType: String = ApiAuthType.NONE.name,
    val authValue: String = "",
    val bodyText: String = "",
    val testScript: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SavedAutomationScript(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val framework: String = AutomationFramework.PLAYWRIGHT.name,
    val code: String = "",
    val lastStatus: String = ScriptRunStatus.READY.name,
    val lastOutput: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TestManagementProject(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val domain: String = "",
    val description: String = "",
    val planSummary: String = "",
    val suiteCount: Long = 0L,
    val totalCases: Long = 0L,
    val passedCases: Long = 0L,
    val failedCases: Long = 0L,
    val blockedCases: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ActivityLogRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val module: String = "",
    val xpEarned: Long = 0L,
    val outcome: String = ActivityOutcome.INFO.name,
    @ServerTimestamp val createdAt: Timestamp? = null
)
