package com.codeinsight.analyzer.model

import java.time.Instant
import java.util.UUID

/**
 * Comprehensive analysis result for an entire codebase.
 */
data class AnalysisReport(
    val id: String = UUID.randomUUID().toString(),
    val projectName: String,
    val projectRoot: String,
    val analysisStartTime: Instant,
    val analysisEndTime: Instant,
    val durationMs: Long,
    val summary: AnalysisSummary,
    val files: List<CodeFile> = emptyList(),
    val classes: List<ClassNode> = emptyList(),
    val functions: List<FunctionNode> = emptyList(),
    val dependencyGraph: DependencyGraphData,
    val findings: List<QualityFinding> = emptyList(),
    val aiExplanations: List<AIExplanation> = emptyList(),
    val recommendations: List<Recommendation> = emptyList(),
    val metadata: AnalysisMetadata
)

data class AnalysisSummary(
    val totalFiles: Int,
    val totalLinesOfCode: Int,
    val totalClasses: Int,
    val totalMethods: Int,
    val totalFunctions: Int,
    val languageDistribution: Map<String, Int>,
    val averageCyclomaticComplexity: Double,
    val averageMethodLength: Double,
    val couplingScore: Double,
    val cohesionScore: Double,
    val technicalDebtScore: Double,
    val bestPracticesScore: Double,
    val criticalIssues: Int,
    val majorIssues: Int,
    val minorIssues: Int,
    val codeSmellsCount: Int
)

data class DependencyGraphData(
    val nodes: List<GraphNode>,
    val edges: List<DependencyEdge>,
    val stronglyConnectedComponents: List<List<String>>,
    val topologicalOrder: List<String>?,
    val criticalPaths: List<List<String>>
)

data class AnalysisMetadata(
    val analyzerVersion: String,
    val jdkVersion: String,
    val parsersUsed: List<String>,
    val rulesExecuted: Int,
    val aiModelUsed: String?,
    val configuration: Map<String, String>
)

// Note: CodeFile and Language are defined in CodeFile.kt
