package com.example.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.automirrored.filled.FactCheck
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.Api
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.FolderSpecial
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.ui.graphics.vector.ImageVector

enum class QaNavDestination(
    val route: String,
    val title: String,
    val shortTitle: String,
    val icon: ImageVector,
    val category: String,
    val keywords: List<String>
) {
    DASHBOARD("dashboard", "Dashboard", "Home", Icons.Filled.Dashboard, "Overview", listOf("home", "xp", "streak", "overview", "charts")),
    LEARNING_PATH("learning_path", "Training & Playbooks", "Learn", Icons.AutoMirrored.Filled.MenuBook, "Overview", listOf("lessons", "curriculum", "course", "quiz", "step by step", "process", "how it works")),
    MANUAL_TESTING("manual", "Manual Testing", "Manual", Icons.AutoMirrored.Filled.FactCheck, "Testing Labs", listOf("login", "cart", "checkout", "test cases", "pass", "fail")),
    API_TESTING("api", "API Testing", "API", Icons.Filled.Api, "Testing Labs", listOf("postman", "rest", "http", "json", "headers", "assertions", "curl")),
    AUTOMATION_TESTING("automation", "Automation & Selenium", "Auto", Icons.Filled.Terminal, "Testing Labs", listOf("playwright", "selenium", "cypress", "xpath", "css", "webdriver")),
    BUG_REPORTING("bugs", "Bug Reporting", "Bugs", Icons.Filled.BugReport, "Testing Labs", listOf("jira", "defect", "severity", "priority", "triage")),
    DATABASE_TESTING("database", "Database Testing", "SQL", Icons.Filled.Storage, "Testing Labs", listOf("sqlite", "sql", "query", "join", "schema")),
    PERFORMANCE_TESTING("performance", "Performance Testing", "Perf", Icons.Filled.Speed, "Testing Labs", listOf("load", "stress", "latency", "throughput", "jmeter")),
    TEST_MANAGEMENT("test_mgmt", "Test Management", "Plans", Icons.AutoMirrored.Filled.Assignment, "Engineering", listOf("projects", "suites", "coverage", "reports")),
    CICD_TESTING("cicd", "CI/CD Testing", "CI/CD", Icons.Filled.AccountTree, "Engineering", listOf("git", "github actions", "yaml", "pipeline")),
    ADVANCED_QA("advanced_qa", "Advanced QA Lab", "Advanced", Icons.Filled.AutoFixHigh, "Engineering", listOf("bva", "boundary", "pairwise", "security", "owasp", "schema", "diff", "quality gate")),
    PRACTICAL_PROJECTS("projects", "Practical Projects", "Projects", Icons.Filled.FolderSpecial, "Capstone", listOf("ecommerce", "banking", "auth", "capstone")),
    MY_PROGRESS("progress", "My Progress", "Progress", Icons.AutoMirrored.Filled.TrendingUp, "Profile", listOf("achievements", "levels", "xp", "history")),
    SETTINGS("settings", "Settings", "Settings", Icons.Filled.Settings, "Profile", listOf("theme", "dark", "light", "account", "sign out"));

    companion object {
        fun fromRoute(route: String?): QaNavDestination =
            entries.firstOrNull { it.route == route } ?: DASHBOARD
    }
}
