package com.codeinsight.analyzer.storage

import com.codeinsight.analyzer.model.AnalysisReport
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.slf4j.LoggerFactory
import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.time.Instant
import java.time.format.DateTimeFormatter

/**
 * Filesystem-based persistent storage for analysis reports.
 * Stores reports as JSON files with automatic cleanup of old reports.
 */
class FileBasedReportRepository(
    private val basePath: String = "./analysis-data/reports",
    private val maxHistorySize: Int = 100,
    private val cleanupOlderThanDays: Int = 30
) {
    private val logger = LoggerFactory.getLogger(FileBasedReportRepository::class.java)
    
    private val json = Json {
        prettyPrint = true
        isLenient = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val reports = mutableMapOf<String, AnalysisReport>()
    private val mutex = Mutex()

    init {
        // Create base directory if it doesn't exist
        val baseDir = File(basePath)
        if (!baseDir.exists()) {
            try {
                baseDir.mkdirs()
                logger.info("Created report storage directory: {}", basePath)
            } catch (e: SecurityException) {
                logger.error("Failed to create report storage directory: {}. Permission denied.", basePath, e)
                throw IOException("Cannot create report storage directory: $basePath. Check file permissions.", e)
            } catch (e: Exception) {
                logger.error("Failed to create report storage directory: {}", basePath, e)
                throw IOException("Cannot create report storage directory: $basePath", e)
            }
        }

        // Load existing reports from disk
        loadFromDisk()
    }

    /**
     * Save a report to both memory and disk
     * @throws IllegalArgumentException if report is invalid
     * @throws IOException if disk persistence fails
     */
    suspend fun save(report: AnalysisReport) = withContext(Dispatchers.IO) {
        mutex.withLock {
            // Validate report before saving
            validateReport(report)
            reports[report.id] = report
            persistToDisk(report)
            cleanupOldReports()
        }
    }

    /**
     * Validate report data before persistence.
     * @throws IllegalArgumentException if report is invalid
     */
    private fun validateReport(report: AnalysisReport) {
        val errors = mutableListOf<String>()
        
        // Required fields validation
        if (report.id.isBlank()) {
            errors.add("Report ID cannot be blank")
        }
        
        if (report.projectName.isBlank()) {
            errors.add("Project name cannot be blank")
        }
        
        if (report.projectRoot.isBlank()) {
            errors.add("Project root cannot be blank")
        }
        
        // Date validation
        if (report.analysisStartTime.isAfter(report.analysisEndTime)) {
            errors.add("Analysis start time must be before end time")
        }
        
        // Duration validation
        if (report.durationMs < 0) {
            errors.add("Duration cannot be negative")
        }
        
        // Summary validation
        if (report.summary.totalFiles < 0) {
            errors.add("Total files cannot be negative")
        }
        
        // Findings validation - check for null/blank required fields
        report.findings.forEachIndexed { index, finding ->
            if (finding.message.isNullOrBlank()) {
                errors.add("Finding #$index has blank message")
            }
            if (finding.severity == null) {
                errors.add("Finding #$index has null severity")
            }
        }
        
        if (errors.isNotEmpty()) {
            throw IllegalArgumentException("Invalid report: ${errors.joinToString("; ")}")
        }
    }

    /**
     * Find report by ID (checks memory first, then disk)
     */
    suspend fun findById(id: String): AnalysisReport? = withContext(Dispatchers.IO) {
        mutex.withLock {
            reports[id] ?: loadFromDisk(id)
        }
    }

    /**
     * Get all reports from memory
     */
    suspend fun findAll(): List<AnalysisReport> = withContext(Dispatchers.IO) {
        mutex.withLock {
            reports.values.toList()
        }
    }

    /**
     * Delete a report from both memory and disk
     */
    suspend fun delete(id: String): Boolean = withContext(Dispatchers.IO) {
        mutex.withLock {
            val removed = reports.remove(id) != null
            deleteFromDisk(id)
            removed
        }
    }

    /**
     * Find reports by project name
     */
    suspend fun findByProject(projectName: String): List<AnalysisReport> = withContext(Dispatchers.IO) {
        mutex.withLock {
            reports.values.filter { it.projectName == projectName }
        }
    }

    /**
     * Get recent reports (sorted by analysis time, newest first)
     */
    suspend fun findRecent(limit: Int = 10): List<AnalysisReport> = withContext(Dispatchers.IO) {
        mutex.withLock {
            reports.values
                .sortedByDescending { it.analysisStartTime }
                .take(limit)
        }
    }

    /**
     * Clear all reports from memory (disk data remains)
     */
    fun clear() {
        reports.clear()
    }

    /**
     * Persist a single report to disk
     * @throws IOException if writing to disk fails
     */
    private fun persistToDisk(report: AnalysisReport) {
        try {
            val file = File(basePath, "${report.id}.json")
            file.writeText(json.encodeToString(report))
            logger.debug("Persisted report {} to disk: {}", report.id, file.absolutePath)
        } catch (e: IOException) {
            logger.error("Failed to persist report {} to disk: {}. Check disk space and permissions.", report.id, e.message, e)
            throw IOException("Failed to save report ${report.id} to disk", e)
        } catch (e: SecurityException) {
            logger.error("Permission denied while persisting report {}: {}", report.id, e.message, e)
            throw IOException("Permission denied while saving report ${report.id}", e)
        } catch (e: Exception) {
            logger.error("Unexpected error persisting report {}: {}", report.id, e.message, e)
            throw IOException("Failed to save report ${report.id}", e)
        }
    }

    /**
     * Delete a report from disk
     * Logs warning but doesn't throw if file doesn't exist (expected behavior)
     * @throws IOException if deletion fails due to permission or I/O error
     */
    private fun deleteFromDisk(id: String): Boolean {
        val file = File(basePath, "$id.json")
        if (!file.exists()) {
            logger.debug("Report file {} does not exist, nothing to delete", id)
            return false
        }
        return try {
            val deleted = file.delete()
            if (deleted) {
                logger.debug("Deleted report file: {}", file.absolutePath)
            } else {
                logger.warn("Failed to delete report file: {}", file.absolutePath)
            }
            deleted
        } catch (e: SecurityException) {
            logger.error("Permission denied while deleting report {}: {}", id, e.message, e)
            throw IOException("Permission denied while deleting report $id", e)
        } catch (e: Exception) {
            logger.error("Error deleting report {}: {}", id, e.message, e)
            throw IOException("Failed to delete report $id", e)
        }
    }

    /**
     * Load a specific report from disk
     * @return The report or null if not found
     * @throws IOException if reading/parsing fails (corrupt file)
     */
    private fun loadFromDisk(id: String): AnalysisReport? {
        val file = File(basePath, "$id.json")
        if (!file.exists()) {
            return null
        }
        return try {
            val report = json.decodeFromString<AnalysisReport>(file.readText())
            logger.debug("Loaded report {} from disk: {}", id, file.absolutePath)
            report
        } catch (e: kotlinx.serialization.SerializationException) {
            logger.error("Corrupt report file {}: Invalid JSON format. File will be ignored.", id, e)
            throw IOException("Corrupt report file: $id. Invalid JSON format.", e)
        } catch (e: IOException) {
            logger.error("Failed to read report {} from disk: {}", id, e.message, e)
            throw IOException("Failed to read report $id from disk", e)
        } catch (e: Exception) {
            logger.error("Unexpected error loading report {}: {}", id, e.message, e)
            throw IOException("Failed to load report $id", e)
        }
    }

    /**
     * Load all reports from disk into memory
     * Logs warnings for individual file failures but continues loading
     */
    private fun loadFromDisk() {
        try {
            val dir = File(basePath)
            if (!dir.exists()) {
                logger.info("Report storage directory does not exist yet: {}", basePath)
                return
            }
            
            val files = dir.listFiles { f -> f.extension == "json" } ?: return

            var successCount = 0
            var failureCount = 0
            
            for (file in files) {
                try {
                    val report = json.decodeFromString<AnalysisReport>(file.readText())
                    reports[report.id] = report
                    successCount++
                } catch (e: Exception) {
                    failureCount++
                    logger.error("Failed to load {}: {}. File will be skipped.", file.name, e.message, e)
                }
            }

            logger.info("Loaded {} reports from disk ({} successful, {} failed)", reports.size, successCount, failureCount)
        } catch (e: SecurityException) {
            logger.error("Permission denied accessing report directory: {}", basePath, e)
            throw IOException("Permission denied accessing report directory: $basePath", e)
        } catch (e: Exception) {
            logger.error("Failed to load reports from disk: {}", e.message, e)
            throw IOException("Failed to load reports from disk", e)
        }
    }

    /**
     * Cleanup old reports based on age and max history size
     * Logs errors but doesn't throw to avoid disrupting normal operations
     */
    private fun cleanupOldReports() {
        try {
            val now = Instant.now()
            val cutoff = now.minusSeconds(cleanupOlderThanDays.toLong() * 24 * 60 * 60)

            // Remove old reports from memory and disk
            val toRemove = reports.filterValues { report ->
                report.analysisEndTime.isBefore(cutoff)
            }.keys

            var cleanedCount = 0
            for (id in toRemove) {
                try {
                    reports.remove(id)
                    deleteFromDisk(id)
                    cleanedCount++
                    logger.info("Cleaned up old report: {}", id)
                } catch (e: Exception) {
                    logger.error("Failed to cleanup old report {}: {}", id, e.message, e)
                    // Continue with other reports
                }
            }

            // Enforce max history size
            if (reports.size > maxHistorySize) {
                val sortedByAge = reports.values.sortedBy { it.analysisStartTime }
                val excessCount = reports.size - maxHistorySize

                for (i in 0 until excessCount) {
                    try {
                        val oldReport = sortedByAge[i]
                        reports.remove(oldReport.id)
                        deleteFromDisk(oldReport.id)
                        cleanedCount++
                        logger.info("Cleaned up excess report: {}", oldReport.id)
                    } catch (e: Exception) {
                        logger.error("Failed to cleanup excess report {}: {}", sortedByAge[i].id, e.message, e)
                        // Continue with other reports
                    }
                }
            }
            
            if (cleanedCount > 0) {
                logger.info("Cleanup completed: {} reports removed", cleanedCount)
            }
        } catch (e: Exception) {
            logger.error("Unexpected error during report cleanup: {}", e.message, e)
            // Don't rethrow - cleanup failures shouldn't break normal operations
        }
    }

    /**
     * Get storage statistics
     */
    suspend fun getStats(): RepositoryStats = withContext(Dispatchers.IO) {
        mutex.withLock {
            val dir = File(basePath)
            val totalSizeBytes = dir.walkTopDown()
                .filter { it.isFile }
                .sumOf { it.length() }

            val sortedReports = reports.values.sortedBy { report -> report.analysisStartTime }
            
            RepositoryStats(
                totalReports = reports.size,
                storageUsedBytes = totalSizeBytes,
                storageUsedMB = totalSizeBytes / (1024.0 * 1024.0),
                basePath = basePath,
                oldestReport = sortedReports.firstOrNull()?.analysisStartTime,
                newestReport = sortedReports.lastOrNull()?.analysisStartTime
            )
        }
    }
}

/**
 * Statistics about the repository
 */
data class RepositoryStats(
    val totalReports: Int,
    val storageUsedBytes: Long,
    val storageUsedMB: Double,
    val basePath: String,
    val oldestReport: Instant?,
    val newestReport: Instant?
)
