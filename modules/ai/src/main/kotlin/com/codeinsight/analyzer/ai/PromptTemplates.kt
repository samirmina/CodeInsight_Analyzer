package com.codeinsight.analyzer.ai

import com.codeinsight.analyzer.model.QualityFinding

/**
 * Prompt templates for AI explanations.
 */
object PromptTemplates {

    fun generate_finding_explanation_prompt(finding: QualityFinding): String {
        return """
            You are a senior software engineer conducting a code review. Explain the following issue clearly and concisely:

            **Context:**
            - **Rule:** ${finding.ruleName}
            - **Severity:** ${finding.severity}
            - **Category:** ${finding.category}
            - **Message:** ${finding.message}
            - **File:** ${finding.filePath}
            - **Lines:** ${finding.startLine ?: "N/A"} - ${finding.endLine ?: "N/A"}
            
            **Code Snippet:**
            ```
            ${finding.evidence ?: "No code provided"}
            ```

            **Instructions:**
            1. **Problem:** Briefly explain what is wrong.
            2. **Impact:** Explain why this is an issue (performance, security, maintainability, etc.).
            3. **Solution:** Provide a corrected code snippet showing the best practice.

            Keep the explanation technical but easy to understand.
        """.trimIndent()
    }

    fun generate_summary_prompt(
        projectName: String,
        totalFiles: Int,
        totalIssues: Int,
        criticalCount: Int,
        majorCount: Int,
        topIssues: List<String>
    ): String {
        return """
            Generate an executive summary for the code analysis of project: **$projectName**.

            **Statistics:**
            - Files Analyzed: $totalFiles
            - Total Issues: $totalIssues
            - Critical Issues: $criticalCount
            - Major Issues: $majorCount

            **Top Issues Found:**
            ${topIssues.joinToString("\n            - ")}

            **Instructions:**
            Provide a high-level overview (max 200 words) covering:
            1. **Overall Code Health:** Is the project stable, risky, or needing urgent attention?
            2. **Key Areas for Improvement:** Where should the team focus first?
            3. **Positive Aspects:** Mention any good practices observed if applicable.
        """.trimIndent()
    }

    fun generate_recommendation_prompt(
        category: String,
        issueCount: Int,
        affectedFiles: List<String>
    ): String {
        return """
            The static analysis found **$issueCount** issues in the **$category** category.
            
            **Affected Files (Sample):**
            ${affectedFiles.take(5).joinToString("\n            - ")}

            **Instructions:**
            Provide 3-5 specific, actionable recommendations to improve this area.
            Focus on systemic changes or patterns rather than individual fixes.
            Prioritize high-impact changes.
        """.trimIndent()
    }
}
