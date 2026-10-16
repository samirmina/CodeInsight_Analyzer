package com.codeinsight.analyzer.model

import kotlinx.serialization.Serializable
import kotlinx.serialization.Contextual
import java.time.Instant
import java.util.UUID

/**
 * Represents a source code file discovered during scanning.
 * This is the unified model used across all modules.
 */
@Serializable
data class CodeFile(
    val id: String = UUID.randomUUID().toString(),
    val relativePath: String,
    val absolutePath: String,
    val language: Language,  // Use enum for type safety
    val sizeBytes: Long,
    val lineCount: Int,
    val codeLines: Int = 0,
    val commentLines: Int = 0,
    val blankLines: Int = 0,
    @Contextual val lastModified: Instant = Instant.now(),
    val checksum: String = "",
    val packageName: String? = null,
    val imports: List<String> = emptyList(),
    val declaredTypes: List<String> = emptyList(),
    val metrics: FileMetrics = FileMetrics(),
    val codeContent: String = "" // Store actual file content
) {
    val fileName: String get() = relativePath.substringAfterLast('/').substringAfterLast('\\')
    val extension: String get() = language.extension
}

/**
 * File metrics for coupling and abstractness calculations.
 */
@Serializable
data class FileMetrics(
    val afferentCoupling: Int = 0,
    val efferentCoupling: Int = 0,
    val instability: Double = 0.0,
    val abstractness: Double = 0.0
)

/**
 * Supported programming languages with their file extensions.
 */
@Serializable
enum class Language(val extension: String) {
    JAVA("java"),
    KOTLIN("kt"),
    PYTHON("py"),
    JAVASCRIPT("js"),
    TYPESCRIPT("ts"),
    CPP("cpp"),
    C("c"),
    CSHARP("cs"),
    RUBY("rb"),
    GO("go"),
    RUST("rs"),
    SWIFT("swift"),
    PHP("php"),
    SCALA("scala"),
    CLOJURE("clj"),
    HASKELL("hs"),
    OCAML("ml"),
    ELIXIR("ex"),
    DART("dart"),
    LUA("lua"),
    R("r"),
    SQL("sql"),
    SHELL("sh"),
    HTML("html"),
    CSS("css"),
    XML("xml"),
    JSON("json"),
    YAML("yaml"),
    TOML("toml"),
    MARKDOWN("md"),
    CONFIG("properties"),
    UNKNOWN("");

    companion object {
        fun from_extension(extension: String): Language {
            return values().find { it.extension == extension.lowercase() } ?: UNKNOWN
        }

        fun from_file_name(fileName: String): Language {
            val extension = fileName.substringAfterLast('.', "").lowercase()
            return from_extension(extension)
        }

        fun from_name(name: String): Language {
            return values().find { it.name == name.uppercase() } ?: UNKNOWN
        }
    }
}
