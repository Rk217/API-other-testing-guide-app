package com.example.engine

import com.example.data.model.ApiAuthType
import com.example.data.model.BugReportRecord
import com.example.data.model.HttpMethodType
import com.example.data.model.TestCaseRecord

data class GeneratedTestInputCase(
    val category: String,
    val label: String,
    val value: String,
    val expectedBehavior: String
)

data class ContractDiffFinding(
    val path: String,
    val severity: String, // ERROR or WARN
    val message: String
)

data class SchemaDiffResult(
    val isMatch: Boolean,
    val checkedKeys: Int,
    val findings: List<ContractDiffFinding>
)

data class PairwiseRow(
    val index: Int,
    val values: List<String>
)

data class PairwiseMatrixResult(
    val headers: List<String>,
    val rows: List<PairwiseRow>,
    val fullCombinations: Int,
    val reductionPercent: Int
)

data class LocatorQualityScore(
    val score: Int,
    val rating: String,
    val advice: String
)

data class QualityGateReport(
    val decision: String, // GO, CONDITIONAL, NO-GO
    val passRatePercent: Double,
    val openCriticalBugs: Int,
    val openHighBugs: Int,
    val blockers: List<String>,
    val summary: String
)

object AdvancedQaToolsEngine {

    enum class BoundaryFieldType(val label: String) {
        NUMERIC_RANGE("Numeric Range (min..max)"),
        EMAIL("Email Address"),
        PASSWORD("Password Policy"),
        SECURITY_PROBE("OWASP SQLi / XSS Probes")
    }

    fun generateBoundaryAndEdgeCases(
        fieldType: BoundaryFieldType,
        minVal: Int = 1,
        maxVal: Int = 99
    ): List<GeneratedTestInputCase> = when (fieldType) {
        BoundaryFieldType.NUMERIC_RANGE -> {
            val safeMin = minVal.coerceAtMost(maxVal)
            val safeMax = maxVal.coerceAtLeast(safeMin)
            val mid = (safeMin + safeMax) / 2
            listOf(
                GeneratedTestInputCase("BVA (min - 1)", "Below minimum", "${safeMin - 1}", "Reject with lower-bound validation error"),
                GeneratedTestInputCase("BVA (min)", "Exact minimum", "$safeMin", "Accept valid lower boundary"),
                GeneratedTestInputCase("Nominal", "Mid-range valid", "$mid", "Accept standard valid input"),
                GeneratedTestInputCase("BVA (max)", "Exact maximum", "$safeMax", "Accept valid upper boundary"),
                GeneratedTestInputCase("BVA (max + 1)", "Above maximum", "${safeMax + 1}", "Reject with upper-bound validation error"),
                GeneratedTestInputCase("Negative", "Non-numeric / empty", "abc", "Reject malformed numeric input safely")
            )
        }
        BoundaryFieldType.EMAIL -> listOf(
            GeneratedTestInputCase("Valid", "Standard email", "qa.engineer@qalab.dev", "Accept valid email format"),
            GeneratedTestInputCase("Valid Edge", "Plus addressing", "qa+regression01@sub.qalab.dev", "Accept RFC-compliant '+' tag"),
            GeneratedTestInputCase("Invalid", "Missing @ symbol", "qa.engineer.qalab.dev", "Reject with email format error"),
            GeneratedTestInputCase("Invalid", "Missing domain TLD", "qa@localhost", "Reject or enforce domain policy"),
            GeneratedTestInputCase("Boundary", "Leading/trailing spaces", "  qa@qalab.dev  ", "Trim whitespace or validate cleanly"),
            GeneratedTestInputCase("Negative", "Blank string", "", "Reject with required-field prompt")
        )
        BoundaryFieldType.PASSWORD -> listOf(
            GeneratedTestInputCase("BVA (7 chars)", "Just below min length", "Test@12", "Reject (< 8 characters)"),
            GeneratedTestInputCase("BVA (8 chars)", "Minimum valid length", "Test@123", "Accept valid strong password"),
            GeneratedTestInputCase("Negative", "Missing special/digit", "passwordonly", "Reject weak password"),
            GeneratedTestInputCase("Edge", "Unicode & spaces", "P@ss word 2026!", "Verify UTF-8 hashing preserves spaces"),
            GeneratedTestInputCase("Negative", "Whitespace only", "        ", "Reject blank/whitespace password")
        )
        BoundaryFieldType.SECURITY_PROBE -> listOf(
            GeneratedTestInputCase("SQL Injection", "Classic auth bypass probe", "' OR '1'='1' --", "Must be escaped/parameterized; never bypass auth"),
            GeneratedTestInputCase("SQL Injection", "Union table probe", "1 UNION SELECT * FROM users--", "Must not expose raw DB rows or SQL stack trace"),
            GeneratedTestInputCase("XSS Probe", "Script tag payload", "<script>alert('xss')</script>", "Must be HTML-encoded, never executed"),
            GeneratedTestInputCase("XSS Probe", "Event handler attribute", "\" onerror=\"alert(1)", "Must sanitize DOM attribute output"),
            GeneratedTestInputCase("Path Traversal", "File path probe", "../../etc/passwd", "Must reject or normalize relative segments")
        )
    }

