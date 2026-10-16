package com.codeinsight.analyzer.tests.integration

import com.codeinsight.analyzer.core.scanner.FileScanner
import com.codeinsight.analyzer.core.parser.JavaParserAdapter
import com.codeinsight.analyzer.rules.RuleEngine
import com.codeinsight.analyzer.rules.rules.ComplexityRules
import com.codeinsight.analyzer.rules.rules.CodeSmellRules
import com.codeinsight.analyzer.storage.InMemoryGraph
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path
import kotlin.test.assertTrue

/**
 * Integration tests for the full analysis pipeline.
 */
class IntegrationTest {
    
    @TempDir
    lateinit var tempDir: Path
    
    @Test
    fun `should analyze Java project end-to-end`() = runBlocking {
        // Setup
        val scanner = FileScanner()
        val parser = JavaParserAdapter()
        val ruleEngine = RuleEngine()
        val graph = InMemoryGraph()
        
        // Register rules
        ruleEngine.register(ComplexityRules.LongMethodRule())
        ruleEngine.register(CodeSmellRules.GodClassRule())
        
        // Create test file
        val javaFile = tempDir.resolve("Sample.java")
        javaFile.toFile().writeText("""
            public class Sample {
                public void test() {
                    System.out.println("Hello");
                }
            }
        """.trimIndent())
        
        // Scan
        val files = scanner.scan(tempDir)
        assertTrue(files.isNotEmpty())
        
        // Parse
        val parsedResults = files.filter { parser.supports(it.language.name) }
            .map { parser.parse(it) }
        
        assertTrue(parsedResults.isNotEmpty())
        
        // Store in graph
        graph.connect("mock", "user", "pass")
        assertTrue(graph.isConnected())
    }
}
