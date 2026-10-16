package com.codeinsight.analyzer.api.routes

import com.codeinsight.analyzer.api.dto.*
import com.codeinsight.analyzer.api.repository.AnalysisRepository
import com.codeinsight.analyzer.service.CodeAnalyzer
import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import io.ktor.server.response.respondTextWriter
import kotlinx.coroutines.launch
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.filter
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.encodeToString
import org.slf4j.LoggerFactory
import java.io.File
import java.nio.file.Paths
import java.util.concurrent.ConcurrentHashMap

private val logger = LoggerFactory.getLogger("AnalysisRoutes")

// Thread-safe concurrent maps for in-memory caches
private val analyses = ConcurrentHashMap<String, AnalysisResult>()
private val analysisReports = ConcurrentHashMap<String, AnalysisReportDto>()
private val analysisFiles = ConcurrentHashMap<String, List<FileDto>>()
private val analysisRequestMeta = ConcurrentHashMap<String, Pair<String, String>>()

// Persistent storage repository
private val analysisRepository = AnalysisRepository()

@Serializable
data class AnalysisResult(
    val id: String,
    val status: String,
    val progress: Int = 0,
    val message: String? = null,
    val timestamp: String = java.time.Instant.now().toString()
)

@Serializable
data class AnalysisStreamEvent(
    val analysisId: String,
    val status: String,
    val progress: Int,
    val message: String? = null,
    val timestamp: String = java.time.Instant.now().toString()
)

val analysisEventBus = MutableSharedFlow<AnalysisStreamEvent>(
    replay = 1,
    extraBufferCapacity = 128,
    onBufferOverflow = BufferOverflow.DROP_OLDEST
)

/**
 * Emits a stream event to notify clients about analysis progress.
 */
private suspend fun emit_stream_event(id: String, status: String, progress: Int, message: String?) {
    analysisEventBus.emit(AnalysisStreamEvent(analysisId = id, status = status, progress = progress, message = message))
}

val exportDir = java.io.File("analysis-exports").apply { if (!exists()) mkdirs() }

@Serializable
data class FullAnalysisExport(
    val analysisId: String,
    val projectName: String,
    val projectPath: String,
    val exportTime: String,
    val summary: SummaryDto,
    val findings: List<FindingDto>,
    val files: List<FileDto>,
    val metadata: ExportMetadata
)

@Serializable
data class ExportMetadata(
    val totalFiles: Int,
    val totalLines: Int,
    val totalClasses: Int,
    val totalMethods: Int,
    val issuesCount: Int,
    val highComplexityMethods: List<HighComplexityMethodDto>
)

@Serializable
data class HighComplexityMethodDto(
    val name: String,
    val file: String,
    val complexity: Int,
    val lines: Int
)

@Serializable
data class ExportResponse(
    val success: Boolean,
    val message: String? = null,
    val filePath: String? = null,
    val data: FullAnalysisExport? = null,
    val error: String? = null
)

/**
 * Determines the confidence level for a given language.
 */
private fun get_language_confidence(language: String): Int = when (language.uppercase()) {
    "JAVA", "KOTLIN" -> 95
    "TYPESCRIPT", "JAVASCRIPT", "PYTHON" -> 75
    "C", "CPP", "CSHARP" -> 80
    else -> 60
}

/**
 * Calculates the overall confidence score for the analysis based on file types.
 */
private fun calculate_confidence(files: List<FileDto>): ConfidenceDto {
    if (files.isEmpty()) return ConfidenceDto(overall = 0, notes = listOf("No files were analyzed."))
    
    val grouped = files.groupBy { it.language.uppercase() }.mapValues { (_, value) -> value.size }
    val weighted = grouped.entries.sumOf { (lang, count) -> get_language_confidence(lang) * count }
    val overall = if (files.isNotEmpty()) (weighted / files.size).coerceIn(0, 100) else 0
    val byLanguage = grouped.mapValues { (lang, _) -> get_language_confidence(lang) }
    
    val notes = mutableListOf<String>()
    if (grouped.any { (lang, _) -> get_language_confidence(lang) < 80 }) {
        notes.add("Some languages are currently analyzed with heuristic depth.")
    }
    if (files.size > 5000) {
        notes.add("Large codebase size may reduce graph/detail completeness in UI.")
    }
    
    return ConfidenceDto(overall = overall, byLanguage = byLanguage, notes = notes)
}

