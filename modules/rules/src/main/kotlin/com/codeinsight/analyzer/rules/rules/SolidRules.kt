package com.codeinsight.analyzer.rules.rules

import com.codeinsight.analyzer.model.*
import com.codeinsight.analyzer.rules.Rule

/**
 * Rules for detecting SOLID principle violations.
 */
class SolidRules {
    
    class SingleResponsibilityRule : Rule {
        override val id = "SOLID-001"
        override val name = "Single Responsibility Principle"
        override val description = "Classes should have only one reason to change"
        
        override fun evaluate(context: AnalysisContext): List<QualityFinding> {
            return context.classes
                .filter { cls ->
                    val methodCount = cls.methods.size
                    val fieldCount = cls.fields.size
                    // Simple heuristic: too many methods and fields might indicate multiple responsibilities
                    methodCount > 20 && fieldCount > 10
                }
                .map { cls ->
                    QualityFinding(
                        ruleId = id,
                        ruleName = name,
                        severity = Severity.MINOR,
                        category = FindingCategory.SOLID_VIOLATION,
                        message = "Class '${cls.name}' may have multiple responsibilities",
                        description = "Class has ${cls.methods.size} methods and ${cls.fields.size} fields",
                        filePath = cls.filePath,
                        startLine = cls.startLine,
                        endLine = cls.endLine,
                        elementId = cls.id,
                        elementName = cls.name,
                        suggestion = "Consider splitting into smaller, focused classes"
                    )
                }
        }
    }
    
    class InterfaceSegregationRule : Rule {
        override val id = "SOLID-002"
        override val name = "Interface Segregation Principle"
        override val description = "Clients should not be forced to depend on interfaces they do not use"
        
        override fun evaluate(context: AnalysisContext): List<QualityFinding> {
            return context.classes
                .filter { it.typeKind == TypeKind.INTERFACE }
                .filter { it.methods.size > 10 }
                .map { interfaceNode ->
                    QualityFinding(
                        ruleId = id,
                        ruleName = name,
                        severity = Severity.MINOR,
                        category = FindingCategory.SOLID_VIOLATION,
                        message = "Interface '${interfaceNode.name}' is too large",
                        description = "Interface has ${interfaceNode.methods.size} methods. Consider splitting it.",
                        filePath = interfaceNode.filePath,
                        startLine = interfaceNode.startLine,
                        endLine = interfaceNode.endLine,
                        elementId = interfaceNode.id,
                        elementName = interfaceNode.name,
                        suggestion = "Split into smaller, more specific interfaces"
                    )
                }
        }
    }
    
    class DependencyInversionRule : Rule {
        override val id = "SOLID-004"
        override val name = "Dependency Inversion Principle"
        override val description = "Depend on abstractions, not concretions"
        
        override fun evaluate(context: AnalysisContext): List<QualityFinding> {
            val findings = mutableListOf<QualityFinding>()
            
            for (cls in context.classes) {
                // Check for direct instantiation of concrete classes
                val concreteDependencies = cls.methods.flatMap { method ->
                    method.calledMethods.filter { it.startsWith("new ") || it.contains("Constructor") }
                }
                
                if (concreteDependencies.size > 5) {
                    findings.add(
                        QualityFinding(
                            ruleId = id,
                            ruleName = name,
                            severity = Severity.MINOR,
                            category = FindingCategory.SOLID_VIOLATION,
                            message = "Class '${cls.name}' has many concrete dependencies",
                            description = "Found ${concreteDependencies.size} direct instantiations",
                            filePath = cls.filePath,
                            startLine = cls.startLine,
                            endLine = cls.endLine,
                            elementId = cls.id,
                            elementName = cls.name,
                            suggestion = "Use dependency injection and depend on abstractions"
                        )
                    )
                }
            }
            
            return findings
        }
    }
}
