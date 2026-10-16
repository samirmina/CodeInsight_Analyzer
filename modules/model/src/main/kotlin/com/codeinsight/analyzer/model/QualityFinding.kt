package com.codeinsight.analyzer.model

import kotlinx.serialization.Serializable
import java.util.UUID

/**
 * Represents a quality issue, best practice, or code smell detected.
 */
@Serializable
data class QualityFinding(
    val id: String = UUID.randomUUID().toString(),
    val ruleId: String,
    val ruleName: String,
    val severity: Severity,
    val category: FindingCategory,
    val message: String,
    val description: String,
    val filePath: String,
    val startLine: Int? = null,
    val endLine: Int? = null,
    val elementId: String? = null,
    val elementName: String? = null,
    val evidence: String? = null,
    val suggestion: String? = null,
    val references: List<String> = emptyList(),
    val aiExplanation: String? = null
)

@Serializable
enum class Severity {
    CRITICAL,
    MAJOR,
    MINOR,
    INFO,
    POSITIVE
}

@Serializable
enum class FindingCategory {
    COMPLEXITY,
    DUPLICATION,
    COUPLING,
    COHESION,
    SOLID_VIOLATION,
    CODE_SMELL,
    SECURITY,
    POTENTIAL_BUG,
    PERFORMANCE,
    TESTABILITY,
    MAINTAINABILITY,
    BEST_PRACTICE,
    STYLE,
    DOCUMENTATION
}

@Serializable
data class Recommendation(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val description: String,
    val priority: Priority,
    val effortEstimate: EffortEstimate,
    val impactScore: Double,
    val affectedFiles: List<String>,
    val relatedFindings: List<String>,
    val aiGeneratedExplanation: String? = null
)

@Serializable
enum class Priority { HIGH, MEDIUM, LOW }

@Serializable
enum class EffortEstimate { LOW, MEDIUM, HIGH, REFACTOR }

@Serializable
data class AIExplanation(
    val elementId: String,
    val elementName: String,
    val elementType: String,
    val explanation: String,
    val summary: String,
    val generatedAt: Long
)
