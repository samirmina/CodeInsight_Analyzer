package com.codeinsight.analyzer.ai

import com.codeinsight.analyzer.model.AIExplanation
import com.codeinsight.analyzer.model.AnalysisReport
import com.codeinsight.analyzer.model.QualityFinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Default implementation of AI engine (placeholder without actual LLM).
 */
class ExplanationGenerator(
    private val config: LLMConfig? = null
) : AIEngine {

    override suspend fun explain_finding(finding: QualityFinding): AIExplanation? {
        if (!check_availability()) return null

        return withContext(Dispatchers.IO) {
            // Placeholder implementation - would call LLM in production
            AIExplanation(
                elementId = finding.elementId ?: "unknown",
                elementName = finding.elementName ?: finding.ruleName,
                elementType = finding.category.name,
                explanation = generate_simple_explanation(finding),
                summary = "Issue: ${finding.message}",
                generatedAt = System.currentTimeMillis()
            )
        }
    }

    override suspend fun summarize_report(report: AnalysisReport): String {
        if (!check_availability()) return generate_simple_summary(report)

        return withContext(Dispatchers.IO) {
            generate_simple_summary(report)
        }
    }

    override suspend fun recommend_improvements(report: AnalysisReport): List<String> {
        return withContext(Dispatchers.IO) {
            report.findings
                .groupBy { it.category }
                .map { (category, findings) ->
                    "Fix ${findings.size} ${category} issues"
                }
        }
    }

    override fun check_availability(): Boolean = config?.apiKey != null

    private fun generate_simple_explanation(finding: QualityFinding): String {
        return """
            Issue: ${finding.message}

            Problem:
            ${finding.description}

            Suggestion:
            ${finding.suggestion ?: "Review and refactor this code."}

            Severity: ${finding.severity}
            Category: ${finding.category}
        """.trimIndent()
    }

    private fun generate_simple_summary(report: AnalysisReport): String {
        val critical = report.findings.count {
            it.severity == com.codeinsight.analyzer.model.Severity.CRITICAL
        }
        val major = report.findings.count {
            it.severity == com.codeinsight.analyzer.model.Severity.MAJOR
        }

        return """
            Analysis Complete for: ${report.projectName}

            Summary:
            - Files: ${report.summary.totalFiles}
            - Lines of Code: ${report.summary.totalLinesOfCode}
            - Classes: ${report.summary.totalClasses}
            - Methods: ${report.summary.totalMethods}

            Issues Found:
            - Critical: $critical
            - Major: $major
            - Total: ${report.findings.size}

            Priority: ${if (critical > 0) "Address critical issues immediately" else "Review major issues"}
        """.trimIndent()
    }
}
