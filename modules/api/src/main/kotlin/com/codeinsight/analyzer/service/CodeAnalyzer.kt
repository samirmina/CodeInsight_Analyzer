package com.codeinsight.analyzer.service

import com.codeinsight.analyzer.core.parser.JavaParserAdapter
import com.codeinsight.analyzer.core.scanner.FileScanner
import com.codeinsight.analyzer.ai.ExplanationGenerator
import com.codeinsight.analyzer.model.*
import com.codeinsight.analyzer.rules.RuleEngine
import com.codeinsight.analyzer.rules.rules.CodeSmellRules
import com.codeinsight.analyzer.rules.rules.ComplexityRules
import com.codeinsight.analyzer.rules.rules.SolidRules
import com.codeinsight.analyzer.storage.InMemoryGraph
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import org.slf4j.LoggerFactory
import java.time.Instant

/**
 * Enhanced analyzer with parallel processing for large projects.
 * 
 * Note: AI explanations are generated using rule-based ExplanationGenerator.
 * LangChain4j integration is available but requires additional configuration.
 */
class CodeAnalyzer {
    private val logger = LoggerFactory.getLogger(CodeAnalyzer::class.java)
    private val maxFilesPerAnalysis = 10000
    private val parallelismThreshold = 100
    private val chunkSize = 500
    private val maxConcurrency = Runtime.getRuntime().availableProcessors().coerceAtMost(8)

    private val fileScanner = FileScanner()
    private val parser = JavaParserAdapter()
    private val ruleEngine = RuleEngine()
    private val explanationGenerator = ExplanationGenerator()
    private val graph = InMemoryGraph()

    init {
        ruleEngine.register(ComplexityRules.LongMethodRule())
        ruleEngine.register(ComplexityRules.HighCyclomaticComplexityRule())
        ruleEngine.register(ComplexityRules.LargeClassRule())
        ruleEngine.register(SolidRules.SingleResponsibilityRule())
        ruleEngine.register(SolidRules.InterfaceSegregationRule())
        ruleEngine.register(CodeSmellRules.GodClassRule())
        ruleEngine.register(CodeSmellRules.LongParameterListRule())
    }

