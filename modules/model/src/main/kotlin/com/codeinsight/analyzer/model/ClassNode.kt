package com.codeinsight.analyzer.model

/**
 * Represents a class, interface, enum, or record declaration.
 */
data class ClassNode(
    override val id: String,
    override val name: String,
    override val filePath: String,
    override val startLine: Int,
    override val endLine: Int,
    override val modifiers: Set<String>,
    override val annotations: List<String>,
    override val docComment: String?,
    val typeKind: TypeKind,
    val packageName: String?,
    val typeParameters: List<String> = emptyList(),
    val superclassName: String? = null,
    val interfaceNames: List<String> = emptyList(),
    val fields: List<FieldNode> = emptyList(),
    val methods: List<FunctionNode> = emptyList(),
    val innerClasses: List<ClassNode> = emptyList(),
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
    override val elementType: ElementType = ElementType.CLASS
}

enum class TypeKind {
    CLASS, INTERFACE, ENUM, RECORD, ANNOTATION
}

data class FieldNode(
    override val id: String = java.util.UUID.randomUUID().toString(),
    override val name: String,
    override val filePath: String,
    override val startLine: Int,
    override val endLine: Int,
    override val modifiers: Set<String> = emptySet(),
    override val annotations: List<String> = emptyList(),
    override val docComment: String? = null,
    val typeName: String,
    val initialValue: String? = null,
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
    override val elementType: ElementType = ElementType.FIELD
}