    fun generatePairwiseMatrix(
        factorAName: String,
        factorAValues: List<String>,
        factorBName: String,
        factorBValues: List<String>,
        factorCName: String,
        factorCValues: List<String>
    ): PairwiseMatrixResult {
        val a = factorAValues.ifEmpty { listOf("Chrome", "Firefox") }
        val b = factorBValues.ifEmpty { listOf("LoggedIn", "Guest") }
        val c = factorCValues.ifEmpty { listOf("WiFi", "Offline") }

        val fullCount = a.size * b.size * c.size
        // Deterministic all-pairs coverage generator across 3 factors
        val selected = mutableListOf<List<String>>()
        val coveredAB = mutableSetOf<Pair<String, String>>()
        val coveredAC = mutableSetOf<Pair<String, String>>()
        val coveredBC = mutableSetOf<Pair<String, String>>()

        for (va in a) {
            for (vb in b) {
                for (vc in c) {
                    val ab = va to vb
                    val ac = va to vc
                    val bc = vb to vc
                    if (ab !in coveredAB || ac !in coveredAC || bc !in coveredBC) {
                        selected.add(listOf(va, vb, vc))
                        coveredAB.add(ab)
                        coveredAC.add(ac)
                        coveredBC.add(bc)
                    }
                }
            }
        }
        val reduction = if (fullCount > 0) (((fullCount - selected.size).toDouble() / fullCount) * 100.0).toInt().coerceAtLeast(0) else 0
        return PairwiseMatrixResult(
            headers = listOf(factorAName.ifBlank { "Browser" }, factorBName.ifBlank { "Auth" }, factorCName.ifBlank { "Network" }),
            rows = selected.mapIndexed { idx, vals -> PairwiseRow(idx + 1, vals) },
            fullCombinations = fullCount,
            reductionPercent = reduction
        )
    }

    fun diffJsonContract(expectedJson: String, actualJson: String): SchemaDiffResult {
        val expectedFields = parseTopLevelJsonTypes(expectedJson)
        val actualFields = parseTopLevelJsonTypes(actualJson)
        if (expectedFields.isEmpty()) {
            return SchemaDiffResult(
                isMatch = false,
                checkedKeys = 0,
                findings = listOf(ContractDiffFinding("$", "ERROR", "Expected contract must be a valid JSON object with keys."))
            )
        }
        if (actualFields.isEmpty()) {
            return SchemaDiffResult(
                isMatch = false,
                checkedKeys = expectedFields.size,
                findings = listOf(ContractDiffFinding("$", "ERROR", "Actual response is not a valid JSON object."))
            )
        }

        val findings = mutableListOf<ContractDiffFinding>()
        expectedFields.forEach { (key, expectedType) ->
            val actualType = actualFields[key]
            when {
                actualType == null -> findings.add(
                    ContractDiffFinding("$.$key", "ERROR", "Missing required key '$key' (expected $expectedType)")
                )
                actualType != expectedType -> findings.add(
                    ContractDiffFinding("$.$key", "ERROR", "Type mismatch on '$key': expected $expectedType, got $actualType")
                )
            }
        }
        actualFields.keys.filter { it !in expectedFields }.forEach { extraKey ->
            findings.add(
                ContractDiffFinding("$.$extraKey", "WARN", "Undocumented extra key '$extraKey' (${actualFields[extraKey]}) present in response")
            )
        }
        val hasErrors = findings.any { it.severity == "ERROR" }
        return SchemaDiffResult(
            isMatch = !hasErrors,
            checkedKeys = expectedFields.size,
            findings = findings
        )
    }

