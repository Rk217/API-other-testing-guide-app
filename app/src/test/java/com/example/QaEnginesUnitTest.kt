package com.example

import com.example.data.model.ApiAuthType
import com.example.data.model.AutomationFramework
import com.example.data.model.BugPriority
import com.example.data.model.BugSeverity
import com.example.data.model.HttpMethodType
import com.example.data.model.calculateQaLevel
import com.example.engine.ApiTestExecutor
import com.example.engine.AutomationRunnerEngine
import com.example.engine.BugReportEvaluator
import com.example.engine.LocalMockApiServer
import com.example.engine.PerformanceRunnerEngine
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class QaEnginesUnitTest {

    @Test
    fun `local mock api server and executor handle CRUD and assertions`() = runBlocking {
        val server = LocalMockApiServer()
        val executor = ApiTestExecutor(server)

        // GET /api/users
        val getRes = executor.execute(
            method = HttpMethodType.GET,
            urlInput = "{{baseUrl}}/api/users",
            queryParamsText = "",
            headersText = "Accept: application/json",
            authType = ApiAuthType.NONE,
            authValue = "",
            bodyText = "",
            testScript = "expect(status).toBe(200)\nresponseTime < 2000\nbody.contains(\"users\")",
            envVars = emptyMap()
        )
        assertEquals(200, getRes.statusCode)
        assertTrue(getRes.isSimulatedLocalBackend)
        assertTrue(getRes.assertions.all { it.passed })

        // Unauthorized GET /api/orders returns 401
        val unauthOrder = executor.execute(
            method = HttpMethodType.GET,
            urlInput = "{{baseUrl}}/api/orders",
            queryParamsText = "",
            headersText = "",
            authType = ApiAuthType.NONE,
            authValue = "",
            bodyText = "",
            testScript = "expect(status).toBe(401)",
            envVars = emptyMap()
        )
        assertEquals(401, unauthOrder.statusCode)
        assertTrue(unauthOrder.assertions.all { it.passed })

        // Authorized GET /api/orders returns 200
        val authOrder = executor.execute(
            method = HttpMethodType.GET,
            urlInput = "{{baseUrl}}/api/orders",
            queryParamsText = "",
            headersText = "",
            authType = ApiAuthType.BEARER,
            authValue = "qalab_bearer_token_94f1a",
            bodyText = "",
            testScript = "expect(status).toBe(200)\nbody.contains(\"orders\")",
            envVars = emptyMap()
        )
        assertEquals(200, authOrder.statusCode)
        assertTrue(authOrder.assertions.all { it.passed })
    }

    @Test
    fun `performance runner executes concurrent requests against local mock server`() = runBlocking {
        val server = LocalMockApiServer()
        val perf = PerformanceRunnerEngine(server)
        val result = perf.runLoadTest(
            virtualUsers = 3,
            requestsPerUser = 4,
            endpointPath = "/api/health",
            isStressMode = false
        )
        assertEquals(12, result.totalRequests)
        assertEquals(0.0, result.errorPercent, 0.01)
        assertTrue(result.throughputRps > 0.0)
        assertTrue(result.isLiveLocalMeasurement)
    }

    @Test
    fun `automation runner passes valid playwright script and fails broken locator`() {
        val engine = AutomationRunnerEngine()
        val okReport = engine.executeScript(
            AutomationFramework.PLAYWRIGHT,
            engine.defaultTemplate(AutomationFramework.PLAYWRIGHT)
        )
        assertTrue(okReport.passed)
        assertTrue(okReport.finalUrl.contains("dashboard"))

        val failReport = engine.executeScript(
            AutomationFramework.PLAYWRIGHT,
            engine.defaultTemplate(AutomationFramework.PLAYWRIGHT).replace("#login-button", "#missing")
        )
        assertFalse(failReport.passed)
    }

    @Test
    fun `bug evaluator and qa level progression compute accurately`() {
        val eval = BugReportEvaluator.evaluate(
            title = "Login portal accepts blank password",
            description = "Submitting valid email with empty password logs the user in.",
            steps = "1. Open Login\n2. Enter email\n3. Tap Sign In",
            expected = "Validation error displayed for empty password",
            actual = "User was logged into dashboard",
            environment = "QA Lab Android 15",
            severity = BugSeverity.CRITICAL,
            priority = BugPriority.P0
        )
        assertTrue(eval.score >= 90)
        assertEquals(1, calculateQaLevel(0).level)
        assertEquals(3, calculateQaLevel(450).level)
        assertEquals(6, calculateQaLevel(2000).level)
    }

    @Test
    fun `selenium presets pass with By_id By_xpath WebDriverWait and error banner checks`() {
        val engine = AutomationRunnerEngine()
        val seleniumPresets = engine.presetsFor(AutomationFramework.SELENIUM)
        assertEquals(3, seleniumPresets.size)
        seleniumPresets.forEach { preset ->
            val report = engine.executeScript(AutomationFramework.SELENIUM, preset.code)
            assertTrue("Preset ${preset.id} failed: ${report.hint}", report.passed)
        }
        assertTrue(com.example.data.model.QaCurriculumCatalog.testingTypes.any { it.openSelenium })
    }

    @Test
    fun `advanced qa tools engine and step by step playbooks work accurately`() {
        // BVA
        val bva = com.example.engine.AdvancedQaToolsEngine.generateBoundaryAndEdgeCases(
            com.example.engine.AdvancedQaToolsEngine.BoundaryFieldType.NUMERIC_RANGE,
            minVal = 1,
            maxVal = 99
        )
        assertEquals(listOf("0", "1", "50", "99", "100", "abc"), bva.map { it.value })

        // Schema Diff
        val diff = com.example.engine.AdvancedQaToolsEngine.diffJsonContract(
            expectedJson = """{"id": 1, "name": "Ada", "role": "QA"}""",
            actualJson = """{"id": "1", "name": "Ada", "extra": true}"""
        )
        assertFalse(diff.isMatch)
        assertTrue(diff.findings.any { it.path == "$.role" && it.severity == "ERROR" })
        assertTrue(diff.findings.any { it.path == "$.id" && it.severity == "ERROR" })
        assertTrue(diff.findings.any { it.path == "$.extra" && it.severity == "WARN" })

        // Pairwise reduction
        val matrix = com.example.engine.AdvancedQaToolsEngine.generatePairwiseMatrix(
            "Browser", listOf("Chrome", "Firefox", "Safari"),
            "Auth", listOf("LoggedIn", "Guest", "Admin"),
            "Network", listOf("WiFi", "4G", "Offline")
        )
        assertEquals(27, matrix.fullCombinations)
        assertTrue(matrix.rows.size < 27)
        assertTrue(matrix.reductionPercent > 0)

        // Locator resilience + cURL
        assertTrue(com.example.engine.AdvancedQaToolsEngine.scoreLocatorResilience("[data-testid='add-to-cart']").score >= 95)
        val curl = com.example.engine.AdvancedQaToolsEngine.buildCurlCommand(
            method = HttpMethodType.POST,
            url = "{{baseUrl}}/api/users",
            headersText = "Content-Type: application/json",
            authType = ApiAuthType.BEARER,
            authValue = "{{token}}",
            bodyText = """{"name":"Ada"}""",
            envVars = mapOf("baseUrl" to "http://127.0.0.1:8080", "token" to "abc123")
        )
        assertTrue(curl.contains("http://127.0.0.1:8080/api/users"))
        assertTrue(curl.contains("Authorization: Bearer abc123"))

        // Step-by-step playbooks completeness
        val playbooks = com.example.data.model.QaCurriculumCatalog.testingTypes
        assertTrue(playbooks.size >= 10)
        assertTrue(playbooks.all { it.howItWorks.isNotBlank() && it.stepByStepProcess.size >= 4 && it.exitCriteria.isNotBlank() })
    }
}
