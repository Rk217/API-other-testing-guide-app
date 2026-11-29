package com.example.ui.viewmodel

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.QaLabRepository
import com.example.data.model.ActivityLogRecord
import com.example.data.model.ActivityOutcome
import com.example.data.model.ApiAuthType
import com.example.data.model.AutomationFramework
import com.example.data.model.BugPriority
import com.example.data.model.BugReportRecord
import com.example.data.model.BugSeverity
import com.example.data.model.BugStatus
import com.example.data.model.HttpMethodType
import com.example.data.model.SavedApiRequest
import com.example.data.model.SavedAutomationScript
import com.example.data.model.ScriptRunStatus
import com.example.data.model.TestCaseRecord
import com.example.data.model.TestCaseStatus
import com.example.data.model.TestManagementProject
import com.example.data.model.UserProgressProfile
import com.example.engine.ApiExecutionResult
import com.example.engine.ApiTestExecutor
import com.example.engine.AutomationExecutionReport
import com.example.engine.AutomationRunnerEngine
import com.example.engine.BugEvaluationFeedback
import com.example.engine.BugReportEvaluator
import com.example.engine.LocalMockApiServer
import com.example.engine.PerformanceRunnerEngine
import com.example.engine.PerformanceTestResult
import com.example.engine.QaTrainingSqliteDb
import com.example.engine.SqlQueryResult
import com.example.engine.SqlTableSchema
import com.example.ui.navigation.QaNavDestination
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class ApiHistoryItem(
    val method: HttpMethodType,
    val url: String,
    val statusCode: Int,
    val timeMs: Long,
    val isLocal: Boolean
)

data class BugDraftPrefill(
    val title: String = "",
    val description: String = "",
    val steps: String = "",
    val expected: String = "",
    val actual: String = "",
    val linkedTestCaseId: String = ""
)