    private fun parseTopLevelJsonTypes(json: String): Map<String, String> {
        val trimmed = json.trim()
        if (!trimmed.startsWith("{") || !trimmed.endsWith("}")) return emptyMap()
        val inner = trimmed.substring(1, trimmed.length - 1).trim()
        if (inner.isEmpty()) return emptyMap()

        val result = linkedMapOf<String, String>()
        var i = 0
        while (i < inner.length) {
            while (i < inner.length && (inner[i].isWhitespace() || inner[i] == ',')) i++
            if (i >= inner.length || inner[i] != '"') break
            val keyEnd = inner.indexOf('"', i + 1)
            if (keyEnd < 0) break
            val key = inner.substring(i + 1, keyEnd)
            i = keyEnd + 1
            while (i < inner.length && inner[i] != ':') i++
            if (i >= inner.length) break
            i++ // skip ':'
            while (i < inner.length && inner[i].isWhitespace()) i++
            if (i >= inner.length) break

            val (typeName, nextIndex) = readJsonValueType(inner, i)
            result[key] = typeName
            i = nextIndex
        }
        return result
    }

    private fun readJsonValueType(src: String, start: Int): Pair<String, Int> {
        val ch = src[start]
        return when {
            ch == '"' -> {
                var j = start + 1
                while (j < src.length) {
                    if (src[j] == '"' && src[j - 1] != '\\') break
                    j++
                }
                "String" to (j + 1).coerceAtMost(src.length)
            }
            ch == '{' || ch == '[' -> {
                val close = if (ch == '{') '}' else ']'
                var depth = 0
                var inStr = false
                var j = start
                while (j < src.length) {
                    val c = src[j]
                    if (c == '"' && (j == 0 || src[j - 1] != '\\')) inStr = !inStr
                    if (!inStr) {
                        if (c == ch) depth++
                        else if (c == close) {
                            depth--
                            if (depth == 0) { j++; break }
                        }
                    }
                    j++
                }
                (if (ch == '{') "Object" else "Array") to j
            }
            else -> {
                var j = start
                while (j < src.length && src[j] != ',' && src[j] != '\n') j++
                val token = src.substring(start, j).trim()
                val type = when {
                    token == "true" || token == "false" -> "Boolean"
                    token == "null" -> "Null"
                    token.toDoubleOrNull() != null -> "Number"
                    else -> "Unknown"
                }
                type to j
            }
        }
    }

    fun scoreLocatorResilience(selector: String): LocatorQualityScore {
        val q = selector.trim()
        return when {
            q.isEmpty() -> LocatorQualityScore(0, "NONE", "Enter a CSS, XPath, or data-testid selector.")
            q.contains("data-testid") -> LocatorQualityScore(98, "EXCELLENT", "Dedicated test hooks survive CSS and layout refactors.")
            q.startsWith("#") || q.contains("By.id") -> LocatorQualityScore(90, "HIGH", "Semantic IDs are fast and stable across releases.")
            q.contains("[@id=") || q.contains("[@data-testid=") -> LocatorQualityScore(85, "GOOD", "Attribute-anchored XPath avoids fragile DOM hierarchy coupling.")
            q.startsWith(".") -> LocatorQualityScore(65, "MODERATE", "CSS classes can change during styling updates; prefer data-testid.")
            q.startsWith("//") -> LocatorQualityScore(48, "FRAGILE", "Structural XPaths break easily if wrapper elements are added.")
            else -> LocatorQualityScore(55, "MODERATE", "Prefer explicit [data-testid='...'] or #id selectors.")
        }
    }

