package com.example.engine

import com.example.data.model.ApiAuthType
import com.example.data.model.HttpMethodType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okio.ByteString.Companion.encodeUtf8
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class AssertionCheckResult(
    val name: String,
    val passed: Boolean,
    val detail: String
)

data class ApiExecutionResult(
    val statusCode: Int,
    val statusMessage: String,
    val responseTimeMs: Long,
    val responseSizeBytes: Int,
    val responseHeaders: Map<String, String>,
    val formattedBody: String,
    val rawBody: String,
    val isSimulatedLocalBackend: Boolean,
    val resolvedUrl: String,
    val assertions: List<AssertionCheckResult>,
    val errorMessage: String? = null
)

class ApiTestExecutor(private val mockServer: LocalMockApiServer) {
    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    fun resolveVariables(input: String, envVars: Map<String, String>): String {
        var result = input
        val merged = envVars + ("baseUrl" to mockServer.baseUrl)
        merged.forEach { (k, v) ->
            result = result.replace("{{$k}}", v)
        }
        return result
    }

    fun formatJson(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ""
        return try {
            val formatted = when {
                trimmed.startsWith("{") -> JSONObject(trimmed).toString(2)
                trimmed.startsWith("[") -> JSONArray(trimmed).toString(2)
                else -> raw
            }
            formatted ?: raw
        } catch (_: Throwable) {
            raw
        }
    }

    suspend fun execute(
        method: HttpMethodType,
        urlInput: String,
        queryParamsText: String,
        headersText: String,
        authType: ApiAuthType,
        authValue: String,
        bodyText: String,
        testScript: String,
        envVars: Map<String, String>
    ): ApiExecutionResult = withContext(Dispatchers.IO) {
        mockServer.startIfNeeded()
        val baseResolved = resolveVariables(urlInput.trim(), envVars)
        val qpLines = resolveVariables(queryParamsText, envVars)
            .lines()
            .mapNotNull { line ->
                val parts = line.split("=", limit = 2)
                if (parts.size == 2 && parts[0].isNotBlank()) {
                    "${parts[0].trim()}=${parts[1].trim()}"
                } else null
            }
        val finalUrl = if (qpLines.isEmpty()) baseResolved else {
            val sep = if (baseResolved.contains("?")) "&" else "?"
            baseResolved + sep + qpLines.joinToString("&")
        }

        val isLocal = finalUrl.startsWith("http://127.0.0.1") || finalUrl.startsWith("http://localhost")
        val builder = Request.Builder().url(finalUrl)

        resolveVariables(headersText, envVars).lines().forEach { line ->
            val idx = line.indexOf(':')
            if (idx > 0) {
                val k = line.substring(0, idx).trim()
                val v = line.substring(idx + 1).trim()
                if (k.isNotBlank()) builder.addHeader(k, v)
            }
        }

        val resolvedAuth = resolveVariables(authValue.trim(), envVars)
        when (authType) {
            ApiAuthType.NONE -> Unit
            ApiAuthType.BASIC -> {
                val encoded = resolvedAuth.encodeUtf8().base64()
                builder.addHeader("Authorization", "Basic $encoded")
            }
            ApiAuthType.BEARER -> {
                if (resolvedAuth.isNotBlank()) builder.addHeader("Authorization", "Bearer $resolvedAuth")
            }
            ApiAuthType.API_KEY -> {
                if (resolvedAuth.isNotBlank()) builder.addHeader("x-api-key", resolvedAuth)
            }
        }

        val resolvedBody = resolveVariables(bodyText, envVars)
        val mediaType = "application/json; charset=utf-8".toMediaType()
        when (method) {
            HttpMethodType.GET -> builder.get()
            HttpMethodType.DELETE -> {
                if (resolvedBody.isNotBlank()) builder.delete(resolvedBody.toRequestBody(mediaType))
                else builder.delete()
            }
            HttpMethodType.POST -> builder.post(resolvedBody.toRequestBody(mediaType))
            HttpMethodType.PUT -> builder.put(resolvedBody.toRequestBody(mediaType))
            HttpMethodType.PATCH -> builder.patch(resolvedBody.toRequestBody(mediaType))
        }

        val startNanos = System.nanoTime()
        try {
            client.newCall(builder.build()).execute().use { response ->
                val rawBody = response.body?.string().orEmpty()
                val elapsedMs = ((System.nanoTime() - startNanos) / 1_000_000L).coerceAtLeast(1L)
                val headerMap = linkedMapOf<String, String>()
                for (i in 0 until response.headers.size) {
                    headerMap[response.headers.name(i)] = response.headers.value(i)
                }
                val formatted = formatJson(rawBody)
                val assertions = evaluateAssertions(
                    script = testScript,
                    statusCode = response.code,
                    responseTimeMs = elapsedMs,
                    rawBody = rawBody
                )
                ApiExecutionResult(
                    statusCode = response.code,
                    statusMessage = response.message,
                    responseTimeMs = elapsedMs,
                    responseSizeBytes = rawBody.toByteArray(Charsets.UTF_8).size,
                    responseHeaders = headerMap,
                    formattedBody = formatted,
                    rawBody = rawBody,
                    isSimulatedLocalBackend = isLocal,
                    resolvedUrl = finalUrl,
                    assertions = assertions
                )
            }
        } catch (e: Exception) {
            val elapsedMs = ((System.nanoTime() - startNanos) / 1_000_000L).coerceAtLeast(1L)
            ApiExecutionResult(
                statusCode = 0,
                statusMessage = "Request Failed",
                responseTimeMs = elapsedMs,
                responseSizeBytes = 0,
                responseHeaders = emptyMap(),
                formattedBody = "",
                rawBody = "",
                isSimulatedLocalBackend = isLocal,
                resolvedUrl = finalUrl,
                assertions = listOf(
                    AssertionCheckResult("HTTP Transport", false, e.localizedMessage ?: "Network error")
                ),
                errorMessage = e.localizedMessage ?: "Network error"
            )
        }
    }

