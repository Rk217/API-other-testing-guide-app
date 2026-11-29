package com.example.engine

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.Collections
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

data class PerformanceTestResult(
    val modeLabel: String,
    val endpoint: String,
    val virtualUsers: Int,
    val totalRequests: Int,
    val durationMs: Long,
    val avgLatencyMs: Double,
    val minLatencyMs: Long,
    val maxLatencyMs: Long,
    val p95LatencyMs: Long,
    val throughputRps: Double,
    val errorPercent: Double,
    val latencySamplesMs: List<Long>,
    val isLiveLocalMeasurement: Boolean
)

class PerformanceRunnerEngine(private val mockServer: LocalMockApiServer) {
    private val client = OkHttpClient.Builder()
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(5, TimeUnit.SECONDS)
        .build()

    suspend fun runLoadTest(
        virtualUsers: Int,
        requestsPerUser: Int,
        endpointPath: String,
        isStressMode: Boolean
    ): PerformanceTestResult = withContext(Dispatchers.IO) {
        mockServer.startIfNeeded()
        val safeVus = virtualUsers.coerceIn(1, 25)
        val safeReqs = requestsPerUser.coerceIn(1, 30)
        val cleanPath = if (endpointPath.startsWith("/")) endpointPath else "/$endpointPath"
        val targetUrl = "${mockServer.baseUrl}$cleanPath"

        val latencies = Collections.synchronizedList(mutableListOf<Long>())
        var errorCount = 0
        val errorLock = Any()
        val testStartNs = System.nanoTime()

        val jobs = (1..safeVus).map { vuIndex ->
            async(Dispatchers.IO) {
                for (i in 1..safeReqs) {
                    val reqStartNs = System.nanoTime()
                    try {
                        val req = Request.Builder().url(targetUrl).get().build()
                        client.newCall(req).execute().use { resp ->
                            resp.body?.string()
                            if (!resp.isSuccessful) {
                                synchronized(errorLock) { errorCount++ }
                            }
                        }
                    } catch (_: Exception) {
                        synchronized(errorLock) { errorCount++ }
                    } finally {
                        val ms = ((System.nanoTime() - reqStartNs) / 1_000_000L).coerceAtLeast(1L)
                        latencies.add(ms)
                    }
                    if (!isStressMode && i < safeReqs && vuIndex % 2 == 0) {
                        kotlinx.coroutines.delay(5)
                    }
                }
            }
        }
        jobs.awaitAll()

        val totalDurationMs = ((System.nanoTime() - testStartNs) / 1_000_000L).coerceAtLeast(1L)
        val sorted = latencies.sorted()
        val totalCount = latencies.size.coerceAtLeast(1)
        val avg = latencies.average()
        val min = sorted.firstOrNull() ?: 0L
        val max = sorted.lastOrNull() ?: 0L
        val p95Index = ((sorted.size - 1) * 0.95).roundToInt().coerceIn(0, sorted.lastIndex.coerceAtLeast(0))
        val p95 = sorted.getOrElse(p95Index) { 0L }
        val rps = (totalCount * 1000.0) / totalDurationMs.toDouble()
        val errPct = (errorCount * 100.0) / totalCount.toDouble()

        PerformanceTestResult(
            modeLabel = if (isStressMode) "Stress Test (Burst Concurrency)" else "Load Test (Steady Concurrency)",
            endpoint = targetUrl,
            virtualUsers = safeVus,
            totalRequests = totalCount,
            durationMs = totalDurationMs,
            avgLatencyMs = avg,
            minLatencyMs = min,
            maxLatencyMs = max,
            p95LatencyMs = p95,
            throughputRps = rps,
            errorPercent = errPct,
            latencySamplesMs = latencies.toList().takeLast(30),
            isLiveLocalMeasurement = true
        )
    }
}
