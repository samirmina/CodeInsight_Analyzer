package com.codeinsight.analyzer.rules

import com.codeinsight.analyzer.model.AnalysisContext
import com.codeinsight.analyzer.model.QualityFinding

/**
 * Main rules engine that orchestrates rule evaluation.
 */
class RuleEngine {
    
    private val rules = mutableListOf<Rule>()
    
    fun register(rule: Rule) {
        rules.add(rule)
    }
    
    fun registerAll(ruleSet: Collection<Rule>) {
        rules.addAll(ruleSet)
    }
    
    fun evaluateAll(context: AnalysisContext): List<QualityFinding> {
        return rules.flatMap { rule ->
            try {
                rule.evaluate(context)
            } catch (e: Exception) {
                listOf(
                    QualityFinding(
                        ruleId = rule.id,
                        ruleName = rule.name,
                        severity = com.codeinsight.analyzer.model.Severity.MAJOR,
                        category = com.codeinsight.analyzer.model.FindingCategory.BEST_PRACTICE,
                        message = "Rule evaluation failed: ${e.message}",
                        description = e.stackTraceToString(),
                        filePath = "unknown"
                    )
                )
            }
        }
    }
    
    fun getRulesCount(): Int = rules.size
}
