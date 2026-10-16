package com.codeinsight.analyzer.model

import java.util.UUID

/**
 * Represents a directed relationship between two code elements.
 * Forms the edges in our dependency and call graphs.
 */
data class DependencyEdge(
    val id: String = UUID.randomUUID().toString(),
    val sourceId: String,
    val targetId: String,
    val edgeType: EdgeType,
    val sourceFilePath: String,
    val targetFilePath: String?,
    val lineNumber: Int? = null,
    val strength: Double = 1.0,
    val metadata: Map<String, String> = emptyMap()
)

enum class EdgeType {
    IMPORTS,
    EXTENDS,
    IMPLEMENTS,
    USES,
    CALLS,
    CONSTRUCTOR_CALL,
    OVERRIDE,
    IMPLEMENTATION_OF,
    READS_FIELD,
    WRITES_FIELD,
    PASSES_TO,
    CONTAINS,
    RETURNS,
    THROWS,
    ANNOTATED_WITH,
    HAS_ANNOTATION
}

data class GraphNode(
    val id: String,
    val nodeType: NodeType,
    val properties: Map<String, Any> = emptyMap()
)

enum class NodeType {
    FILE, PACKAGE, CLASS, INTERFACE, ENUM,
    METHOD, FUNCTION, FIELD, VARIABLE
}
