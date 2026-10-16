package com.codeinsight.analyzer.rules.evaluator

import com.codeinsight.analyzer.model.QualityFinding
import com.codeinsight.analyzer.model.Recommendation
import com.codeinsight.analyzer.model.Priority
import com.codeinsight.analyzer.model.EffortEstimate
import java.util.UUID

/**
 * Aggregates findings into recommendations.
 */
class FindingAggregator {
    
    fun aggregate(findings: List<QualityFinding>): List<Recommendation> {
        // Group findings by category and create recommendations
        val byCategory = findings.groupBy { it.category }
        
        return byCategory.map { (category, categoryFindings) ->
            val criticalCount = categoryFindings.count { 
                it.severity == com.codeinsight.analyzer.model.Severity.CRITICAL 
            }
            val majorCount = categoryFindings.count { 
                it.severity == com.codeinsight.analyzer.model.Severity.MAJOR 
            }
            
            Recommendation(
                id = UUID.randomUUID().toString(),
                title = "Fix ${category} Issues",
                description = "Address ${categoryFindings.size} findings in the ${category} category",
                priority = when {
                    criticalCount > 0 -> Priority.HIGH
                    majorCount > 5 -> Priority.HIGH
                    majorCount > 0 -> Priority.MEDIUM
                    else -> Priority.LOW
                },
                effortEstimate = when {
                    categoryFindings.size > 20 -> EffortEstimate.HIGH
                    categoryFindings.size > 10 -> EffortEstimate.MEDIUM
                    else -> EffortEstimate.LOW
                },
                impactScore = calculateImpactScore(categoryFindings),
                affectedFiles = categoryFindings.map { it.filePath }.distinct(),
                relatedFindings = categoryFindings.map { it.id },
                aiGeneratedExplanation = null
            )
        }
    }
    
    private fun calculateImpactScore(findings: List<QualityFinding>): Double {
        var score = 0.0
        for (finding in findings) {
            score += when (finding.severity) {
                com.codeinsight.analyzer.model.Severity.CRITICAL -> 10.0
                com.codeinsight.analyzer.model.Severity.MAJOR -> 5.0
                com.codeinsight.analyzer.model.Severity.MINOR -> 2.0
                com.codeinsight.analyzer.model.Severity.INFO -> 1.0
                com.codeinsight.analyzer.model.Severity.POSITIVE -> 0.0
            }
        }
        return score
    }
}
