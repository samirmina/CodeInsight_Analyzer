package com.codeinsight.analyzer.api.dto

import kotlinx.serialization.Serializable

@Serializable
data class AnalyzeRequest(
    val projectPath: String,
    val projectName: String? = null,
    val includeTests: Boolean = true,
    val enableAI: Boolean = false,
    val rules: List<String> = emptyList()
)

@Serializable
data class AnalyzeResponse(
    val analysisId: String,
    val status: String,
    val message: String,
    val projectPath: String? = null
)

@Serializable
data class AnalysisStatusResponse(
    val id: String,
    val status: String,
    val progress: Int,
    val message: String? = null
)

@Serializable
data class AnalysisReportDto(
    val summary: SummaryDto,
    val findings: List<FindingDto>,
    val projectName: String? = null,
    val projectPath: String? = null,
    val durationMs: Long? = null,
    val confidence: ConfidenceDto? = null,
    val qualityGate: QualityGateDto? = null
)

@Serializable
data class SummaryDto(
    val totalFiles: Int,
    val totalLinesOfCode: Int,
    val totalClasses: Int,
    val totalMethods: Int,
    val criticalIssues: Int,
    val majorIssues: Int,
    val minorIssues: Int
)

@Serializable
data class ConfidenceDto(
    val overall: Int,
    val byLanguage: Map<String, Int> = emptyMap(),
    val notes: List<String> = emptyList()
)

@Serializable
data class QualityGateDto(
    val status: String,
    val criticalThreshold: Int,
    val majorThreshold: Int,
    val currentCritical: Int,
    val currentMajor: Int
)

@Serializable
data class FindingDto(
    val id: String,
    val ruleId: String,
    val ruleName: String,
    val severity: String,
    val category: String,
    val message: String,
    val filePath: String,
    val startLine: Int?,
    val endLine: Int?
)

@Serializable
data class FileDto(
    val id: String,
    val name: String,
    val path: String,
    val language: String,
    val lines: Int,
    val size: Long,
    val codeContent: String,
    val issues: Int = 0,
    val severity: String = "none"
)

@Serializable
data class RecommendationDto(
    val id: String,
    val title: String,
    val description: String,
    val priority: String,
    val effortEstimate: String,
    val impactScore: Double
)
