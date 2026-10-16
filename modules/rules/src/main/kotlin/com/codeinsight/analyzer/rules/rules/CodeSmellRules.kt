package com.codeinsight.analyzer.rules.rules

import com.codeinsight.analyzer.model.*
import com.codeinsight.analyzer.rules.Rule

/**
 * Rules for detecting code smells.
 */
class CodeSmellRules {
    
    class GodClassRule : Rule {
        override val id = "SMELL-001"
        override val name = "God Class"
        override val description = "A class that does too much or knows too much"
        
        override fun evaluate(context: AnalysisContext): List<QualityFinding> {
            return context.classes
                .filter { cls ->
                    val methodCount = cls.methods.size
                    val fieldCount = cls.fields.size
                    val linesOfCode = cls.metrics.linesOfCode
                    
                    // God class indicators
                    methodCount > 30 || fieldCount > 15 || linesOfCode > 500
                }
                .map { cls ->
                    QualityFinding(
                        ruleId = id,
                        ruleName = name,
                        severity = Severity.CRITICAL,
                        category = FindingCategory.CODE_SMELL,
                        message = "Class '${cls.name}' appears to be a God Class",
                        description = "Class has ${cls.methods.size} methods, ${cls.fields.size} fields, and ${cls.metrics.linesOfCode} lines",
                        filePath = cls.filePath,
                        startLine = cls.startLine,
                        endLine = cls.endLine,
                        elementId = cls.id,
                        elementName = cls.name,
                        suggestion = "Break down into smaller, focused classes with single responsibilities"
                    )
                }
        }
    }
    
    class LongParameterListRule : Rule {
        override val id = "SMELL-002"
        override val name = "Long Parameter List"
        override val description = "Methods should have few parameters"
        
        override fun evaluate(context: AnalysisContext): List<QualityFinding> {
            return context.functions
                .filter { it.parameters.size > 5 }
                .map { func ->
                    QualityFinding(
                        ruleId = id,
                        ruleName = name,
                        severity = Severity.MINOR,
                        category = FindingCategory.CODE_SMELL,
                        message = "Method '${func.name}' has too many parameters (${func.parameters.size})",
                        description = "Long parameter lists make methods hard to understand and maintain",
                        filePath = func.filePath,
                        startLine = func.startLine,
                        endLine = func.endLine,
                        elementId = func.id,
                        elementName = func.name,
                        suggestion = "Consider using parameter objects or builder pattern"
                    )
                }
        }
    }
    
    class FeatureEnvyRule : Rule {
        override val id = "SMELL-003"
        override val name = "Feature Envy"
        override val description = "A method that uses more features from other classes than its own"
        
        override fun evaluate(context: AnalysisContext): List<QualityFinding> {
            val findings = mutableListOf<QualityFinding>()
            
            for (func in context.functions) {
                val externalAccesses = func.accessedFields.size + func.calledMethods.size
                val classMethods = context.classes.find { it.name == func.declaringClass }?.methods?.size ?: 0
                
                if (externalAccesses > classMethods * 2 && externalAccesses > 10) {
                    findings.add(
                        QualityFinding(
                            ruleId = id,
                            ruleName = name,
                            severity = Severity.MINOR,
                            category = FindingCategory.CODE_SMELL,
                            message = "Method '${func.name}' shows feature envy",
                            description = "Method accesses ${externalAccesses} external features vs ${classMethods} local methods",
                            filePath = func.filePath,
                            startLine = func.startLine,
                            endLine = func.endLine,
                            elementId = func.id,
                            elementName = func.name,
                            suggestion = "Consider moving this method to the class it envies"
                        )
                    )
                }
            }
            
            return findings
        }
    }
    
    class DataClassRule : Rule {
        override val id = "SMELL-004"
        override val name = "Data Class"
        override val description = "Classes that only contain fields and getters/setters"
        
        override fun evaluate(context: AnalysisContext): List<QualityFinding> {
            return context.classes
                .filter { cls ->
                    cls.methods.isEmpty() && cls.fields.isNotEmpty()
                }
                .filter { cls ->
                    // Exclude data classes, records, and simple DTOs intentionally
                    cls.annotations.none { 
                        it.contains("data", ignoreCase = true) || 
                        it.contains("record", ignoreCase = true) ||
                        it.contains("dto", ignoreCase = true)
                    }
                }
                .map { cls ->
                    QualityFinding(
                        ruleId = id,
                        ruleName = name,
                        severity = Severity.INFO,
                        category = FindingCategory.CODE_SMELL,
                        message = "Class '${cls.name}' may be a data class with no behavior",
                        description = "Class has ${cls.fields.size} fields but no methods",
                        filePath = cls.filePath,
                        startLine = cls.startLine,
                        endLine = cls.endLine,
                        elementId = cls.id,
                        elementName = cls.name,
                        suggestion = "Consider adding behavior or using a data class/record"
                    )
                }
        }
    }
}