    suspend fun analyze(projectPath: String, projectName: String): AnalysisReport = withContext(Dispatchers.IO) {
        val startTime = Instant.now()
        logger.info("Starting ENHANCED analysis of: {}", projectPath)

        val projectDir = java.nio.file.Paths.get(projectPath)
        val scannedFiles = fileScanner.scan_directory(projectDir)

        val files = if (scannedFiles.size > maxFilesPerAnalysis) {
            logger.info("Large project detected ({} files). Processing first {} files.", scannedFiles.size, maxFilesPerAnalysis)
            scannedFiles.take(maxFilesPerAnalysis)
        } else {
            scannedFiles
        }

        logger.info("Found {} files to analyze", files.size)

        // Parse files with parallel processing for large projects
        val parsedResults = if (files.size > parallelismThreshold) {
            logger.info("Using PARALLEL processing for {} files", files.size)
            coroutineScope {
                val chunks = files.chunked(chunkSize)
                logger.info("Processing {} chunks with {} workers", chunks.size, maxConcurrency)

                chunks.map { chunk ->
                    async(Dispatchers.IO) {
                        chunk.filter { parser.supports_language(it.language) }
                            .mapNotNull { file ->
                                try {
                                    logger.debug("Parsing: {}", file.relativePath)
                                    parser.parse_file(file)
                                } catch (e: Exception) {
                                    logger.warn("Error parsing {}: {}", file.relativePath, e.message)
                                    null
                                }
                            }
                    }
                }.awaitAll().flatten()
            }
        } else {
            logger.info("Using SEQUENTIAL processing for {} files", files.size)
            files.filter { parser.supports_language(it.language) }
                .mapNotNull {
                    try {
                        logger.debug("Parsing: {}", it.relativePath)
                        parser.parse_file(it)
                    } catch (e: Exception) {
                        logger.warn("Error parsing {}: {}", it.relativePath, e.message)
                        null
                    }
                }
        }

        logger.info("Parsed {} files successfully", parsedResults.size)
        
        // Build classes and functions
        val classes = mutableListOf<ClassNode>()
        val functions = mutableListOf<FunctionNode>()
        
        parsedResults.forEach { result ->
            result.declarations.forEach { decl ->
                val linesOfCode = (decl.endLine - decl.startLine)
                
                when (decl.kind) {
                    com.codeinsight.analyzer.core.parser.DeclarationKind.CLASS,
                    com.codeinsight.analyzer.core.parser.DeclarationKind.INTERFACE,
                    com.codeinsight.analyzer.core.parser.DeclarationKind.ENUM,
                    com.codeinsight.analyzer.core.parser.DeclarationKind.RECORD -> {
                        val typeKind = when (decl.kind) {
                            com.codeinsight.analyzer.core.parser.DeclarationKind.CLASS -> TypeKind.CLASS
                            com.codeinsight.analyzer.core.parser.DeclarationKind.INTERFACE -> TypeKind.INTERFACE
                            com.codeinsight.analyzer.core.parser.DeclarationKind.ENUM -> TypeKind.ENUM
                            com.codeinsight.analyzer.core.parser.DeclarationKind.RECORD -> TypeKind.RECORD
                            else -> TypeKind.CLASS
                        }
                        classes.add(
                            ClassNode(
                                id = decl.id,
                                name = decl.name,
                                filePath = result.file.relativePath,
                                startLine = decl.startLine,
                                endLine = decl.endLine,
                                modifiers = emptySet(),
                                annotations = emptyList(),
                                docComment = null,
                                typeKind = typeKind,
                                packageName = null,
                                typeParameters = emptyList(),
                                superclassName = null,
                                interfaceNames = emptyList(),
                                fields = emptyList(),
                                methods = emptyList(),
                                innerClasses = emptyList(),
                                metrics = ElementMetrics(linesOfCode = linesOfCode)
                            )
                        )
                    }
                    com.codeinsight.analyzer.core.parser.DeclarationKind.METHOD,
                    com.codeinsight.analyzer.core.parser.DeclarationKind.FUNCTION,
                    com.codeinsight.analyzer.core.parser.DeclarationKind.CONSTRUCTOR -> {
                        functions.add(
                            FunctionNode(
                                id = decl.id,
                                name = decl.name,
                                filePath = result.file.relativePath,
                                startLine = decl.startLine,
                                endLine = decl.endLine,
                                modifiers = emptySet(),
                                annotations = emptyList(),
                                docComment = null,
                                functionKind = FunctionKind.METHOD,
                                declaringClass = null,
                                returnType = "void",
                                typeParameters = emptyList(),
                                parameters = emptyList(),
                                thrownExceptions = emptyList(),
                                bodyHash = null,
                                calledMethods = emptyList(),
                                accessedFields = emptyList(),
                                localVariables = emptyList(),
                                metrics = ElementMetrics(linesOfCode = linesOfCode, cyclomaticComplexity = 1)
                            )
                        )
                    }
                    else -> {}
                }
            }
        }
        
        // Run rules
        val context = AnalysisContext(
            projectName = projectName,
            projectRoot = projectPath,
            files = files,
            classes = classes,
            functions = functions,
            dependencyGraph = DependencyGraphData(emptyList(), emptyList(), emptyList(), null, emptyList())
        )
        
        val findings = ruleEngine.evaluateAll(context)
        logger.info("Found {} findings", findings.size)

        val endTime = Instant.now()
        
        AnalysisReport(
            projectName = projectName,
            projectRoot = projectPath,
            analysisStartTime = startTime,
            analysisEndTime = endTime,
            durationMs = endTime.toEpochMilli() - startTime.toEpochMilli(),
            summary = AnalysisSummary(
                totalFiles = files.size,
                totalLinesOfCode = files.sumOf { it.lineCount },
                totalClasses = classes.size,
                totalMethods = functions.size,
                totalFunctions = functions.size,
                languageDistribution = files.groupingBy { it.language.name }.eachCount(),
                averageCyclomaticComplexity = 0.0,
                averageMethodLength = 0.0,
                couplingScore = 0.0,
                cohesionScore = 0.0,
                technicalDebtScore = 0.0,
                bestPracticesScore = 0.0,
                criticalIssues = findings.count { it.severity == Severity.CRITICAL },
                majorIssues = findings.count { it.severity == Severity.MAJOR },
                minorIssues = findings.count { it.severity == Severity.MINOR },
                codeSmellsCount = findings.count { it.category == FindingCategory.CODE_SMELL }
            ),
            files = files,
            classes = classes,
            functions = functions,
            dependencyGraph = context.dependencyGraph,
            findings = findings,
            // Generate rule-based explanations for top findings
            aiExplanations = findings.take(10).mapNotNull { finding ->
                finding.elementId?.let { elementId ->
                    explanationGenerator.explain_finding(finding)?.let { aiExplanation ->
                        AIExplanation(
                            elementId = elementId,
                            elementName = finding.elementName ?: finding.ruleName,
                            elementType = "finding",
                            explanation = aiExplanation.explanation,
                            summary = aiExplanation.summary,
                            generatedAt = aiExplanation.generatedAt
                        )
                    }
                }
            },
            // Generate actionable recommendations based on findings
            recommendations = generateRecommendations(findings),
            metadata = AnalysisMetadata(
                analyzerVersion = "2.0.0-ENHANCED",
                jdkVersion = System.getProperty("java.version"),
                parsersUsed = listOf("JavaParser"),
                rulesExecuted = 7, // Fixed number of registered rules
                aiModelUsed = "RuleBased",
                configuration = mapOf(
                    "parallelProcessing" to (files.size > parallelismThreshold).toString(),
                    "maxFilesProcessed" to files.size.toString(),
                    "explanationsGenerated" to findings.size.toString()
                )
            )
        )
    }

