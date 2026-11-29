package com.example.engine

import com.example.data.model.BugPriority
import com.example.data.model.BugSeverity

data class BugEvaluationFeedback(
    val score: Long,
    val verdict: String,
    val suggestions: List<String>
)

object BugReportEvaluator {
    fun evaluate(
        title: String,
        description: String,
        steps: String,
        expected: String,
        actual: String,
        environment: String,
        severity: BugSeverity,
        priority: BugPriority
    ): BugEvaluationFeedback {
        var score = 0L
        val tips = mutableListOf<String>()

        if (title.trim().length >= 12) score += 20 else tips.add("Make the title more specific (12+ chars describing symptom + context).")
        if (description.trim().length >= 20) score += 15 else tips.add("Expand the description with impact and observed behavior.")
        if (steps.lines().count { it.isNotBlank() } >= 2 || steps.contains("1.") && steps.contains("2.")) {
            score += 20
        } else {
            tips.add("List at least 2 numbered reproduction steps.")
        }
        if (expected.trim().length >= 10) score += 15 else tips.add("Describe the expected behavior clearly.")
        if (actual.trim().length >= 10 && actual.trim() != expected.trim()) score += 15 else tips.add("Clearly contrast Actual Result against Expected Result.")
        if (environment.trim().length >= 5) score += 10 else tips.add("Include environment details (OS, App version, Simulator/API).")
        val aligned = !((severity == BugSeverity.CRITICAL && priority == BugPriority.P3) || (severity == BugSeverity.LOW && priority == BugPriority.P0))
        if (aligned) score += 5 else tips.add("Review Severity vs Priority alignment.")

        val verdict = when {
            score >= 85 -> "Production-Ready Jira Report"
            score >= 65 -> "Good Report — Minor Polish Needed"
            else -> "Incomplete Report — Needs More Reproduction Detail"
        }
        return BugEvaluationFeedback(score = score.coerceIn(0, 100), verdict = verdict, suggestions = tips)
    }
}
