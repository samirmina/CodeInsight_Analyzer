package com.codeinsight.analyzer.model

/**
 * Context object passed to rules during evaluation.
 */
data class AnalysisContext(
    val projectName: String,
    val projectRoot: String,
    val files: List<CodeFile>,
    val classes: List<ClassNode>,
    val functions: List<FunctionNode>,
    val dependencyGraph: DependencyGraphData,
    val config: RuleEngineConfig = RuleEngineConfig.default()
) {
    fun findClass(name: String): ClassNode? = classes.find { it.name == name }
    fun findFunction(id: String): FunctionNode? = functions.find { it.id == id }
    fun getFile(path: String): CodeFile? = files.find { it.relativePath == path }

    fun getElementFilePath(elementId: String): String {
        return classes.find { it.id == elementId }?.filePath
            ?: functions.find { it.id == elementId }?.filePath
            ?: files.find { it.id == elementId }?.relativePath
            ?: "unknown"
    }

    fun calculateEfferentCoupling(cls: ClassNode): Int {
        return dependencyGraph.edges.count { edge ->
            edge.sourceId == cls.id && edge.edgeType in setOf(
                EdgeType.USES, EdgeType.EXTENDS, EdgeType.IMPLEMENTS
            )
        }
    }

    fun calculateAfferentCoupling(cls: ClassNode): Int {
        return dependencyGraph.edges.count { edge ->
            edge.targetId == cls.id && edge.edgeType in setOf(
                EdgeType.USES, EdgeType.EXTENDS, EdgeType.IMPLEMENTS
            )
        }
    }
}

data class RuleEngineConfig(
    val enabledCategories: Set<FindingCategory> = FindingCategory.values().toSet(),
    val severityThreshold: Severity = Severity.INFO,
    val excludePaths: Set<String> = emptySet(),
    val customThresholds: Map<String, Any> = emptyMap()
) {
    companion object {
        fun default() = RuleEngineConfig()

        fun strict() = RuleEngineConfig(
            severityThreshold = Severity.MINOR,
            customThresholds = mapOf(
                "maxMethodLength" to 20,
                "maxClassSize" to 300,
                "maxCyclomaticComplexity" to 10
            )
        )

        fun lenient() = RuleEngineConfig(
            severityThreshold = Severity.MAJOR
        )
    }
}