    /**
     * Generate actionable recommendations based on findings.
     * Prioritizes critical and major issues.
     */
    private fun generateRecommendations(findings: List<QualityFinding>): List<Recommendation> {
        val recommendations = mutableListOf<Recommendation>()
        val byCategory = findings.groupBy { it.category }
        
        byCategory.forEach { (category, categoryFindings) ->
            val criticalCount = categoryFindings.count { it.severity == Severity.CRITICAL }
            val majorCount = categoryFindings.count { it.severity == Severity.MAJOR }
            
            if (criticalCount > 0 || majorCount > 0) {
                recommendations.add(
                    Recommendation(
                        id = "REC-${category.name}",
                        title = "Address ${category.name} Issues",
                        description = "Found $criticalCount critical and $majorCount major ${category.name.lowercase()} issues that should be prioritized.",
                        priority = if (criticalCount > 0) Priority.HIGH else Priority.MEDIUM,
                        effortEstimate = if (criticalCount > 5) EffortEstimate.HIGH else EffortEstimate.MEDIUM,
                        impactScore = (criticalCount * 0.3 + majorCount * 0.1).coerceIn(0.0, 1.0),
                        affectedFiles = categoryFindings.map { it.filePath }.distinct().take(5),
                        relatedFindings = categoryFindings.map { it.id }.take(10)
                    )
                )
            }
        }
        
        if (findings.size > 20) {
            recommendations.add(
                Recommendation(
                    id = "REC-OVERALL",
                    title = "Consider Codebase-Wide Refactoring",
                    description = "With ${findings.size} total findings, consider a systematic refactoring approach.",
                    priority = Priority.MEDIUM,
                    effortEstimate = EffortEstimate.REFACTOR,
                    impactScore = 0.5,
                    affectedFiles = emptyList(),
                    relatedFindings = findings.map { it.id }.take(20)
                )
            )
        }
        
        return recommendations
    }

    fun getGraph(): InMemoryGraph = graph
}
