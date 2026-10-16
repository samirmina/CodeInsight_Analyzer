package com.codeinsight.analyzer.rules.rules

import com.codeinsight.analyzer.model.*

/**
 * Rules for detecting complexity issues.
 * 
 * Configurable thresholds via [ComplexityRuleConfig].
 */

/**
 * Configuration for complexity rules.
 * Can be customized via AnalysisContext.config.customThresholds
 */
data class ComplexityRuleConfig(
    val maxMethodLines: Int = 50,
    val maxMethodComplexity: Int = 10,
    val maxClassSize: Int = 300
)

private fun AnalysisContext.getComplexityConfig(): ComplexityRuleConfig {
    return ComplexityRuleConfig(
        maxMethodLines = this.config.customThresholds["maxMethodLines"] as? Int ?: 50,
        maxMethodComplexity = this.config.customThresholds["maxMethodComplexity"] as? Int ?: 10,
        maxClassSize = this.config.customThresholds["maxClassSize"] as? Int ?: 300
    )
}

class ComplexityRules {

    class LongMethodRule : com.codeinsight.analyzer.rules.Rule {
        override val id = "COMPLEXITY-001"
        override val name = "Long Method"
        override val description = "Methods should be short and focused on a single task"

        override fun evaluate(context: AnalysisContext): List<QualityFinding> {
            val config = context.getComplexityConfig()
            val maxLines = config.maxMethodLines

            return context.functions
                .filter { it.metrics.linesOfCode > maxLines }
                .map { func ->
                    QualityFinding(
                        ruleId = id,
                        ruleName = name,
                        severity = Severity.MAJOR,
                        category = FindingCategory.COMPLEXITY,
                        message = "Method '${func.name}' is too long (${func.metrics.linesOfCode} lines, max: $maxLines)",
                        description = "Consider breaking this method into smaller, more focused methods",
                        filePath = func.filePath,
                        startLine = func.startLine,
                        endLine = func.endLine,
                        elementId = func.id,
                        elementName = func.name,
                        suggestion = "Extract smaller methods with single responsibilities"
                    )
                }
        }
    }

    class HighCyclomaticComplexityRule : com.codeinsight.analyzer.rules.Rule {
        override val id = "COMPLEXITY-002"
        override val name = "High Cyclomatic Complexity"
        override val description = "Methods should have low cyclomatic complexity"

        override fun evaluate(context: AnalysisContext): List<QualityFinding> {
            val config = context.getComplexityConfig()
            val maxComplexity = config.maxMethodComplexity

            return context.functions
                .filter { it.metrics.cyclomaticComplexity > maxComplexity }
                .map { func ->
                    QualityFinding(
                        ruleId = id,
                        ruleName = name,
                        severity = Severity.MAJOR,
                        category = FindingCategory.COMPLEXITY,
                        message = "Method '${func.name}' has high cyclomatic complexity (${func.metrics.cyclomaticComplexity}, max: $maxComplexity)",
                        description = "High complexity makes code hard to test and maintain",
                        filePath = func.filePath,
                        startLine = func.startLine,
                        endLine = func.endLine,
                        elementId = func.id,
                        elementName = func.name,
                        suggestion = "Reduce branching and extract helper methods"
                    )
                }
        }
    }

    class LargeClassRule : com.codeinsight.analyzer.rules.Rule {
        override val id = "COMPLEXITY-003"
        override val name = "Large Class"
        override val description = "Classes should be small and have a single responsibility"

        override fun evaluate(context: AnalysisContext): List<QualityFinding> {
            val config = context.getComplexityConfig()
            val maxSize = config.maxClassSize

            return context.classes
                .filter { it.metrics.linesOfCode > maxSize }
                .map { cls ->
                    QualityFinding(
                        ruleId = id,
                        ruleName = name,
                        severity = Severity.MAJOR,
                        category = FindingCategory.COMPLEXITY,
                        message = "Class '${cls.name}' is too large (${cls.metrics.linesOfCode} lines)",
                        description = "Large classes violate the Single Responsibility Principle",
                        filePath = cls.filePath,
                        startLine = cls.startLine,
                        endLine = cls.endLine,
                        elementId = cls.id,
                        elementName = cls.name,
                        suggestion = "Extract related functionality into separate classes"
                    )
                }
        }
    }
}