    fun evaluateAssertions(
        script: String,
        statusCode: Int,
        responseTimeMs: Long,
        rawBody: String
    ): List<AssertionCheckResult> {
        val results = mutableListOf<AssertionCheckResult>()
        val isValidJson = try {
            val t = rawBody.trim()
            (t.startsWith("{") && JSONObject(t).length() >= 0) ||
                (t.startsWith("[") && JSONArray(t).length() >= 0)
        } catch (_: Exception) {
            false
        }

        val lines = script.lines().map { it.trim() }.filter { it.isNotEmpty() && !it.startsWith("//") }
        for (line in lines) {
            // Support status checks: expect(status).toBe(200) or status == 200
            val statusRegex = Regex("""(?:expect\(status\)\.toBe|status\s*==\s*|pm\.response\.to\.have\.status)\(?\s*(\d{3})""")
            statusRegex.find(line)?.let { m ->
                val expected = m.groupValues[1].toInt()
                results.add(
                    AssertionCheckResult(
                        name = "Status code equals $expected",
                        passed = statusCode == expected,
                        detail = "Expected $expected, got $statusCode"
                    )
                )
            }

            // Support response time checks: responseTime < 500
            val timeRegex = Regex("""responseTime\s*<\s*(\d+)""")
            timeRegex.find(line)?.let { m ->
                val maxMs = m.groupValues[1].toLong()
                results.add(
                    AssertionCheckResult(
                        name = "Response time < ${maxMs}ms",
                        passed = responseTimeMs < maxMs,
                        detail = "Measured ${responseTimeMs}ms"
                    )
                )
            }

            // Support valid JSON check: isValidJson
            if (line.contains("isValidJson", ignoreCase = true) || line.contains("to.be.json", ignoreCase = true)) {
                results.add(
                    AssertionCheckResult(
                        name = "Response body is valid JSON",
                        passed = isValidJson,
                        detail = if (isValidJson) "Valid JSON structure" else "Invalid JSON payload"
                    )
                )
            }

            // Support body key / substring check: body.contains("users")
            val containsRegex = Regex("""body\.contains\(["']([^"']+)["']\)""")
            containsRegex.find(line)?.let { m ->
                val needle = m.groupValues[1]
                val ok = rawBody.contains(needle)
                results.add(
                    AssertionCheckResult(
                        name = "Response contains '$needle'",
                        passed = ok,
                        detail = if (ok) "Found '$needle'" else "Missing '$needle'"
                    )
                )
            }

            // Support field equals: field("status") == "healthy"
            val fieldRegex = Regex("""field\(["']([^"']+)["']\)\s*==\s*["']([^"']+)["']""")
            fieldRegex.find(line)?.let { m ->
                val key = m.groupValues[1]
                val expected = m.groupValues[2]
                val actual = try {
                    JSONObject(rawBody).optString(key, "<missing>")
                } catch (_: Exception) {
                    "<non-json>"
                }
                results.add(
                    AssertionCheckResult(
                        name = "Field '$key' == '$expected'",
                        passed = actual == expected,
                        detail = "Actual value: '$actual'"
                    )
                )
            }
        }
        return results
    }
}
