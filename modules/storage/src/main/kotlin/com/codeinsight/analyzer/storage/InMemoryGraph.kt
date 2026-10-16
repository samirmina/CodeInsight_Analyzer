package com.codeinsight.analyzer.storage

import com.codeinsight.analyzer.model.ClassNode
import com.codeinsight.analyzer.model.DependencyEdge
import com.codeinsight.analyzer.model.FunctionNode
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * In-memory graph implementation for testing and lightweight usage.
 */
class InMemoryGraph : GraphDatabase {
    
    private val classes = mutableMapOf<String, ClassNode>()
    private val functions = mutableMapOf<String, FunctionNode>()
    private val edges = mutableListOf<DependencyEdge>()
    private val mutex = Mutex()
    
    private var connected = false
    
    override fun connect(uri: String, username: String, password: String) {
        connected = true
    }
    
    override fun disconnect() {
        connected = false
    }
    
    override fun isConnected(): Boolean = connected
    
    override suspend fun saveClass(node: ClassNode) = mutex.withLock {
        classes[node.id] = node
    }
    
    override suspend fun saveFunction(node: FunctionNode) = mutex.withLock {
        functions[node.id] = node
    }
    
    override suspend fun saveEdge(edge: DependencyEdge) {
        mutex.withLock {
            edges.add(edge)
        }
    }
    
    override suspend fun findClassById(id: String): ClassNode? = mutex.withLock {
        classes[id]
    }
    
    override suspend fun findFunctionById(id: String): FunctionNode? = mutex.withLock {
        functions[id]
    }
    
    override suspend fun findEdgesBySource(sourceId: String): List<DependencyEdge> = mutex.withLock {
        edges.filter { it.sourceId == sourceId }
    }
    
    override suspend fun findEdgesByTarget(targetId: String): List<DependencyEdge> = mutex.withLock {
        edges.filter { it.targetId == targetId }
    }
    
    override suspend fun executeQuery(
        cypher: String,
        params: Map<String, Any>
    ): List<Map<String, Any>> {
        return emptyList()
    }
    
    fun getAllClasses(): List<ClassNode> = classes.values.toList()
    fun getAllFunctions(): List<FunctionNode> = functions.values.toList()
    fun getAllEdges(): List<DependencyEdge> = edges.toList()
    
    fun clear() {
        classes.clear()
        functions.clear()
        edges.clear()
    }
}
