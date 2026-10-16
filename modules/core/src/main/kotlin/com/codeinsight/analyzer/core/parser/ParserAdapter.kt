package com.codeinsight.analyzer.core.parser

import com.codeinsight.analyzer.model.ClassNode
import com.codeinsight.analyzer.model.CodeFile
import com.codeinsight.analyzer.model.FunctionNode
import com.codeinsight.analyzer.model.Language

/**
 * Interface for language parsers.
 */
interface ParserAdapter {
    /**
     * Parses the given code file and extracts declarations and references.
     */
    fun parse_file(file: CodeFile): ParsedResult

    /**
     * Checks if the parser supports the given language.
     */
    fun supports_language(language: Language): Boolean
}

data class ParsedResult(
    val file: CodeFile,
    val declarations: List<CodeElementDeclaration>,
    val imports: List<String>,
    val references: List<CodeReference>
)

data class CodeElementDeclaration(
    val id: String,
    val name: String,
    val kind: DeclarationKind,
    val startLine: Int,
    val endLine: Int,
    val modifiers: Set<String>,
    val annotations: List<String>,
    val docComment: String?,
    val signature: String
)

enum class DeclarationKind {
    CLASS, INTERFACE, ENUM, RECORD, ANNOTATION,
    METHOD, CONSTRUCTOR, FIELD, PROPERTY, FUNCTION
}

data class CodeReference(
    val name: String,
    val qualifier: String?,
    val kind: ReferenceKind,
    val lineNumber: Int,
    val callerId: String
)

enum class ReferenceKind {
    METHOD_CALL, FIELD_ACCESS, TYPE_REFERENCE, CONSTRUCTOR_CALL
}
