package com.codeinsight.analyzer.rules.evaluator

import com.codeinsight.analyzer.model.QualityFinding
import com.codeinsight.analyzer.model.Severity

/**
 * Evaluates and aggregates findings from rules.
 */
class RuleEvaluator {
    
    fun evaluate(findings: List<QualityFinding>): EvaluationResult {
        val bySeverity = findings.groupBy { it.severity }
        val byCategory = findings.groupBy { it.category }
        val byFile = findings.groupBy { it.filePath }
        
        return EvaluationResult(
            totalFindings = findings.size,
            criticalCount = bySeverity[Severity.CRITICAL]?.size ?: 0,
            majorCount = bySeverity[Severity.MAJOR]?.size ?: 0,
            minorCount = bySeverity[Severity.MINOR]?.size ?: 0,
            infoCount = bySeverity[Severity.INFO]?.size ?: 0,
            positiveCount = bySeverity[Severity.POSITIVE]?.size ?: 0,
            byCategory = byCategory.mapKeys { it.key.name }.mapValues { it.value.size },
            byFile = byFile.mapValues { it.value.size },
            topIssues = findings
                .filter { it.severity in setOf(Severity.CRITICAL, Severity.MAJOR) }
                .take(10)
        )
    }
}

data class EvaluationResult(
    val totalFindings: Int,
    val criticalCount: Int,
    val majorCount: Int,
    val minorCount: Int,
    val infoCount: Int,
    val positiveCount: Int,
    val byCategory: Map<String, Int>,
    val byFile: Map<String, Int>,
    val topIssues: List<QualityFinding>
)
