package com.codeinsight.analyzer.tests.storage

import com.codeinsight.analyzer.model.*
import com.codeinsight.analyzer.storage.InMemoryGraph
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class InMemoryGraphTest {
    
    private val graph = InMemoryGraph()
    
    @Test
    fun `should save and find class`() = runBlocking {
        val classNode = ClassNode(
            id = "class1",
            name = "TestClass",
            filePath = "Test.java",
            startLine = 1,
            endLine = 50,
            modifiers = setOf("public"),
            annotations = emptyList(),
            docComment = null,
            typeKind = TypeKind.CLASS,
            packageName = "com.test",
            metrics = ElementMetrics()
        )
        
        graph.saveClass(classNode)
        
        val found = graph.findClassById("class1")
        assertEquals("TestClass", found?.name)
    }
    
    @Test
    fun `should save and find edge`() = runBlocking {
        val edge = DependencyEdge(
            sourceId = "class1",
            targetId = "class2",
            edgeType = EdgeType.USES,
            sourceFilePath = "Test1.java",
            targetFilePath = "Test2.java"
        )
        
        graph.saveEdge(edge)
        
        val edges = graph.findEdgesBySource("class1")
        assertEquals(1, edges.size)
    }
    
    @Test
    fun `should return null for non-existent class`() = runBlocking {
        val found = graph.findClassById("nonexistent")
        assertNull(found)
    }
}
