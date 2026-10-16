package com.codeinsight.analyzer.api.repository

import com.codeinsight.analyzer.api.dto.AnalysisReportDto
import com.codeinsight.analyzer.api.dto.FileDto
import com.codeinsight.analyzer.api.routes.AnalysisResult
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.time.Instant

/**
 * File-based repository for persisting analysis results.
 * Stores analysis data in JSON files to survive server restarts.
 * This class handles all data persistence logic for the API.
 */
class AnalysisRepository {

    private val storageDir = File("data/analyses").apply {
        if (!exists()) {
            mkdirs()
        }
    }

    private val json = Json {
        prettyPrint = true
        isLenient = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    /**
     * Saves the status and metadata of an analysis.
     */
    fun save_analysis_result(analysisId: String, result: AnalysisResult) {
        val file = get_analysis_result_file(analysisId)
        val content = json.encodeToString(result)
        write_to_file(file, content)
        println("[Repository] Saved analysis result: $analysisId")
    }

    /**
     * Saves the detailed analysis report, including summary and findings.
     */
    fun save_analysis_report(analysisId: String, report: AnalysisReportDto) {
        val file = get_analysis_report_file(analysisId)
        val content = json.encodeToString(report)
        write_to_file(file, content)
        println("[Repository] Saved analysis report: $analysisId")
    }

    /**
     * Saves the list of analyzed files and their metrics.
     */
    fun save_analysis_files(analysisId: String, files: List<FileDto>) {
        val file = get_analysis_files_file(analysisId)
        val content = json.encodeToString(files)
        write_to_file(file, content)
        println("[Repository] Saved analysis files: $analysisId (${files.size} files)")
    }

    /**
     * Retrieves the status and metadata of an analysis by its ID.
     */
    fun get_analysis_result(analysisId: String): AnalysisResult? {
        val file = get_analysis_result_file(analysisId)
        return read_from_file(file)
    }

    /**
     * Retrieves the detailed analysis report by its ID.
     */
    fun get_analysis_report(analysisId: String): AnalysisReportDto? {
        val file = get_analysis_report_file(analysisId)
        return read_from_file(file)
    }

    /**
     * Retrieves the list of analyzed files by analysis ID.
     */
    fun get_analysis_files(analysisId: String): List<FileDto>? {
        val file = get_analysis_files_file(analysisId)
        return read_from_file(file)
    }

    /**
     * Checks if an analysis result exists for the given ID.
     */
    fun analysis_exists(analysisId: String): Boolean {
        return get_analysis_result_file(analysisId).exists()
    }

    /**
     * Deletes all data associated with a specific analysis ID.
     */
    fun delete_analysis(analysisId: String): Boolean {
        val resultFile = get_analysis_result_file(analysisId)
        val reportFile = get_analysis_report_file(analysisId)
        val filesFile = get_analysis_files_file(analysisId)

        var deleted = false
        if (resultFile.exists() && resultFile.delete()) deleted = true
        if (reportFile.exists() && reportFile.delete()) deleted = true
        if (filesFile.exists() && filesFile.delete()) deleted = true

        if (deleted) {
            println("[Repository] Deleted analysis: $analysisId")
        }

        return deleted
    }

    /**
     * Retrieves a list of all analysis IDs, sorted by most recent first.
     */
    fun get_all_analysis_ids(): List<String> {
        val resultFiles = storageDir.listFiles { file ->
            file.name.endsWith("_result.json")
        } ?: return emptyList()

        return resultFiles
            .map { it.name.substringBeforeLast("_result.json") }
            .sortedByDescending { id ->
                get_analysis_result(id)?.timestamp?.let {
                    try {
                        Instant.parse(it)
                    } catch (e: Exception) {
                        Instant.MIN
                    }
                } ?: Instant.MIN
            }
    }

    /**
     * Returns the absolute path to the storage directory.
     */
    fun get_storage_path(): String = storageDir.absolutePath

    /**
     * Calculates the total size of stored analysis data in bytes.
     */
    fun get_storage_size(): Long {
        return storageDir.walkTopDown()
            .filter { it.isFile }
            .map { it.length() }
            .sum()
    }

    // --- Helper functions ---

    private fun get_analysis_result_file(analysisId: String): File {
        return File(storageDir, "${analysisId}_result.json")
    }

    private fun get_analysis_report_file(analysisId: String): File {
        return File(storageDir, "${analysisId}_report.json")
    }

    private fun get_analysis_files_file(analysisId: String): File {
        return File(storageDir, "${analysisId}_files.json")
    }

    private fun write_to_file(file: File, content: String) {
        try {
            file.writeText(content)
        } catch (e: Exception) {
            System.err.println("[Repository] Error writing to file ${file.name}: ${e.message}")
        }
    }

    private inline fun <reified T> read_from_file(file: File): T? {
        if (!file.exists()) return null
        return try {
            json.decodeFromString<T>(file.readText())
        } catch (e: Exception) {
            System.err.println("[Repository] Error reading from file ${file.name}: ${e.message}")
            null
        }
    }
}
