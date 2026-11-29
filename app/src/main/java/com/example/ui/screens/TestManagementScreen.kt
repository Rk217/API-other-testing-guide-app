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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Summarize
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.TestCaseRecord
import com.example.data.model.TestManagementProject
import com.example.ui.components.MonoCodeBlock
import com.example.ui.components.QaSectionCard
import com.example.ui.components.QaStatusBadge
import com.example.ui.theme.QaError
import com.example.ui.theme.QaPrimary
import com.example.ui.theme.QaSuccess
import com.example.ui.theme.QaWarning

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TestManagementScreen(
    userProjects: List<TestManagementProject>,
    testCases: List<TestCaseRecord>,
    onSaveProject: (TestManagementProject) -> Unit
) {
    val defaultBlueprints = remember {
        listOf(
            TestManagementProject(id = "tpl_ecom", name = "E-Commerce Application", domain = "Retail", description = "Catalog search, cart, promo codes, checkout & order APIs", planSummary = "Smoke + Regression + Payment Integration", suiteCount = 4, totalCases = 24, passedCases = 19, failedCases = 3, blockedCases = 2),
            TestManagementProject(id = "tpl_bank", name = "Banking Application", domain = "FinTech", description = "Transfers, ledger integrity, SQL checks & auth security", planSummary = "Security + Ledger Reconciliation + Stress", suiteCount = 5, totalCases = 30, passedCases = 26, failedCases = 2, blockedCases = 2),
            TestManagementProject(id = "tpl_emp", name = "Employee Management System", domain = "HR Tech", description = "Onboarding, RBAC permissions, payroll & directory filters", planSummary = "Role Matrix + CRUD + Export Validation", suiteCount = 3, totalCases = 18, passedCases = 16, failedCases = 1, blockedCases = 1),
            TestManagementProject(id = "tpl_food", name = "Food Delivery Application", domain = "Logistics", description = "Restaurant search, live cart, courier tracking & refunds", planSummary = "Geolocation + Checkout + API Latency", suiteCount = 4, totalCases = 22, passedCases = 18, failedCases = 4, blockedCases = 0),
            TestManagementProject(id = "tpl_auth", name = "Authentication System", domain = "Security", description = "Login, MFA, registration, password reset & session tokens", planSummary = "OWASP Auth + Negative Boundary + Playwright", suiteCount = 3, totalCases = 16, passedCases = 12, failedCases = 3, blockedCases = 1)
        )
    }

    var name by remember { mutableStateOf("") }
    var domain by remember { mutableStateOf("") }
    var planSummary by remember { mutableStateOf("") }
    var reportText by remember { mutableStateOf<String?>(null) }

    val allProjects = userProjects + defaultBlueprints.filter { tpl -> userProjects.none { it.name == tpl.name } }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { Spacer(modifier = Modifier.height(4.dp)) }

        item {
            QaSectionCard(
                title = "Create Test Project & Plan",
                subtitle = "Organize suites, track coverage, and generate release execution reports"
            ) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Project Name *") }, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(value = domain, onValueChange = { domain = it }, label = { Text("Domain (e.g. FinTech, Healthcare) *") }, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(value = planSummary, onValueChange = { planSummary = it }, label = { Text("Test Plan Scope & Exit Criteria") }, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            if (name.isNotBlank() && domain.isNotBlank()) {
                                onSaveProject(
                                    TestManagementProject(
                                        name = name,
                                        domain = domain,
                                        description = "Custom QA Lab Test Project",
                                        planSummary = planSummary.ifBlank { "Functional + API + Regression" },
                                        suiteCount = 2,
                                        totalCases = testCases.size.coerceAtLeast(5).toLong(),
                                        passedCases = testCases.count { it.status == "PASS" }.toLong(),
                                        failedCases = testCases.count { it.status == "FAIL" }.toLong(),
                                        blockedCases = testCases.count { it.status == "BLOCKED" }.toLong()
                                    )
                                )
                                name = ""
                                domain = ""
                                planSummary = ""
                            }
                        },
                        modifier = Modifier.testTag("create_project_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Create Project")
                    }
                    OutlinedButton(onClick = {
                        val total = allProjects.sumOf { it.totalCases }.coerceAtLeast(1)
                        val passed = allProjects.sumOf { it.passedCases }
                        val failed = allProjects.sumOf { it.failedCases }
                        val blocked = allProjects.sumOf { it.blockedCases }
                        val passRate = (passed * 100.0) / total
                        reportText = """
                            === QA LAB TEST EXECUTION REPORT ===
                            Projects Tracked: ${allProjects.size}
                            User Authored Cases: ${testCases.size}
                            Total Suite Cases: $total
                            Passed: $passed (${String.format("%.1f", passRate)}%)
                            Failed: $failed
                            Blocked: $blocked
                            Release Gate Recommendation: ${if (failed > 0) "HOLD — Resolve $failed open failures" else "GO FOR RELEASE"}
                        """.trimIndent()
                    }) {
                        Icon(Icons.Filled.Summarize, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Report")
                    }
                }
            }
        }

        if (reportText != null) {
            item {
                QaSectionCard(title = "Generated Test Execution Report") {
                    MonoCodeBlock(code = reportText!!)
                }
            }
        }

        items(allProjects, key = { it.id + it.name }) { proj ->
            val coverage = if (proj.totalCases <= 0) 0f else ((proj.passedCases + proj.failedCases).toFloat() / proj.totalCases.toFloat()).coerceIn(0f, 1f)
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
                        Column(modifier = Modifier.weight(1f)) {
                            Text(proj.name, style = MaterialTheme.typography.titleMedium)
                            Text("${proj.domain} · ${proj.suiteCount} Suites", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        QaStatusBadge("${(coverage * 100).toInt()}% Covered", QaPrimary)
                    }
                    Text(proj.planSummary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    LinearProgressIndicator(
                        progress = { coverage },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = QaSuccess,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        QaStatusBadge("Total ${proj.totalCases}", QaPrimary)
                        QaStatusBadge("Pass ${proj.passedCases}", QaSuccess)
                        QaStatusBadge("Fail ${proj.failedCases}", QaError)
                        QaStatusBadge("Block ${proj.blockedCases}", QaWarning)
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }
}
