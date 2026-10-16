package com.codeinsight.analyzer.tests.core

import com.codeinsight.analyzer.core.scanner.FileScanner
import com.codeinsight.analyzer.core.scanner.Language
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue

/**
 * Unit tests for FileScanner using JUnit 5.
 * 
 * Note: Using JUnit 5 Assertions consistently (not mixing with kotlin.test)
 */
class FileScannerTest {

    private lateinit var scanner: FileScanner

    @TempDir
    lateinit var tempDir: Path

    @BeforeEach
    fun setup() {
        scanner = FileScanner()
    }

    @Test
    fun `should scan Java files`() {
        // Create test file
        val javaFile = tempDir.resolve("Test.java")
        javaFile.toFile().writeText("""
            public class Test {
                public static void main(String[] args) {
                    System.out.println("Hello");
                }
            }
        """.trimIndent())

        val files = scanner.scan(tempDir)

        assertEquals(1, files.size, "Expected exactly one file to be scanned")
        assertEquals(Language.JAVA, files.first().language, "Expected detected language to be JAVA")
    }

    @Test
    fun `should scan Kotlin files`() {
        val ktFile = tempDir.resolve("Test.kt")
        ktFile.toFile().writeText("""
            class Test {
                fun main() {
                    println("Hello")
                }
            }
        """.trimIndent())

        val files = scanner.scan(tempDir)

        assertEquals(1, files.size, "Expected exactly one file to be scanned")
        assertEquals(Language.KOTLIN, files.first().language, "Expected detected language to be KOTLIN")
    }

    @Test
    fun `should ignore non-source files`() {
        tempDir.resolve("readme.txt").toFile().writeText("README")
        tempDir.resolve("config.xml").toFile().writeText("<config/>")

        val files = scanner.scan(tempDir)

        assertTrue(files.isEmpty(), "Expected no source files to be found")
    }
}
