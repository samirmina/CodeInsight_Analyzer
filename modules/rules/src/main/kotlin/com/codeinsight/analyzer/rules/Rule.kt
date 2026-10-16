package com.codeinsight.analyzer.rules

import com.codeinsight.analyzer.model.AnalysisContext
import com.codeinsight.analyzer.model.QualityFinding

/**
 * Base interface for all quality rules.
 */
interface Rule {
    val id: String
    val name: String
    val description: String
    
    fun evaluate(context: AnalysisContext): List<QualityFinding>
}
