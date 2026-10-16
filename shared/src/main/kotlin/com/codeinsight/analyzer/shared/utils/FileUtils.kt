package com.codeinsight.analyzer.shared.utils

import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.absolutePathString
import kotlin.io.path.exists

/**
 * File utility functions.
 */
object FileUtils {
    
    fun requireExists(path: Path): Path {
        require(path.exists()) { "Path does not exist: ${path.absolutePathString()}" }
        return path
    }
    
    fun requireDirectory(path: Path): Path {
        requireExists(path)
        require(Files.isDirectory(path)) { "Path is not a directory: ${path.absolutePathString()}" }
        return path
    }
    
    fun requireFile(path: Path): Path {
        requireExists(path)
        require(Files.isRegularFile(path)) { "Path is not a file: ${path.absolutePathString()}" }
        return path
    }
    
    fun createDirectories(path: Path): Path {
        return Files.createDirectories(path)
    }
    
    fun deleteRecursively(path: Path) {
        if (Files.isDirectory(path)) {
            Files.list(path).use { stream ->
                stream.forEach { deleteRecursively(it) }
            }
            Files.deleteIfExists(path)
        } else {
            Files.deleteIfExists(path)
        }
    }
    
    fun isSourceFile(path: Path): Boolean {
        val extension = path.fileName.toString().substringAfterLast('.', "")
        return extension in setOf("java", "kt", "py", "js", "ts")
    }
}
