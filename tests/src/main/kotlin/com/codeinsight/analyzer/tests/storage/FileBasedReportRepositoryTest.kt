package com.codeinsight.analyzer.tests.storage

import com.codeinsight.analyzer.model.*
import com.codeinsight.analyzer.storage.FileBasedReportRepository
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File
import java.time.Instant
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertFailsWith

/**
 * Unit tests for FileBasedReportRepository.
 * Tests validation, persistence, and retrieval of analysis reports.
 */
class FileBasedReportRepositoryTest {

    @TempDir
    lateinit var tempDir: File

    private lateinit var repository: FileBasedReportRepository

    @BeforeEach
    fun setup() {
        repository = FileBasedReportRepository(basePath = tempDir.absolutePath)
    }

    @Test
    fun `should save and retrieve report`() = runBlocking {
        // Given
        val report = createValidReport(id = "test-123")

        // When
        repository.save(report)
        val retrieved = repository.findById("test-123")

        // Then
        assertNotNull(retrieved)
        assertEquals("test-123", retrieved.id)
        assertEquals("Test Project", retrieved.projectName)
    }

    @Test
    fun `should fail to save report with blank ID`() = runBlocking {
        // Given
        val report = createValidReport(id = "   ")

        // When/Then
        assertFailsWith<IllegalArgumentException> {
            repository.save(report)
        }
    }

    @Test
    fun `should fail to save report with blank project name`() = runBlocking {
        // Given
        val report = createValidReport(projectName = "")

        // When/Then
        assertFailsWith<IllegalArgumentException> {
            repository.save(report)
        }
    }

    @Test
    fun `should fail to save report with negative duration`() = runBlocking {
        // Given
        val report = createValidReport(durationMs = -100)

        // When/Then
        assertFailsWith<IllegalArgumentException> {
            repository.save(report)
        }
    }

    @Test
    fun `should fail to save report with invalid time range`() = runBlocking {
        // Given
        val startTime = Instant.now()
        val endTime = startTime.minusSeconds(100) // End before start - invalid

        val report = createValidReport(analysisStartTime = startTime, analysisEndTime = endTime)

        // When/Then
        assertFailsWith<IllegalArgumentException> {
            repository.save(report)
        }
    }

    @Test
    fun `should return null for non-existent report`() = runBlocking {
        // When
        val result = repository.findById("non-existent-id")

        // Then
        assertNull(result)
    }

    @Test
    fun `should delete report successfully`() = runBlocking {
        // Given
        val report = createValidReport(id = "to-delete")
        repository.save(report)

        // When
        val deleted = repository.delete("to-delete")
        val retrieved = repository.findById("to-delete")

        // Then
        assertEquals(true, deleted)
        assertNull(retrieved)
    }

    @Test
    fun `should find recent reports sorted by time`() = runBlocking {
        // Given
        val report1 = createValidReport(id = "1", analysisStartTime = Instant.parse("2024-01-01T00:00:00Z"))
        val report2 = createValidReport(id = "2", analysisStartTime = Instant.parse("2024-01-02T00:00:00Z"))
        val report3 = createValidReport(id = "3", analysisStartTime = Instant.parse("2024-01-03T00:00:00Z"))

        repository.save(report1)
        repository.save(report2)
        repository.save(report3)

        // When
        val recent = repository.findRecent(2)

        // Then
        assertEquals(2, recent.size)
        assertEquals("3", recent[0].id) // Newest first
        assertEquals("2", recent[1].id)
    }

    @Test
    fun `should get repository stats`() = runBlocking {
        // Given
        repository.save(createValidReport(id = "stat-1"))
        repository.save(createValidReport(id = "stat-2"))

        // When
        val stats = repository.getStats()

        // Then
        assertEquals(2, stats.totalReports)
        assertEquals(tempDir.absolutePath, stats.basePath)
    }

    private fun createValidReport(
        id: String = "test-id",
        projectName: String = "Test Project",
        durationMs: Long = 1000,
        analysisStartTime: Instant = Instant.now().minusSeconds(100),
        analysisEndTime: Instant = Instant.now()
    ): AnalysisReport {
        return AnalysisReport(
            id = id,
            projectName = projectName,
            projectRoot = "/test/path",
            analysisStartTime = analysisStartTime,
            analysisEndTime = analysisEndTime,
            durationMs = durationMs,
            summary = AnalysisSummary(
                totalFiles = 10,
                totalLinesOfCode = 500,
                totalClasses = 5,
                totalMethods = 20,
                totalFunctions = 20,
                languageDistribution = mapOf("JAVA" to 10),
                averageCyclomaticComplexity = 5.0,
                averageMethodLength = 25.0,
                couplingScore = 0.3,
                cohesionScore = 0.7,
                technicalDebtScore = 0.2,
                bestPracticesScore = 0.8,
                criticalIssues = 0,
                majorIssues = 2,
                minorIssues = 5,
                codeSmellsCount = 3
            ),
            files = emptyList(),
            classes = emptyList(),
            functions = emptyList(),
            dependencyGraph = DependencyGraphData(emptyList(), emptyList(), emptyList(), null, emptyList()),
            findings = listOf(
                QualityFinding(
                    ruleId = "TEST-001",
                    ruleName = "Test Rule",
                    severity = Severity.MAJOR,
                    category = FindingCategory.COMPLEXITY,
                    message = "Test finding message",
                    description = "Test description",
                    filePath = "/test/file.java",
                    startLine = 10,
                    endLine = 20
                )
            ),
            aiExplanations = emptyList(),
            recommendations = emptyList(),
            metadata = AnalysisMetadata(
                analyzerVersion = "test-1.0.0",
                jdkVersion = "21",
                parsersUsed = listOf("JavaParser"),
                rulesExecuted = 5,
                aiModelUsed = "Test",
                configuration = emptyMap()
            )
        )
    }
}
