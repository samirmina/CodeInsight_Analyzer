package com.codeinsight.analyzer.core.parser

import com.codeinsight.analyzer.model.CodeFile
import com.codeinsight.analyzer.model.Language
import com.github.javaparser.JavaParser
import com.github.javaparser.ParseResult
import com.github.javaparser.ast.CompilationUnit
import com.github.javaparser.ast.body.ClassOrInterfaceDeclaration
import com.github.javaparser.ast.body.FieldDeclaration
import com.github.javaparser.ast.body.MethodDeclaration
import com.github.javaparser.ast.visitor.VoidVisitorAdapter
import java.io.File
import java.util.UUID

/**
 * Parser adapter for Java source files using JavaParser.
 * 
 * Handles Kotlin/Java interop nullability safely using Optional wrappers.
 * Implements the unified ParserAdapter interface for Java support.
 */
class JavaParserAdapter : ParserAdapter {

    // Using a static instance or thread-local if concurrency becomes an issue,
    // but a new instance per adapter is safe for now.
    private val javaParser = JavaParser()

    /**
     * Parses a Java file and extracts its structure.
     */
    override fun parse_file(file: CodeFile): ParsedResult {
        val content = try {
            File(file.absolutePath).readText()
        } catch (e: Exception) {
            // Fallback to content in CodeFile if file read fails or if it's in memory
            file.codeContent.ifEmpty { throw e }
        }
        
        // Safely unwrap Java Optional to Kotlin nullable
        val parseResult: ParseResult<CompilationUnit> = javaParser.parse(content)
        
        // Handle parse result safely
        if (!parseResult.isSuccessful) {
             System.err.println("Failed to parse ${file.absolutePath}: ${parseResult.problems.joinToString { it.message }}")
             return ParsedResult(file, emptyList(), emptyList(), emptyList())
        }

        val compilationUnit: CompilationUnit = parseResult.result.get()

        val visitor = DeclarationVisitor()
        visitor.visit(compilationUnit, null)

        // Convert Java imports to simple strings
        val imports = compilationUnit.imports.map { it.nameAsString }

        return ParsedResult(
            file = file,
            declarations = visitor.declarations,
            imports = imports,
            references = visitor.references
        )
    }

    /**
     * Checks if this adapter supports the given language.
     */
    override fun supports_language(language: Language): Boolean {
        return language == Language.JAVA
    }

    /**
     * Internal visitor to traverse the Java AST and collect declarations.
     */
    private class DeclarationVisitor : VoidVisitorAdapter<Unit>() {
        val declarations: MutableList<CodeElementDeclaration> = mutableListOf()
        val references: MutableList<CodeReference> = mutableListOf()

        override fun visit(clazz: ClassOrInterfaceDeclaration, arg: Unit?) {
            // Safely extract line numbers
            val startLine = clazz.begin.map { it.line }.orElse(0)
            val endLine = clazz.end.map { it.line }.orElse(0)
            
            // Extract Javadoc if present
            val docComment = clazz.javadocComment.map { it.content }.orElse(null)
            
            // Determine declaration kind
            val kind = when {
                clazz.isInterface -> DeclarationKind.INTERFACE
                clazz.isEnumDeclaration -> DeclarationKind.ENUM
                clazz.isAnnotationDeclaration -> DeclarationKind.ANNOTATION
                else -> DeclarationKind.CLASS
            }
            
            val declaration = CodeElementDeclaration(
                id = UUID.randomUUID().toString(),
                name = clazz.nameAsString,
                kind = kind,
                startLine = startLine,
                endLine = endLine,
                modifiers = clazz.modifiers.map { it.keyword.asString() }.toSet(),
                annotations = clazz.annotations.map { it.nameAsString },
                docComment = docComment,
                signature = clazz.nameAsString // Simplified signature
            )
            declarations.add(declaration)
            
            // Continue traversal
            super.visit(clazz, arg)
        }

        override fun visit(method: MethodDeclaration, arg: Unit?) {
            val startLine = method.begin.map { it.line }.orElse(0)
            val endLine = method.end.map { it.line }.orElse(0)
            val docComment = method.javadocComment.map { it.content }.orElse(null)
            
            val declaration = CodeElementDeclaration(
                id = UUID.randomUUID().toString(),
                name = method.nameAsString,
                kind = DeclarationKind.METHOD,
                startLine = startLine,
                endLine = endLine,
                modifiers = method.modifiers.map { it.keyword.asString() }.toSet(),
                annotations = method.annotations.map { it.nameAsString },
                docComment = docComment,
                signature = method.declarationAsString // Full signature including parameters
            )
            declarations.add(declaration)
            
            super.visit(method, arg)
        }

        override fun visit(field: FieldDeclaration, arg: Unit?) {
            val startLine = field.begin.map { it.line }.orElse(0)
            val endLine = field.end.map { it.line }.orElse(0)
            val docComment = field.javadocComment.map { it.content }.orElse(null)
            
            // A field declaration can contain multiple variables (e.g., int x, y;)
            for (variable in field.variables) {
                val declaration = CodeElementDeclaration(
                    id = UUID.randomUUID().toString(),
                    name = variable.nameAsString,
                    kind = DeclarationKind.FIELD,
                    startLine = startLine,
                    endLine = endLine,
                    modifiers = field.modifiers.map { it.keyword.asString() }.toSet(),
                    annotations = field.annotations.map { it.nameAsString },
                    docComment = docComment,
                    signature = "${field.commonType.asString()} ${variable.nameAsString}"
                )
                declarations.add(declaration)
            }

            super.visit(field, arg)
        }
    }
}
