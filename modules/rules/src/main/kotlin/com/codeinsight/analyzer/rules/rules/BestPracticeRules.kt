package com.codeinsight.analyzer.rules.rules

import com.codeinsight.analyzer.model.*
import com.codeinsight.analyzer.rules.Rule

/**
 * Rules for detecting best practices.
 */
class BestPracticeRules {
    
    class MissingDocumentationRule : Rule {
        override val id = "DOC-001"
        override val name = "Missing Documentation"
        override val description = "Public APIs should be documented"
        
        override fun evaluate(context: AnalysisContext): List<QualityFinding> {
            val findings = mutableListOf<QualityFinding>()
            
            // Check classes without documentation
            for (cls in context.classes) {
                if (cls.docComment.isNullOrBlank() && cls.modifiers.contains("public")) {
                    findings.add(
                        QualityFinding(
                            ruleId = id,
                            ruleName = name,
                            severity = Severity.INFO,
                            category = FindingCategory.DOCUMENTATION,
                            message = "Public class '${cls.name}' lacks documentation",
                            description = "Public APIs should have KDoc/JavaDoc comments",
                            filePath = cls.filePath,
                            startLine = cls.startLine,
                            endLine = cls.endLine,
                            elementId = cls.id,
                            elementName = cls.name,
                            suggestion = "Add KDoc/JavaDoc comment describing the class purpose"
                        )
                    )
                }
            }
            
            return findings
        }
    }
    
    class MagicNumberRule : Rule {
        override val id = "BEST-001"
        override val name = "Magic Number"
        override val description = "Avoid using magic numbers in code"
        
        override fun evaluate(context: AnalysisContext): List<QualityFinding> {
            // This would require AST analysis to detect properly
            // Simplified version for now
            return emptyList()
        }
    }
    
    class TooManyInnerClassesRule : Rule {
        override val id = "BEST-002"
        override val name = "Too Many Inner Classes"
        override val description = "Classes should not have too many inner classes"
        
        override fun evaluate(context: AnalysisContext): List<QualityFinding> {
            return context.classes
                .filter { it.innerClasses.size > 5 }
                .map { cls ->
                    QualityFinding(
                        ruleId = id,
                        ruleName = name,
                        severity = Severity.MINOR,
                        category = FindingCategory.BEST_PRACTICE,
                        message = "Class '${cls.name}' has too many inner classes (${cls.innerClasses.size})",
                        description = "Consider extracting inner classes to top-level classes",
                        filePath = cls.filePath,
                        startLine = cls.startLine,
                        endLine = cls.endLine,
                        elementId = cls.id,
                        elementName = cls.name,
                        suggestion = "Extract inner classes to separate files"
                    )
                }
        }
    }
}
