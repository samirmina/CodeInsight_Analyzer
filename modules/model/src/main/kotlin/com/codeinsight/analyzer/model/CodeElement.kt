package com.codeinsight.analyzer.model

import java.util.UUID

/**
 * Base abstraction for all code elements (classes, functions, variables).
 * Forms the nodes in our knowledge graph.
 */
sealed class CodeElement(
    open val id: String = UUID.randomUUID().toString(),
    open val name: String,
    open val filePath: String,
    open val startLine: Int,
    open val endLine: Int,
    open val modifiers: Set<String> = emptySet(),
    open val annotations: List<String> = emptyList(),
    open val docComment: String? = null
) {
    abstract val elementType: ElementType
    abstract val metrics: ElementMetrics
}

enum class ElementType {
    CLASS, INTERFACE, ENUM, RECORD,
    FUNCTION, METHOD, CONSTRUCTOR,
    FIELD, PROPERTY, PARAMETER,
    VARIABLE, TYPE_PARAMETER, PACKAGE
}

data class ElementMetrics(
    val cyclomaticComplexity: Int = 1,
    val cognitiveComplexity: Int = 0,
    val linesOfCode: Int = 0,
    val parameterCount: Int = 0,
    val nestingDepth: Int = 0,
    val fanIn: Int = 0,
    val fanOut: Int = 0,
    val halsteadVolume: Double = 0.0,
    val maintainabilityIndex: Double = 100.0
)
