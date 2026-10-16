package com.codeinsight.analyzer.storage

import com.codeinsight.analyzer.model.ClassNode
import com.codeinsight.analyzer.model.DependencyEdge
import com.codeinsight.analyzer.model.FunctionNode
import com.codeinsight.analyzer.model.GraphNode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Repository for graph operations.
 */
class GraphRepository(private val database: GraphDatabase) {
    
    suspend fun saveGraph(
        nodes: List<GraphNode>,
        edges: List<DependencyEdge>,
        classes: List<ClassNode>,
        functions: List<FunctionNode>
    ) = withContext(Dispatchers.IO) {
        classes.forEach { database.saveClass(it) }
        functions.forEach { database.saveFunction(it) }
        edges.forEach { database.saveEdge(it) }
    }
    
    suspend fun getClass(id: String): ClassNode? = database.findClassById(id)
    suspend fun getFunction(id: String): FunctionNode? = database.findFunctionById(id)
    
    suspend fun getDependencies(elementId: String): List<DependencyEdge> {
        val outgoing = database.findEdgesBySource(elementId)
        val incoming = database.findEdgesByTarget(elementId)
        return outgoing + incoming
    }
    
    suspend fun findCycles(): List<List<String>> {
        val result = database.executeQuery(
            """
            MATCH path = (n)-[:CALLS|USES|EXTENDS|IMPLEMENTS*]->(n)
            RETURN nodes(path) as cycle
            """.trimIndent()
        )
        return result.map { it["cycle"] as? List<String> }.filterNotNull()
    }
}
