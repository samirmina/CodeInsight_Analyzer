package com.codeinsight.analyzer.model

/**
 * Represents a function, method, or constructor.
 * Key unit for control flow and data flow analysis.
 */
data class FunctionNode(
    override val id: String,
    override val name: String,
    override val filePath: String,
    override val startLine: Int,
    override val endLine: Int,
    override val modifiers: Set<String>,
    override val annotations: List<String>,
    override val docComment: String?,
    val functionKind: FunctionKind,
    val declaringClass: String? = null,
    val returnType: String? = null,
    val typeParameters: List<String> = emptyList(),
    val parameters: List<ParameterNode> = emptyList(),
    val thrownExceptions: List<String> = emptyList(),
    val bodyHash: String? = null,
    val calledMethods: List<String> = emptyList(),
    val accessedFields: List<String> = emptyList(),
    val localVariables: List<VariableNode> = emptyList(),
    override val metrics: ElementMetrics = ElementMetrics()
) : CodeElement(
    id = id,
    name = name,
    filePath = filePath,
    startLine = startLine,
    endLine = endLine,
    modifiers = modifiers,
    annotations = annotations,
    docComment = docComment
) {
    override val elementType: ElementType = ElementType.METHOD
}

enum class FunctionKind {
    METHOD, CONSTRUCTOR, STATIC_FUNC, LAMBDA, ANONYMOUS
}

data class ParameterNode(
    val name: String,
    val typeName: String,
    val kind: ParameterKind = ParameterKind.VALUE,
    val annotations: List<String> = emptyList()
)

enum class ParameterKind {
    VALUE, REFERENCE, VARARG, OUT, IN
}

data class VariableNode(
    override val id: String = java.util.UUID.randomUUID().toString(),
    override val name: String,
    override val filePath: String,
    override val startLine: Int,
    override val endLine: Int,
    val typeName: String,
    val scope: String,
    val isFinal: Boolean = false,
    override val metrics: ElementMetrics = ElementMetrics()
) : CodeElement(
    id = id,
    name = name,
    filePath = filePath,
    startLine = startLine,
    endLine = endLine
) {
    override val elementType: ElementType = ElementType.VARIABLE
    override val modifiers: Set<String> = emptySet()
    override val annotations: List<String> = emptyList()
    override val docComment: String? = null
}
