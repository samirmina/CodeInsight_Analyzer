package com.codeinsight.analyzer.tests.rules

import com.codeinsight.analyzer.model.*
import com.codeinsight.analyzer.rules.rules.ComplexityRules
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ComplexityRulesTest {
    
    @Test
    fun `LongMethodRule should detect long methods`() {
        val rule = ComplexityRules.LongMethodRule()
        
        val longFunction = FunctionNode(
            id = "func1",
            name = "longMethod",
            filePath = "Test.java",
            startLine = 1,
            endLine = 100,
            modifiers = setOf("public"),
            annotations = emptyList(),
            docComment = null,
            functionKind = FunctionKind.METHOD,
            metrics = ElementMetrics(linesOfCode = 100)
        )
        
        val context = AnalysisContext(
            projectName = "Test",
            projectRoot = ".",
            files = emptyList(),
            classes = emptyList(),
            functions = listOf(longFunction),
            dependencyGraph = DependencyGraphData(
                nodes = emptyList(),
                edges = emptyList(),
                stronglyConnectedComponents = emptyList(),
                topologicalOrder = null,
                criticalPaths = emptyList()
            )
        )
        
        val findings = rule.evaluate(context)
        
        assertEquals(1, findings.size)
        assertTrue(findings.first().message.contains("too long"))
    }
    
    @Test
    fun `HighCyclomaticComplexityRule should detect complex methods`() {
        val rule = ComplexityRules.HighCyclomaticComplexityRule()
        
        val complexFunction = FunctionNode(
            id = "func2",
            name = "complexMethod",
            filePath = "Test.java",
            startLine = 1,
            endLine = 50,
            modifiers = setOf("public"),
            annotations = emptyList(),
            docComment = null,
            functionKind = FunctionKind.METHOD,
            metrics = ElementMetrics(cyclomaticComplexity = 25)
        )
        
        val context = AnalysisContext(
            projectName = "Test",
            projectRoot = ".",
            files = emptyList(),
            classes = emptyList(),
            functions = listOf(complexFunction),
            dependencyGraph = DependencyGraphData(
                nodes = emptyList(),
                edges = emptyList(),
                stronglyConnectedComponents = emptyList(),
                topologicalOrder = null,
                criticalPaths = emptyList()
            )
        )
        
        val findings = rule.evaluate(context)
        
        assertEquals(1, findings.size)
        assertTrue(findings.first().message.contains("high cyclomatic complexity"))
    }
}
