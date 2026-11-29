package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PermanentDrawerSheet
import androidx.compose.material3.PermanentNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.firebase.QaLabRepository
import com.example.data.firebase.signOut
import com.example.data.model.UserProgressProfile
import com.example.ui.components.QaStatusBadge
import com.example.ui.navigation.QaNavDestination
import com.example.ui.screens.AdvancedQaLabScreen
import com.example.ui.screens.ApiTestingScreen
import com.example.ui.screens.AutomationTestingScreen
import com.example.ui.screens.BugReportingScreen
import com.example.ui.screens.CicdTestingScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.DatabaseTestingScreen
import com.example.ui.screens.LearningPathScreen
import com.example.ui.screens.ManualTestingScreen
import com.example.ui.screens.MyProgressScreen
import com.example.ui.screens.PerformanceTestingScreen
import com.example.ui.screens.PracticalProjectsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TestManagementScreen
import com.example.ui.theme.QaLabTheme
import com.example.ui.theme.QaPrimary
import com.example.ui.theme.QaSuccess
import com.example.ui.viewmodel.QaLabViewModel
import com.example.ui.viewmodel.UiState
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

@Composable
fun QaLabAppShell(
    currentUserId: String,
    userDisplayName: String,
    userEmail: String
) {
    val context = LocalContext.current
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: QaLabViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) { "APPLICATION_KEY missing" }
                val dbId = app.getString(com.example.R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(dbId)
                QaLabViewModel(
                    repository = QaLabRepository(db),
                    currentUserId = currentUserId,
                    appContext = app.applicationContext
                )
            }
        }
    )

    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val profile = (profileState as? UiState.Success)?.data ?: UserProgressProfile(userId = currentUserId)

    QaLabTheme(darkTheme = profile.darkThemeEnabled) {
        QaLabScaffoldContent(
            viewModel = viewModel,
            profileState = profileState,
            profile = profile,
            userDisplayName = userDisplayName,
            userEmail = userEmail,
            onSignOut = { scope ->
                signOut(credentialManager, scope)
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QaLabScaffoldContent(
    viewModel: QaLabViewModel,
    profileState: UiState<UserProgressProfile>,
    profile: UserProgressProfile,
    userDisplayName: String,
    userEmail: String,
    onSignOut: (kotlinx.coroutines.CoroutineScope) -> Unit
) {
    val currentDestination by viewModel.currentDestination.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val bannerMessage by viewModel.bannerMessage.collectAsStateWithLifecycle()

    val testCasesState by viewModel.testCasesState.collectAsStateWithLifecycle()
    val bugReportsState by viewModel.bugReportsState.collectAsStateWithLifecycle()
    val apiRequestsState by viewModel.apiRequestsState.collectAsStateWithLifecycle()
    val scriptsState by viewModel.automationScriptsState.collectAsStateWithLifecycle()
    val projectsState by viewModel.testProjectsState.collectAsStateWithLifecycle()
    val activitiesState by viewModel.activitiesState.collectAsStateWithLifecycle()

    val apiResponse by viewModel.apiResponse.collectAsStateWithLifecycle()
    val apiLoading by viewModel.apiLoading.collectAsStateWithLifecycle()
    val apiHistory by viewModel.apiHistory.collectAsStateWithLifecycle()
    val envVars by viewModel.envVars.collectAsStateWithLifecycle()
    val sqlResult by viewModel.sqlResult.collectAsStateWithLifecycle()
    val sqlSchemas by viewModel.sqlSchemas.collectAsStateWithLifecycle()
    val automationReport by viewModel.automationReport.collectAsStateWithLifecycle()
    val selectedAutomationFramework by viewModel.selectedAutomationFramework.collectAsStateWithLifecycle()
    val perfResult by viewModel.perfResult.collectAsStateWithLifecycle()
    val perfRunning by viewModel.perfRunning.collectAsStateWithLifecycle()
    val bugPrefill by viewModel.bugDraftPrefill.collectAsStateWithLifecycle()
    val lastBugEval by viewModel.lastBugEval.collectAsStateWithLifecycle()

    val testCases = (testCasesState as? UiState.Success)?.data.orEmpty()
    val bugs = (bugReportsState as? UiState.Success)?.data.orEmpty()
    val savedRequests = (apiRequestsState as? UiState.Success)?.data.orEmpty()
    val savedScripts = (scriptsState as? UiState.Success)?.data.orEmpty()
    val userProjects = (projectsState as? UiState.Success)?.data.orEmpty()
    val activities = (activitiesState as? UiState.Success)?.data.orEmpty()

    var showSearch by remember { mutableStateOf(false) }
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(bannerMessage) {
        val msg = bannerMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearBanner()
        }
    }

    BackHandler(enabled = currentDestination != QaNavDestination.DASHBOARD) {
        viewModel.navigateTo(QaNavDestination.DASHBOARD)
    }

    val drawerMenuContent: @Composable () -> Unit = {
        Column(
            modifier = Modifier
                .width(270.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            ) {
                Column {
                    Text(
                        text = "QA LAB",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = QaPrimary
                    )
                    Text(
                        text = "Testing Simulator",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                QaStatusBadge("${profile.xp} XP", QaSuccess)
            }
            Spacer(modifier = Modifier.height(8.dp))
            HorizontalDivider()
            Spacer(modifier = Modifier.height(8.dp))

            var lastCat = ""
            QaNavDestination.entries.forEach { dest ->
                if (dest.category != lastCat) {
                    lastCat = dest.category
                    Text(
                        text = dest.category.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
                NavigationDrawerItem(
                    label = { Text(dest.title) },
                    icon = { Icon(dest.icon, contentDescription = dest.title) },
                    selected = currentDestination == dest,
                    onClick = {
                        viewModel.navigateTo(dest)
                        scope.launch { drawerState.close() }
                    },
                    colors = NavigationDrawerItemDefaults.colors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedIconColor = QaPrimary,
                        selectedTextColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ),
                    modifier = Modifier
                        .padding(vertical = 2.dp)
                        .testTag("nav_${dest.route}")
                )
            }
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isExpandedWidth = maxWidth >= 840.dp

        val mainScaffold: @Composable () -> Unit = {
            Scaffold(
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                topBar = {
                    Column {
                        TopAppBar(
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = MaterialTheme.colorScheme.surface,
                                titleContentColor = MaterialTheme.colorScheme.onSurface
                            ),
                            navigationIcon = {
                                if (!isExpandedWidth) {
                                    IconButton(
                                        onClick = { scope.launch { drawerState.open() } },
                                        modifier = Modifier.testTag("open_drawer_button")
                                    ) {
                                        Icon(Icons.Filled.Menu, contentDescription = "Open navigation menu")
                                    }
                                }
                            },
                            title = {
                                Text(
                                    text = currentDestination.title,
                                    style = MaterialTheme.typography.titleLarge
                                )
                            },
                            actions = {
                                IconButton(
                                    onClick = { showSearch = !showSearch },
                                    modifier = Modifier.testTag("toggle_search_button")
                                ) {
                                    Icon(
                                        imageVector = if (showSearch) Icons.Filled.Close else Icons.Filled.Search,
                                        contentDescription = "Search QA Lab"
                                    )
                                }
                                IconButton(
                                    onClick = { viewModel.toggleTheme(!profile.darkThemeEnabled) },
                                    modifier = Modifier.testTag("quick_theme_button")
                                ) {
                                    Icon(
                                        imageVector = if (profile.darkThemeEnabled) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                                        contentDescription = "Toggle light or dark theme"
                                    )
                                }
                            }
                        )

                        if (showSearch) {
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                tonalElevation = 2.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                                    OutlinedTextField(
                                        value = searchQuery,
                                        onValueChange = { viewModel.updateSearchQuery(it) },
                                        label = { Text("Search modules, tools, or topics (e.g. sql, postman, playwright)") },
                                        singleLine = true,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("global_search_input")
                                    )
                                    val q = searchQuery.trim().lowercase()
                                    if (q.isNotEmpty()) {
                                        val matches = QaNavDestination.entries.filter {
                                            it.title.lowercase().contains(q) || it.keywords.any { kw -> kw.contains(q) }
                                        }
                                        Column(modifier = Modifier.padding(top = 6.dp)) {
                                            if (matches.isEmpty()) {
                                                Text("No matching modules", style = MaterialTheme.typography.bodySmall)
                                            } else {
                                                matches.take(5).forEach { dest ->
                                                    TextButton(onClick = {
                                                        viewModel.navigateTo(dest)
                                                        viewModel.updateSearchQuery("")
                                                        showSearch = false
                                                    }) {
                                                        Icon(dest.icon, contentDescription = null)
                                                        Spacer(modifier = Modifier.width(8.dp))
                                                        Text("Jump to ${dest.title}")
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (profileState is UiState.Loading) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    } else if (profileState is UiState.Error) {
                        Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                            Text(
                                text = "Sync notice: ${profileState.message}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    } else {
                        when (currentDestination) {
                            QaNavDestination.DASHBOARD -> DashboardScreen(
                                profile = profile,
                                activities = activities,
                                userName = userDisplayName,
                                onNavigate = viewModel::navigateTo,
                                onResumeRoute = viewModel::navigateToRoute,
                                onOpenAutomation = viewModel::openAutomationWith
                            )
                            QaNavDestination.LEARNING_PATH -> LearningPathScreen(
                                profile = profile,
                                onCompleteLesson = viewModel::completeLesson,
                                onLaunchLab = viewModel::navigateToRoute,
                                onOpenAutomation = viewModel::openAutomationWith
                            )
                            QaNavDestination.MANUAL_TESTING -> ManualTestingScreen(
                                testCases = testCases,
                                completedChallenges = profile.completedChallengeIds,
                                onSaveTestCase = viewModel::saveTestCase,
                                onDeleteTestCase = viewModel::deleteTestCase,
                                onAttachBug = viewModel::attachBugFromTestCase,
                                onCompleteChallenge = viewModel::completeChallenge
                            )
                            QaNavDestination.API_TESTING -> ApiTestingScreen(
                                savedRequests = savedRequests,
                                apiResponse = apiResponse,
                                isLoading = apiLoading,
                                history = apiHistory,
                                envVars = envVars,
                                onExecute = viewModel::executeApiRequest,
                                onSaveRequest = viewModel::saveApiRequest,
                                onDeleteRequest = viewModel::deleteApiRequest,
                                onSetEnvVar = viewModel::setEnvVar,
                                onFormatJson = viewModel.apiExecutor::formatJson,
                                onResetServer = viewModel::resetMockApiData
                            )
                            QaNavDestination.AUTOMATION_TESTING -> AutomationTestingScreen(
                                engine = viewModel.automationEngine,
                                initialFramework = selectedAutomationFramework,
                                onFrameworkChange = viewModel::selectAutomationFramework,
                                savedScripts = savedScripts,
                                report = automationReport,
                                onRunScript = viewModel::runAutomationScript
                            )
                            QaNavDestination.BUG_REPORTING -> BugReportingScreen(
                                bugs = bugs,
                                prefill = bugPrefill,
                                lastEval = lastBugEval,
                                onClearPrefill = viewModel::clearBugPrefill,
                                onSubmitBug = viewModel::submitBugReport,
                                onUpdateStatus = viewModel::updateBugStatus,
                                onDeleteBug = viewModel::deleteBugReport
                            )
                            QaNavDestination.DATABASE_TESTING -> DatabaseTestingScreen(
                                schemas = sqlSchemas,
                                sqlResult = sqlResult,
                                onExecuteSql = viewModel::runSqlQuery,
                                onResetDb = viewModel::resetSqliteSandbox
                            )
                            QaNavDestination.PERFORMANCE_TESTING -> PerformanceTestingScreen(
                                result = perfResult,
                                isRunning = perfRunning,
                                onRunTest = viewModel::runPerformanceTest
                            )
                            QaNavDestination.TEST_MANAGEMENT -> TestManagementScreen(
                                userProjects = userProjects,
                                testCases = testCases,
                                onSaveProject = viewModel::saveTestProject
                            )
                            QaNavDestination.CICD_TESTING -> CicdTestingScreen(
                                onPipelineComplete = viewModel::recordCicdPipelineRun
                            )
                            QaNavDestination.ADVANCED_QA -> AdvancedQaLabScreen(
                                testCases = testCases,
                                bugs = bugs,
                                latestApiResponseBody = apiResponse?.formattedBody,
                                onNotify = viewModel::showBanner
                            )
                            QaNavDestination.PRACTICAL_PROJECTS -> PracticalProjectsScreen(
                                profile = profile,
                                onCompleteProject = viewModel::completeProject,
                                onOpenToolRoute = viewModel::navigateToRoute
                            )
                            QaNavDestination.MY_PROGRESS -> MyProgressScreen(
                                profile = profile,
                                activities = activities,
                                onLaunchChallengeRoute = viewModel::navigateToRoute
                            )
                            QaNavDestination.SETTINGS -> SettingsScreen(
                                userEmail = userEmail,
                                darkThemeEnabled = profile.darkThemeEnabled,
                                mockServerUrl = viewModel.mockApiServer.baseUrl,
                                onToggleTheme = viewModel::toggleTheme,
                                onResetMockApi = viewModel::resetMockApiData,
                                onResetSqliteDb = viewModel::resetSqliteSandbox,
                                onSignOut = { onSignOut(scope) }
                            )
                        }
                    }
                }
            }
        }

        if (isExpandedWidth) {
            PermanentNavigationDrawer(
                drawerContent = {
                    PermanentDrawerSheet(drawerContainerColor = MaterialTheme.colorScheme.surface) {
                        drawerMenuContent()
                    }
                },
                content = mainScaffold
            )
        } else {
            ModalNavigationDrawer(
                drawerState = drawerState,
                drawerContent = {
                    ModalDrawerSheet(drawerContainerColor = MaterialTheme.colorScheme.surface) {
                        drawerMenuContent()
                    }
                },
                content = mainScaffold
            )
        }
    }
}
