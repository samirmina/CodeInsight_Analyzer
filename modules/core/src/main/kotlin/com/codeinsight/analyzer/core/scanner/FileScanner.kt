package com.codeinsight.analyzer.core.scanner

import com.codeinsight.analyzer.model.CodeFile
import com.codeinsight.analyzer.model.Language
import com.codeinsight.analyzer.model.FileMetrics
import java.nio.file.Files
import java.nio.file.Path
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.time.Instant
import java.util.stream.Stream
import kotlin.io.path.*

/**
 * Scans and discovers source code files in a directory.
 * Uses streaming for memory efficiency with large codebases.
 */
class FileScanner {

    private val supportedExtensions = setOf("java", "kt", "py", "js", "ts", "cpp", "c", "cs", "rb", "go", "rs", "swift", "php")
    private val excludedDirNames = setOf(
        "node_modules",
        ".git",
        "dist",
        "build",
        "target",
        ".gradle",
        ".idea",
        ".next",
        ".turbo",
        ".cache",
        "out",
        "bin",
        "obj",
        "vendor"
    )
    private val maxFiles = 10000
    private val maxContentBytes = 500_000L
    private val maxContentLines = 10_000

    /**
     * Scan a directory and return all source files.
     * Uses streaming to avoid loading all files into memory at once.
     */
    fun scan_directory(directory: Path): List<CodeFile> {
        val files = mutableListOf<CodeFile>()

        // Use try-with-resources to ensure stream is closed
        Files.walk(directory).use { stream ->
            stream
                // Filter directories first to avoid walking into excluded dirs
                .filter { path ->
                    val normalized = path.toString().replace('\\', '/').lowercase()
                    // Skip excluded directories early in the pipeline
                    excludedDirNames.none { excluded ->
                        normalized.contains("/$excluded/") || normalized.endsWith("/$excluded")
                    }
                }
                // Filter to regular files only
                .filter { Files.isRegularFile(it) }
                // Filter by extension early (cheap operation)
                .filter { path -> path.extension in supportedExtensions }
                // Limit to max files to prevent memory issues
                .limit(maxFiles.toLong())
                // Convert to CodeFile (expensive operation, done last)
                .forEach { path ->
                    try {
                        files.add(create_code_file(path, directory))
                    } catch (e: Exception) {
                        // Skip files that can't be read (permissions, locked, etc.)
                        System.err.println("[FileScanner] Skipping unreadable file: ${path.fileName}: ${e.message}")
                    }
                }
        }

        return files
    }

    /**
     * Creates a CodeFile object from a path.
     * Reads content, calculates checksums, and extracts basic metadata.
     */
    private fun create_code_file(path: Path, projectRoot: Path): CodeFile {
        val fileSize = Files.size(path)
        val shouldReadContent = fileSize <= maxContentBytes
        val content = if (shouldReadContent) read_file_content(path) else ""

        val lineStats = if (content.isNotEmpty()) {
            calculate_line_stats(content, maxLines = maxContentLines)
        } else {
            LineStats(0, 0, 0, 0)
        }

        val checksum = if (content.isNotEmpty()) calculate_checksum(content) else ""
        val packageName = if (content.isNotEmpty()) extract_package_name(content) else null
        val imports = if (content.isNotEmpty()) extract_imports(content) else emptyList()

        return CodeFile(
            id = java.util.UUID.randomUUID().toString(),
            relativePath = path.relativeTo(projectRoot).toString(),
            absolutePath = path.absolutePathString(),
            language = detect_language(path.extension),  // Return Language enum
            sizeBytes = fileSize,
            lineCount = lineStats.totalLines,
            codeLines = lineStats.codeLines,
            commentLines = lineStats.commentLines,
            blankLines = lineStats.blankLines,
            lastModified = Instant.ofEpochMilli(Files.getLastModifiedTime(path).toMillis()),
            checksum = checksum,
            packageName = packageName,
            imports = imports,
            declaredTypes = emptyList(), // Will be populated by parser
            metrics = FileMetrics(),
            codeContent = content // Store actual code content
        )
    }

    private data class LineStats(
        val totalLines: Int,
        val codeLines: Int,
        val commentLines: Int,
        val blankLines: Int
    )

    /**
     * Reads file content safely.
     */
    private fun read_file_content(path: Path): String {
        return try {
            Files.readString(path)
        } catch (e: Exception) {
            ""
        }
    }

    /**
     * Calculates line statistics from content.
     */
    private fun calculate_line_stats(content: String, maxLines: Int): LineStats {
        var total = 0
        var code = 0
        var comment = 0
        var blank = 0
        try {
            for (line in content.lineSequence()) {
                total += 1
                val t = line.trim()
                when {
                    t.isEmpty() -> blank += 1
                    t.startsWith("//") || t.startsWith("/*") || t.startsWith("*") || t.startsWith("#") -> comment += 1
                    else -> code += 1
                }
                if (total >= maxLines) break
            }
        } catch (_: Exception) {
            // keep zeros
        }
        return LineStats(totalLines = total, codeLines = code, commentLines = comment, blankLines = blank)
    }

    /**
     * Detects language from file extension.
     */
    private fun detect_language(extension: String): Language = when (extension) {
        "java" -> Language.JAVA
        "kt" -> Language.KOTLIN
        "py" -> Language.PYTHON
        "js" -> Language.JAVASCRIPT
        "ts" -> Language.TYPESCRIPT
        "cpp", "cxx", "cc" -> Language.CPP
        "c" -> Language.C
        "cs" -> Language.CSHARP
        "rb" -> Language.RUBY
        "go" -> Language.GO
        "rs" -> Language.RUST
        "swift" -> Language.SWIFT
        "php" -> Language.PHP
        else -> Language.UNKNOWN
    }

    /**
     * Calculates SHA-256 checksum of content.
     */
    private fun calculate_checksum(content: String): String {
        return MessageDigest.getInstance("SHA-256")
            .digest(content.toByteArray())
            .joinToString("") { "%02x".format(it) }
    }

    /**
     * Extracts package name from content.
     */
    private fun extract_package_name(content: String): String? {
        return content.lineSequence()
            .map { it.trim() }
            .firstOrNull { it.startsWith("package ") || it.startsWith("package\t") }
            ?.substringAfter("package ")
            ?.substringBefore(";")
            ?.trim()
    }

    /**
     * Extracts imports from content.
     */
    private fun extract_imports(content: String): List<String> {
        return content.lineSequence()
            .map { it.trim() }
            .filter { it.startsWith("import ") || it.startsWith("import\t") || it.startsWith("from ") }
            .map { 
                if (it.startsWith("from ")) {
                     it.substringAfter("from ").substringBefore(" import").trim()
                } else {
                     it.substringAfter("import ").substringBefore(";").trim() 
                }
            }
            .filter { it.isNotBlank() }
            .toList()
    }
}
