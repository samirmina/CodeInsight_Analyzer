package com.codeinsight.analyzer.shared.concurrency

import kotlinx.coroutines.*

/**
 * Parallel analyzer using coroutines for concurrent processing.
 */
class ParallelAnalyzer {
    
    private val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())
    
    suspend fun <T, R> mapAsync(
        items: List<T>,
        transform: suspend (T) -> R
    ): List<R> = coroutineScope {
        items.map { async { transform(it) } }.awaitAll()
    }
    
    suspend fun <T> processParallel(
        items: List<T>,
        process: suspend (T) -> Unit
    ) = coroutineScope {
        items.chunked(getParallelism()).forEach { chunk ->
            chunk.map { async { process(it) } }.awaitAll()
        }
    }
    
    fun getParallelism(): Int = Runtime.getRuntime().availableProcessors()
    
    fun close() {
        scope.cancel()
    }
}