    fun buildCurlCommand(
        method: HttpMethodType,
        url: String,
        headersText: String,
        authType: ApiAuthType,
        authValue: String,
        bodyText: String,
        envVars: Map<String, String>
    ): String {
        var resolvedUrl = url.trim()
        var resolvedAuth = authValue.trim()
        var resolvedBody = bodyText
        envVars.forEach { (k, v) ->
            resolvedUrl = resolvedUrl.replace("{{$k}}", v)
            resolvedAuth = resolvedAuth.replace("{{$k}}", v)
            resolvedBody = resolvedBody.replace("{{$k}}", v)
        }
        val sb = StringBuilder("curl -X ${method.name} \"$resolvedUrl\"")
        headersText.lines().map { it.trim() }.filter { it.contains(":") }.forEach { line ->
            sb.append(" \\\n  -H \"${line.replace("\"", "\\\"")}\"")
        }
        when (authType) {
            ApiAuthType.BEARER -> if (resolvedAuth.isNotBlank()) sb.append(" \\\n  -H \"Authorization: Bearer $resolvedAuth\"")
            ApiAuthType.API_KEY -> if (resolvedAuth.isNotBlank()) sb.append(" \\\n  -H \"X-API-Key: $resolvedAuth\"")
            ApiAuthType.BASIC -> if (resolvedAuth.isNotBlank()) sb.append(" \\\n  -u \"$resolvedAuth\"")
            ApiAuthType.NONE -> {}
        }
        if (method in listOf(HttpMethodType.POST, HttpMethodType.PUT, HttpMethodType.PATCH) && resolvedBody.isNotBlank()) {
            val compactBody = resolvedBody.replace("\n", " ").replace("'", "\\'")
            sb.append(" \\\n  -d '$compactBody'")
        }
        return sb.toString()
    }

    fun evaluateQualityGate(
        testCases: List<TestCaseRecord>,
        bugs: List<BugReportRecord>,
        minPassRatePercent: Double = 85.0,
        maxOpenCritical: Int = 0
    ): QualityGateReport {
        val total = testCases.size
        val passed = testCases.count { it.status == "PASS" }
        val passRate = if (total == 0) 100.0 else (passed.toDouble() / total.toDouble()) * 100.0
        val activeBugs = bugs.filter { it.status !in listOf("FIXED", "CLOSED") }
        val openCritical = activeBugs.count { it.severity == "CRITICAL" }
        val openHigh = activeBugs.count { it.severity == "HIGH" }

        val blockers = mutableListOf<String>()
        if (openCritical > maxOpenCritical) {
            blockers.add("$openCritical open CRITICAL defect(s) exceed threshold ($maxOpenCritical)")
        }
        if (total > 0 && passRate < minPassRatePercent) {
            blockers.add("Test pass rate ${String.format("%.1f", passRate)}% is below required ${String.format("%.0f", minPassRatePercent)}%")
        }
        val blockedCount = testCases.count { it.status == "BLOCKED" }
        if (blockedCount > 0) {
            blockers.add("$blockedCount blocked test case(s) require environment triage")
        }

        val decision = when {
            openCritical > maxOpenCritical || (total > 0 && passRate < minPassRatePercent - 15.0) -> "NO-GO"
            blockers.isNotEmpty() || openHigh > 2 -> "CONDITIONAL"
            else -> "GO"
        }
        val summary = when (decision) {
            "GO" -> "Release exit criteria satisfied. Safe to promote build to staging/production."
            "CONDITIONAL" -> "Minor quality risks detected. Review high defects or blocked tests before release."
            else -> "Release blocked by quality gate violations. Resolve critical bugs and re-run suite."
        }
        return QualityGateReport(
            decision = decision,
            passRatePercent = passRate,
            openCriticalBugs = openCritical,
            openHighBugs = openHigh,
            blockers = blockers,
            summary = summary
        )
    }
}