/**
 * Evaluates the quality gate status based on analysis summary.
 */
private fun calculate_quality_gate(summary: SummaryDto): QualityGateDto {
    return QualityGateDto(
        status = when {
            summary.criticalIssues > 0 -> "FAIL"
            summary.majorIssues > 15 -> "WARN"
            else -> "PASS"
        },
        criticalThreshold = 0,
        majorThreshold = 15,
        currentCritical = summary.criticalIssues,
        currentMajor = summary.majorIssues
    )
}

/**
 * Validates and sanitizes the project path to prevent security issues.
 */
private fun validate_project_path(projectPath: String): File {
    val traversalPatterns = listOf("../", "..\\", "%2e%2e%2f", "%2e%2e/", "..%2f", "%2e%2e%5c")
    for (pattern in traversalPatterns) {
        if (projectPath.contains(pattern, ignoreCase = true)) {
            throw IllegalArgumentException("Security Alert: Path traversal attempt detected.")
        }
    }
    
    val normalizedPath = Paths.get(projectPath).normalize().toString()
    val projectDir = File(normalizedPath)
    
    if (!projectDir.exists()) throw IllegalArgumentException("Project path does not exist: $normalizedPath")
    if (!projectDir.isDirectory) throw IllegalArgumentException("Project path is not a directory: $normalizedPath")
    
    val canonicalPath = try { projectDir.canonicalPath } catch (e: Exception) {
        logger.error("Failed to get canonical path for {}: {}", projectPath, e.message)
        throw IllegalArgumentException("Invalid project path structure", e)
    }
    
    // Prevent access to sensitive system directories
    val blockedPrefixes = listOf("/etc/", "/proc/", "/sys/", "/dev/", "C:\\Windows\\", "C:\\Program Files\\")
    for (prefix in blockedPrefixes) {
        if (canonicalPath.startsWith(prefix, ignoreCase = true)) {
            throw IllegalArgumentException("Access to system directory is strictly prohibited.")
        }
    }
    
    logger.info("Validated project path: {} -> {}", projectPath, canonicalPath)
    return projectDir
}

