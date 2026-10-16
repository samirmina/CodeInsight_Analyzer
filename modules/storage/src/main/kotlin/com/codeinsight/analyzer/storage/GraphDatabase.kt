package com.codeinsight.analyzer.storage

import com.codeinsight.analyzer.model.ClassNode
import com.codeinsight.analyzer.model.DependencyEdge
import com.codeinsight.analyzer.model.FunctionNode

/**
 * Interface for graph database operations.
 */
interface GraphDatabase {
    fun connect(uri: String, username: String, password: String)
    fun disconnect()
    fun isConnected(): Boolean
    
    suspend fun saveClass(node: ClassNode)
    suspend fun saveFunction(node: FunctionNode)
    suspend fun saveEdge(edge: DependencyEdge)
    
    suspend fun findClassById(id: String): ClassNode?
    suspend fun findFunctionById(id: String): FunctionNode?
    suspend fun findEdgesBySource(sourceId: String): List<DependencyEdge>
    suspend fun findEdgesByTarget(targetId: String): List<DependencyEdge>
    
    suspend fun executeQuery(cypher: String, params: Map<String, Any> = emptyMap()): List<Map<String, Any>>
}
