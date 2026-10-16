package com.codeinsight.analyzer.ai

import com.codeinsight.analyzer.model.AnalysisReport
import com.codeinsight.analyzer.model.AIExplanation
import com.codeinsight.analyzer.model.QualityFinding

/**
 * Main AI engine interface for generating explanations.
 */
interface AIEngine {
    /**
     * Generates a detailed explanation for a specific code quality finding.
     */
    suspend fun explain_finding(finding: QualityFinding): AIExplanation?

    /**
     * Generates a high-level summary of the entire analysis report.
     */
    suspend fun summarize_report(report: AnalysisReport): String

    /**
     * Generates actionable recommendations based on the analysis report.
     */
    suspend fun recommend_improvements(report: AnalysisReport): List<String>

    /**
     * Checks if the AI engine is configured and available for use.
     */
    fun check_availability(): Boolean
}