class QaLabViewModel(
    private val repository: QaLabRepository,
    private val currentUserId: String,
    appContext: Context
) : ViewModel() {

    val mockApiServer = LocalMockApiServer().also { it.startIfNeeded() }
    val apiExecutor = ApiTestExecutor(mockApiServer)
    val sqliteDb = QaTrainingSqliteDb(appContext)
    val automationEngine = AutomationRunnerEngine()
    val performanceEngine = PerformanceRunnerEngine(mockApiServer)

    private val _currentDestination = MutableStateFlow(QaNavDestination.DASHBOARD)
    val currentDestination: StateFlow<QaNavDestination> = _currentDestination.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _bannerMessage = MutableStateFlow<String?>(null)
    val bannerMessage: StateFlow<String?> = _bannerMessage.asStateFlow()

    private val _apiResponse = MutableStateFlow<ApiExecutionResult?>(null)
    val apiResponse: StateFlow<ApiExecutionResult?> = _apiResponse.asStateFlow()

    private val _apiLoading = MutableStateFlow(false)
    val apiLoading: StateFlow<Boolean> = _apiLoading.asStateFlow()

    private val _apiHistory = MutableStateFlow<List<ApiHistoryItem>>(emptyList())
    val apiHistory: StateFlow<List<ApiHistoryItem>> = _apiHistory.asStateFlow()

    private val _envVars = MutableStateFlow(
        mapOf(
            "baseUrl" to mockApiServer.baseUrl,
            "token" to "qalab_bearer_token_94f1a",
            "apiKey" to "qa-sandbox-key-01"
        )
    )
    val envVars: StateFlow<Map<String, String>> = _envVars.asStateFlow()

    private val _sqlResult = MutableStateFlow<SqlQueryResult?>(null)
    val sqlResult: StateFlow<SqlQueryResult?> = _sqlResult.asStateFlow()

    private val _sqlSchemas = MutableStateFlow<List<SqlTableSchema>>(emptyList())
    val sqlSchemas: StateFlow<List<SqlTableSchema>> = _sqlSchemas.asStateFlow()

    private val _automationReport = MutableStateFlow<AutomationExecutionReport?>(null)
    val automationReport: StateFlow<AutomationExecutionReport?> = _automationReport.asStateFlow()

    private val _selectedAutomationFramework = MutableStateFlow(AutomationFramework.PLAYWRIGHT)
    val selectedAutomationFramework: StateFlow<AutomationFramework> = _selectedAutomationFramework.asStateFlow()

    private val _perfResult = MutableStateFlow<PerformanceTestResult?>(null)
    val perfResult: StateFlow<PerformanceTestResult?> = _perfResult.asStateFlow()

    private val _perfRunning = MutableStateFlow(false)
    val perfRunning: StateFlow<Boolean> = _perfRunning.asStateFlow()

    private val _bugDraftPrefill = MutableStateFlow<BugDraftPrefill?>(null)
    val bugDraftPrefill: StateFlow<BugDraftPrefill?> = _bugDraftPrefill.asStateFlow()

    private val _lastBugEval = MutableStateFlow<BugEvaluationFeedback?>(null)
    val lastBugEval: StateFlow<BugEvaluationFeedback?> = _lastBugEval.asStateFlow()

    private fun <T> Flow<T>.toUiState(label: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w("QaLabVM", "Error observing $label", rootError)
                emit(UiState.Error(rootError.message ?: "Failed to load $label"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    val profileState: StateFlow<UiState<UserProgressProfile>> =
        repository.observeProfile(currentUserId).toUiState("profile")

    val testCasesState: StateFlow<UiState<List<TestCaseRecord>>> =
        repository.observeTestCases(currentUserId).toUiState("test cases")

    val bugReportsState: StateFlow<UiState<List<BugReportRecord>>> =
        repository.observeBugReports(currentUserId).toUiState("bug reports")

    val apiRequestsState: StateFlow<UiState<List<SavedApiRequest>>> =
        repository.observeApiRequests(currentUserId).toUiState("API requests")

    val automationScriptsState: StateFlow<UiState<List<SavedAutomationScript>>> =
        repository.observeAutomationScripts(currentUserId).toUiState("automation scripts")

    val testProjectsState: StateFlow<UiState<List<TestManagementProject>>> =
        repository.observeTestProjects(currentUserId).toUiState("test projects")

    val activitiesState: StateFlow<UiState<List<ActivityLogRecord>>> =
        repository.observeActivities(currentUserId).toUiState("activities")

    init {
        viewModelScope.launch {
            repository.ensureProfileInitialized()
        }
        refreshSchemas()
        runSqlQuery("SELECT * FROM users;")
    }

    fun navigateTo(dest: QaNavDestination) {
        _currentDestination.value = dest
        viewModelScope.launch {
            repository.updateLastModuleRoute(dest.route)
        }
    }

    fun navigateToRoute(route: String) {
        navigateTo(QaNavDestination.fromRoute(route))
    }

    fun openAutomationWith(framework: AutomationFramework) {
        _selectedAutomationFramework.value = framework
        navigateTo(QaNavDestination.AUTOMATION_TESTING)
    }

    fun selectAutomationFramework(framework: AutomationFramework) {
        _selectedAutomationFramework.value = framework
    }

    fun updateSearchQuery(q: String) {
        _searchQuery.value = q
    }

    fun clearBanner() {
        _bannerMessage.value = null
    }

    fun showBanner(msg: String) {
        _bannerMessage.value = msg
    }

    fun toggleTheme(darkEnabled: Boolean) {
        viewModelScope.launch {
            val res = repository.setThemePreference(darkEnabled)
            if (res.isFailure) {
                _bannerMessage.value = "Could not save theme preference: ${res.exceptionOrNull()?.message}"
            }
        }
    }

    fun completeLesson(lessonId: String, title: String, xp: Long) {
        viewModelScope.launch {
            val res = repository.awardProgress(
                xpDelta = xp,
                completedLessonId = lessonId,
                activityTitle = "Lesson: $title",
                activityModule = "Learning Path"
            )
            _bannerMessage.value = if (res.isSuccess) "+$xp XP! Completed '$title'" else "Save failed: ${res.exceptionOrNull()?.message}"
        }
    }

    fun completeChallenge(challengeId: String, title: String, xp: Long, module: String) {
        viewModelScope.launch {
            val res = repository.awardProgress(
                xpDelta = xp,
                testsDelta = 1,
                completedChallengeId = challengeId,
                activityTitle = "Challenge: $title",
                activityModule = module
            )
            if (res.isSuccess) _bannerMessage.value = "+$xp XP! Challenge '$title' completed"
        }
    }

    fun completeProject(projectId: String, title: String, xp: Long) {
        viewModelScope.launch {
            val res = repository.awardProgress(
                xpDelta = xp,
                completedProjectId = projectId,
                unlockedAchievement = "capstone_finisher",
                activityTitle = "Capstone: $title",
                activityModule = "Practical Projects"
            )
            _bannerMessage.value = if (res.isSuccess) "+$xp XP! Project '$title' completed!" else "Error: ${res.exceptionOrNull()?.message}"
        }
    }

    // --- Manual Testing ---
    fun saveTestCase(record: TestCaseRecord, isExecution: Boolean = false) {
        viewModelScope.launch {
            val res = repository.saveTestCase(record)
            if (res.isSuccess) {
                if (isExecution) {
                    repository.awardProgress(
                        xpDelta = 20L,
                        testsDelta = 1L,
                        activityTitle = "Executed TC: ${record.title} (${record.status})",
                        activityModule = "Manual Testing",
                        outcome = if (record.status == TestCaseStatus.FAIL.name) ActivityOutcome.FAIL else ActivityOutcome.PASS
                    )
                    _bannerMessage.value = "Test case saved (${record.status}) · +20 XP"
                } else {
                    _bannerMessage.value = "Test case saved to Firestore"
                }
            } else {
                _bannerMessage.value = res.exceptionOrNull()?.message ?: "Failed to save test case"
            }
        }
    }

    fun deleteTestCase(id: String) {
        viewModelScope.launch {
            repository.deleteTestCase(id)
        }
    }

    fun attachBugFromTestCase(tc: TestCaseRecord) {
        _bugDraftPrefill.value = BugDraftPrefill(
            title = "[${tc.moduleTag}] ${tc.title} failed",
            description = "Failure observed while executing manual test case '${tc.title}'. ${tc.comment}",
            steps = tc.steps,
            expected = tc.expectedResult,
            actual = tc.comment.ifBlank { "Observed unexpected behavior during execution." },
            linkedTestCaseId = tc.id
        )
        navigateTo(QaNavDestination.BUG_REPORTING)
    }

    fun clearBugPrefill() {
        _bugDraftPrefill.value = null
    }

    // --- Bug Reporting ---
    fun submitBugReport(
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
    ) {
        val eval = BugReportEvaluator.evaluate(title, description, steps, expected, actual, environment, severity, priority)
        _lastBugEval.value = eval
        viewModelScope.launch {
            val record = BugReportRecord(
                id = existingId,
                title = title,
                description = description,
                stepsToReproduce = steps,
                expectedResult = expected,
                actualResult = actual,
                environment = environment,
                severity = severity.name,
                priority = priority.name,
                status = status.name,
                linkedTestCaseId = linkedTestCaseId,
                attachmentNote = attachmentNote,
                qualityScore = eval.score
            )
            val res = repository.saveBugReport(record)
            if (res.isSuccess) {
                _bugDraftPrefill.value = null
                val xp = if (existingId.isBlank()) (if (eval.score >= 80) 45L else 25L) else 10L
                repository.awardProgress(
                    xpDelta = xp,
                    bugsDelta = if (existingId.isBlank()) 1L else 0L,
                    activityTitle = "Bug Logged: ${title.take(50)} (Score ${eval.score}%)",
                    activityModule = "Bug Reporting"
                )
                _bannerMessage.value = "Bug report saved (Score ${eval.score}/100) · +$xp XP"
            } else {
                _bannerMessage.value = res.exceptionOrNull()?.message ?: "Failed to save bug report"
            }
        }
    }

    fun updateBugStatus(bug: BugReportRecord, newStatus: BugStatus) {
        viewModelScope.launch {
            val res = repository.saveBugReport(bug.copy(status = newStatus.name))
            if (res.isSuccess) {
                _bannerMessage.value = "Bug status updated to ${newStatus.label}"
            }
        }
    }

    fun deleteBugReport(id: String) {
        viewModelScope.launch {
            repository.deleteBugReport(id)
        }
    }

    // --- API Testing ---
    fun executeApiRequest(
        method: HttpMethodType,
        url: String,
        queryParams: String,
        headers: String,
        authType: ApiAuthType,
        authValue: String,
        body: String,
        testScript: String
    ) {
        viewModelScope.launch {
            _apiLoading.value = true
            val result = apiExecutor.execute(
                method = method,
                urlInput = url,
                queryParamsText = queryParams,
                headersText = headers,
                authType = authType,
                authValue = authValue,
                bodyText = body,
                testScript = testScript,
                envVars = _envVars.value
            )
            _apiResponse.value = result
            _apiLoading.value = false
            _apiHistory.value = (listOf(
                ApiHistoryItem(method, result.resolvedUrl, result.statusCode, result.responseTimeMs, result.isSimulatedLocalBackend)
            ) + _apiHistory.value).take(20)

            val allAssertionsPass = result.assertions.isNotEmpty() && result.assertions.all { it.passed }
            if (result.statusCode in 200..299 || allAssertionsPass) {
                val xp = if (allAssertionsPass) 35L else 15L
                repository.awardProgress(
                    xpDelta = xp,
                    testsDelta = 1L,
                    unlockedAchievement = if (allAssertionsPass) "api_verifier" else null,
                    activityTitle = "${method.name} ${result.resolvedUrl.substringAfter("://").substringAfter("/", "/")} -> ${result.statusCode}",
                    activityModule = "API Testing",
                    outcome = if (result.errorMessage == null) ActivityOutcome.PASS else ActivityOutcome.FAIL
                )
            }
        }
    }

    fun saveApiRequest(req: SavedApiRequest) {
        viewModelScope.launch {
            val res = repository.saveApiRequest(req)
            _bannerMessage.value = if (res.isSuccess) "API request '${req.name}' saved" else res.exceptionOrNull()?.message
        }
    }

    fun deleteApiRequest(id: String) {
        viewModelScope.launch { repository.deleteApiRequest(id) }
    }

    fun setEnvVar(key: String, value: String) {
        if (key.isNotBlank()) {
            _envVars.value = _envVars.value + (key.trim() to value.trim())
        }
    }

    fun resetMockApiData() {
        mockApiServer.resetData()
        _bannerMessage.value = "Local Mock API server state reset"
    }

    // --- Automation Testing ---
    fun runAutomationScript(title: String, framework: AutomationFramework, code: String, saveToCloud: Boolean) {
        viewModelScope.launch {
            val report = automationEngine.executeScript(framework, code)
            _automationReport.value = report
            if (saveToCloud && title.isNotBlank()) {
                repository.saveAutomationScript(
                    SavedAutomationScript(
                        title = title,
                        framework = framework.name,
                        code = code,
                        lastStatus = if (report.passed) ScriptRunStatus.PASSED.name else ScriptRunStatus.FAILED.name,
                        lastOutput = report.logs.joinToString("\n") { "[${if (it.passed) "PASS" else "FAIL"}] ${it.command}: ${it.message}" }
                    )
                )
            }
            if (report.passed) {
                repository.awardProgress(
                    xpDelta = 40L,
                    testsDelta = 1L,
                    scriptsDelta = 1L,
                    unlockedAchievement = "automation_rookie",
                    activityTitle = "Automation Passed: $title (${framework.label})",
                    activityModule = "Automation Testing"
                )
                _bannerMessage.value = "Script passed! +40 XP"
            } else {
                repository.awardProgress(
                    xpDelta = 5L,
                    testsDelta = 1L,
                    activityTitle = "Automation Failed: $title",
                    activityModule = "Automation Testing",
                    outcome = ActivityOutcome.FAIL
                )
            }
        }
    }

    // --- Database Testing ---
    fun refreshSchemas() {
        viewModelScope.launch(Dispatchers.IO) {
            _sqlSchemas.value = sqliteDb.getSchemas()
        }
    }

    fun runSqlQuery(sql: String, challengeId: String? = null) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) { sqliteDb.executeQuery(sql) }
            _sqlResult.value = result
            refreshSchemas()
            if (result.error == null) {
                val xp = if (challengeId != null && result.rows.isNotEmpty()) 50L else 15L
                repository.awardProgress(
                    xpDelta = xp,
                    testsDelta = 1L,
                    completedChallengeId = if (challengeId != null && result.rows.isNotEmpty()) challengeId else null,
                    unlockedAchievement = if (challengeId != null && result.rows.isNotEmpty()) "sql_detective" else null,
                    activityTitle = "SQL Query (${result.rows.size} rows, ${result.executionMs}ms)",
                    activityModule = "Database Testing"
                )
            }
        }
    }

    fun resetSqliteSandbox() {
        viewModelScope.launch(Dispatchers.IO) {
            sqliteDb.resetSandbox()
            _sqlSchemas.value = sqliteDb.getSchemas()
            _sqlResult.value = sqliteDb.executeQuery("SELECT * FROM users;")
        }
        _bannerMessage.value = "SQLite training sandbox reset to initial anomalies"
    }

    // --- Performance Testing ---
    fun runPerformanceTest(virtualUsers: Int, requestsPerUser: Int, endpoint: String, isStressMode: Boolean) {
        viewModelScope.launch {
            _perfRunning.value = true
            val res = performanceEngine.runLoadTest(virtualUsers, requestsPerUser, endpoint, isStressMode)
            _perfResult.value = res
            _perfRunning.value = false
            repository.awardProgress(
                xpDelta = 35L,
                testsDelta = res.totalRequests.toLong(),
                activityTitle = "${if (isStressMode) "Stress" else "Load"} Test: ${res.virtualUsers} VUs (${String.format("%.1f", res.throughputRps)} req/s)",
                activityModule = "Performance Testing"
            )
            _bannerMessage.value = "Performance test finished · +35 XP"
        }
    }

    // --- Test Management ---
    fun saveTestProject(project: TestManagementProject) {
        viewModelScope.launch {
            val res = repository.saveTestProject(project)
            _bannerMessage.value = if (res.isSuccess) "Project '${project.name}' saved" else res.exceptionOrNull()?.message
        }
    }

    // --- CI/CD Pipeline Runner ---
    fun recordCicdPipelineRun(passed: Boolean) {
        viewModelScope.launch {
            repository.awardProgress(
                xpDelta = if (passed) 45L else 10L,
                testsDelta = 1L,
                activityTitle = if (passed) "CI/CD Pipeline Passed (4 stages)" else "CI/CD Pipeline Failed on Test Stage",
                activityModule = "CI/CD Testing",
                outcome = if (passed) ActivityOutcome.PASS else ActivityOutcome.FAIL
            )
        }
    }

    override fun onCleared() {
        super.onCleared()
        sqliteDb.close()
    }
}
