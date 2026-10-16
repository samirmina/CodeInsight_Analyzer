package com.codeinsight.analyzer.storage

import com.codeinsight.analyzer.model.AnalysisReport
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Repository for storing and retrieving analysis reports.
 */
class ReportRepository {
    
    private val reports = mutableMapOf<String, AnalysisReport>()
    private val mutex = Mutex()
    
    suspend fun save(report: AnalysisReport) = mutex.withLock {
        reports[report.id] = report
    }
    
    suspend fun findById(id: String): AnalysisReport? = mutex.withLock {
        reports[id]
    }
    
    suspend fun findAll(): List<AnalysisReport> = mutex.withLock {
        reports.values.toList()
    }
    
    suspend fun delete(id: String): Boolean = mutex.withLock {
        reports.remove(id) != null
    }
    
    suspend fun findByProject(projectName: String): List<AnalysisReport> = mutex.withLock {
        reports.values.filter { it.projectName == projectName }
    }
    
    fun clear() {
        reports.clear()
    }
}