fun Routing.analysisRoutes(analyzer: CodeAnalyzer) {
    route("/api/v1/analysis") {
        get { 
            call.respond(mapOf("status" to "ready", "message" to "Analysis endpoint is ready"))
        }
        
        get("/status") {
            call.respond(mapOf("status" to "healthy", "version" to "2.1.0-REWORKED"))
        }
        
        post("/start") {
            try {
                val request = call.receive<AnalyzeRequest>()
                val projectDir = validate_project_path(request.projectPath)
                val analysisId = java.util.UUID.randomUUID().toString()
                
                logger.info("[Analysis] Starting analysis for: {} (ID: {})", request.projectPath, analysisId)
                
                val effectiveProjectName = request.projectName ?: projectDir.name
                analysisRequestMeta[analysisId] = effectiveProjectName to request.projectPath
                
                val startTime = System.currentTimeMillis()
                
                emit_stream_event(analysisId, "RUNNING", 10, "Starting analysis...")
                
                // Initial status
                val initialResult = AnalysisResult(id = analysisId, status = "RUNNING", progress = 10, message = "Starting analysis...")
                analyses[analysisId] = initialResult
                analysisRepository.save_analysis_result(analysisId, initialResult)
                
                // Run analysis in background
                launch {
                    try {
                        logger.info("[Analysis][{}] Scanning files...", analysisId)
                        emit_stream_event(analysisId, "RUNNING", 20, "Scanning files...")
                        
                        // Perform actual analysis
                        val report = analyzer.analyze(request.projectPath, effectiveProjectName)
                        
                        emit_stream_event(analysisId, "RUNNING", 85, "Building report...")
                        val durationMs = System.currentTimeMillis() - startTime
                        
                        logger.info("[Analysis][{}] Analysis completed with {} findings", analysisId, report.findings.size)
                        
                        // Convert internal model to DTOs
                        val filesDto = report.files.map { file ->
                            val fileIssues = report.findings.count { f -> f.filePath == file.relativePath }
                            val severity = when {
                                fileIssues == 0 -> "none"
                                report.findings.any { f -> f.filePath == file.relativePath && f.severity.name == "CRITICAL" } -> "critical"
                                report.findings.any { f -> f.filePath == file.relativePath && f.severity.name == "MAJOR" } -> "major"
                                else -> "minor"
                            }
                            
                            FileDto(
                                id = file.id,
                                name = file.relativePath.substringAfterLast('/').substringAfterLast('\\'),
                                path = file.relativePath,
                                language = file.language.toString(),
                                lines = file.lineCount,
                                size = file.sizeBytes,
                                codeContent = file.codeContent,
                                issues = fileIssues,
                                severity = severity
                            )
                        }
                        
                        analysisFiles[analysisId] = filesDto
                        analysisRepository.save_analysis_files(analysisId, filesDto)
                        
                        val summaryDto = SummaryDto(
                            totalFiles = report.summary.totalFiles,
                            totalLinesOfCode = report.summary.totalLinesOfCode,
                            totalClasses = report.summary.totalClasses,
                            totalMethods = report.summary.totalMethods,
                            criticalIssues = report.summary.criticalIssues,
                            majorIssues = report.summary.majorIssues,
                            minorIssues = report.summary.minorIssues
                        )
                        
                        val findingsDtos = report.findings.map { finding ->
                            FindingDto(
                                id = finding.id ?: "unknown",
                                ruleId = finding.ruleId ?: "unknown",
                                ruleName = finding.ruleName ?: "Unknown Rule",
                                severity = finding.severity.name,
                                category = finding.category.name,
                                message = finding.message ?: "No message",
                                filePath = finding.filePath ?: "Unknown",
                                startLine = finding.startLine ?: 0,
                                endLine = finding.endLine ?: 0
                            )
                        }
                        
                        val reportDto = AnalysisReportDto(
                            summary = summaryDto,
                            findings = findingsDtos,
                            projectName = effectiveProjectName,
                            projectPath = request.projectPath,
                            durationMs = durationMs,
                            confidence = calculate_confidence(filesDto),
                            qualityGate = calculate_quality_gate(summaryDto)
                        )
                        
                        analysisReports[analysisId] = reportDto
                        analysisRepository.save_analysis_report(analysisId, reportDto)
                        
                        logger.info("[Analysis][{}] Report stored successfully", analysisId)
                        
                        // Update status
                        val completedResult = AnalysisResult(id = analysisId, status = "COMPLETED", progress = 100, message = "Analysis completed: ${report.findings.size} findings")
                        analyses[analysisId] = completedResult
                        analysisRepository.save_analysis_result(analysisId, completedResult)
                        
                        emit_stream_event(analysisId, "COMPLETED", 100, "Analysis completed: ${report.findings.size} findings")
                        
                    } catch (e: Exception) {
                        logger.error("[Analysis][{}] ERROR: {}", analysisId, e.message, e)
                        val failedResult = AnalysisResult(id = analysisId, status = "FAILED", progress = 0, message = "Error: ${e.message}")
                        analyses[analysisId] = failedResult
                        analysisRepository.save_analysis_result(analysisId, failedResult)
                        emit_stream_event(analysisId, "FAILED", 0, "Error: ${e.message}")
                    }
                }
                
                call.respond(AnalyzeResponse(
                    analysisId = analysisId,
                    status = "RUNNING",
                    message = "Analysis started",
                    projectPath = request.projectPath
                ))
                
            } catch (e: Exception) {
                logger.error("[Analysis] ERROR: {}", e.message, e)
                call.respond(HttpStatusCode.BadRequest, mapOf("error" to (e.message ?: "Unknown error")))
            }
        }
        
        get("/status/{id}") {
            val id = call.parameters["id"] ?: run {
                call.respond(HttpStatusCode.BadRequest, mapOf("error" to "Analysis ID required"))
                return@get
            }
            
            var result = analyses[id]
            if (result == null) {
                result = analysisRepository.get_analysis_result(id)
                result?.let { analyses[id] = it }
            }
            
            if (result != null) {
                call.respond(AnalysisStatusResponse(
                    id = result.id,
                    status = result.status,
                    progress = result.progress,
                    message = result.message
                ))
            } else {
                call.respond(HttpStatusCode.NotFound, mapOf("error" to "Analysis not found"))
            }
        }
        
        get("/stream/{id}") {
            val id = call.parameters["id"] ?: run {
                call.respond(HttpStatusCode.BadRequest, mapOf("error" to "Analysis ID required"))
                return@get
            }
            
            call.response.cacheControl(CacheControl.NoCache(null))
            call.respondTextWriter(contentType = ContentType.Text.EventStream) {
                write(": connected\n\n")
                flush()
                
                analysisEventBus.filter { it.analysisId == id }.collect { ev ->
                    val payload = Json.encodeToString(AnalysisStreamEvent.serializer(), ev)
                    write("event: status\n")
                    write("data: $payload\n\n")
                    flush()
                }
            }
        }
        
        get("/results/{id}") {
            val id = call.parameters["id"] ?: run {
                call.respond(HttpStatusCode.BadRequest, mapOf("error" to "Analysis ID required"))
                return@get
            }
            
            // Check if analysis is completed
            var result = analyses[id]
            if (result == null) {
                result = analysisRepository.get_analysis_result(id)
                result?.let { analyses[id] = it }
            }
            
            if (result?.status == "COMPLETED") {
                var report = analysisReports[id]
                if (report == null) {
                    report = analysisRepository.get_analysis_report(id)
                    report?.let { analysisReports[id] = it }
                }
                
                if (report != null) {
                    call.respond(report)
                } else {
                    logger.warn("[Results] Report not found for: {}", id)
                    call.respond(HttpStatusCode.NotFound, mapOf("error" to "Report not found"))
                }
            } else {
                if (result != null) {
                    call.respond(HttpStatusCode.BadRequest, mapOf("error" to "Analysis $id is still ${result.status}"))
                } else {
                    call.respond(HttpStatusCode.NotFound, mapOf("error" to "Analysis not found"))
                }
            }
        }
        
        get("/files/{id}") {
            val id = call.parameters["id"] ?: run {
                call.respond(HttpStatusCode.BadRequest, mapOf("error" to "Analysis ID required"))
                return@get
            }
            
            var files = analysisFiles[id]
            if (files == null) {
                files = analysisRepository.get_analysis_files(id)
                files?.let { analysisFiles[id] = it }
            }
            
            if (files != null) {
                call.respond(files)
            } else {
                call.respond(HttpStatusCode.NotFound, mapOf("error" to "Files not found"))
            }
        }
        
        get("/export/{id}") {
            val id = call.parameters["id"] ?: run {
                call.respond(HttpStatusCode.BadRequest, mapOf("error" to "Analysis ID required"))
                return@get
            }
            
            val report = analysisReports[id] ?: analysisRepository.get_analysis_report(id)?.also { analysisReports[id] = it }
            val files = analysisFiles[id] ?: analysisRepository.get_analysis_files(id)?.also { analysisFiles[id] = it }
            val projectMeta = analysisRequestMeta[id]
            
            if (report != null && files != null) {
                try {
                    val export = FullAnalysisExport(
                        analysisId = id,
                        projectName = report.projectName ?: projectMeta?.first ?: "Analysis Export",
                        projectPath = report.projectPath ?: projectMeta?.second ?: "Unknown",
                        exportTime = java.time.Instant.now().toString(),
                        summary = report.summary,
                        findings = report.findings,
                        files = files,
                        metadata = ExportMetadata(
                            totalFiles = report.summary.totalFiles,
                            totalLines = report.summary.totalLinesOfCode,
                            totalClasses = report.summary.totalClasses,
                            totalMethods = report.summary.totalMethods,
                            issuesCount = report.findings.size,
                            highComplexityMethods = report.findings
                                .filter { f -> f.ruleName.contains("Complexity", ignoreCase = true) }
                                .map { f -> 
                                    HighComplexityMethodDto(
                                        name = f.ruleName, 
                                        file = f.filePath, 
                                        complexity = 0, 
                                        lines = ((f.endLine ?: 0) - (f.startLine ?: 0)).coerceAtLeast(0)
                                    ) 
                                }
                        )
                    )
                    
                    val fileName = "analysis-${id}.json"
                    val file = java.io.File(exportDir, fileName)
                    val json = Json { prettyPrint = true }.encodeToString(FullAnalysisExport.serializer(), export)
                    file.writeText(json)
                    
                    logger.info("[Export] Saved analysis to: {}", file.absolutePath)
                    
                    call.respond(ExportResponse(
                        success = true,
                        message = "Analysis exported successfully",
                        filePath = file.absolutePath,
                        data = export
                    ))
                } catch (e: Exception) {
                    logger.error("[Export] Error: {}", e.message, e)
                    call.respond(ExportResponse(
                        success = false,
                        error = e.message ?: "Unknown export error"
                    ))
                }
            } else {
                call.respond(HttpStatusCode.NotFound, mapOf("error" to "Analysis not found"))
            }
        }
        
        get("/download/{id}") {
            val id = call.parameters["id"] ?: run {
                call.respond(HttpStatusCode.BadRequest, mapOf("error" to "Analysis ID required"))
                return@get
            }
            
            val report = analysisReports[id] ?: analysisRepository.get_analysis_report(id)?.also { analysisReports[id] = it }
            val files = analysisFiles[id] ?: analysisRepository.get_analysis_files(id)?.also { analysisFiles[id] = it }
            val projectMeta = analysisRequestMeta[id]
            
            if (report != null && files != null) {
                try {
                    val export = FullAnalysisExport(
                        analysisId = id,
                        projectName = report.projectName ?: projectMeta?.first ?: "Analysis Export",
                        projectPath = report.projectPath ?: projectMeta?.second ?: "Unknown",
                        exportTime = java.time.Instant.now().toString(),
                        summary = report.summary,
                        findings = report.findings,
                        files = files,
                        metadata = ExportMetadata(
                            totalFiles = report.summary.totalFiles,
                            totalLines = report.summary.totalLinesOfCode,
                            totalClasses = report.summary.totalClasses,
                            totalMethods = report.summary.totalMethods,
                            issuesCount = report.findings.size,
                            highComplexityMethods = report.findings
                                .filter { f -> f.ruleName.contains("Complexity", ignoreCase = true) }
                                .map { f -> 
                                    HighComplexityMethodDto(
                                        name = f.ruleName, 
                                        file = f.filePath, 
                                        complexity = 0, 
                                        lines = ((f.endLine ?: 0) - (f.startLine ?: 0)).coerceAtLeast(0)
                                    ) 
                                }
                        )
                    )
                    
                    val json = Json { prettyPrint = true }.encodeToString(FullAnalysisExport.serializer(), export)
                    
                    call.response.headers.append(HttpHeaders.ContentType, "application/json")
                    call.response.headers.append(HttpHeaders.ContentDisposition, "attachment; filename=\"analysis-${id}.json\"")
                    call.respondText(json)
                } catch (e: Exception) {
                    call.respond(HttpStatusCode.InternalServerError, mapOf("error" to "Error: ${e.message}"))
                }
            } else {
                call.respond(HttpStatusCode.NotFound, mapOf("error" to "Analysis not found"))
            }
        }
    }
}
