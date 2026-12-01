package com.codeinsight.analyzer.service.analysis;

import com.codeinsight.analyzer.domain.AnalysisReport;
import com.codeinsight.analyzer.domain.AnalysisRequest;
import com.codeinsight.analyzer.domain.AnalysisSummary;
import com.codeinsight.analyzer.domain.AnalyzedFile;
import com.codeinsight.analyzer.domain.FindingCategory;
import com.codeinsight.analyzer.domain.QualityFinding;
import com.codeinsight.analyzer.domain.Severity;
import com.codeinsight.analyzer.service.cache.RepoCacheService;
import com.codeinsight.analyzer.service.git.GitRepositoryService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class AnalysisService {
    private static final Logger log = LoggerFactory.getLogger(AnalysisService.class);

    private final GitRepositoryService gitRepositoryService;
    private final RepoCacheService repoCacheService;
    private final SourceScanner sourceScanner;
    private final JavaSourceAnalyzer javaSourceAnalyzer;
    private final RuleEngine ruleEngine;

    public AnalysisService(GitRepositoryService gitRepositoryService, RepoCacheService repoCacheService,
                           SourceScanner sourceScanner, JavaSourceAnalyzer javaSourceAnalyzer, RuleEngine ruleEngine) {
        this.gitRepositoryService = gitRepositoryService;
        this.repoCacheService = repoCacheService;
        this.sourceScanner = sourceScanner;
        this.javaSourceAnalyzer = javaSourceAnalyzer;
        this.ruleEngine = ruleEngine;
    }

    public AnalysisReport analyze(AnalysisRequest request) throws java.io.IOException, org.eclipse.jgit.api.errors.GitAPIException {
        return analyze(request, (progress, message) -> { });
    }

    public AnalysisReport analyze(AnalysisRequest request, java.util.function.BiConsumer<Integer, String> progress) throws java.io.IOException, org.eclipse.jgit.api.errors.GitAPIException {
        Instant started = Instant.now();
        progress.accept(10, "Cloning repository...");
        GitRepositoryService.GitCheckout cloned = gitRepositoryService.cloneRepository("manual", request);
        try {
            progress.accept(20, "Caching repository snapshot...");
            repoCacheService.store(request.repositoryUrl(), request.reference(), cloned.commit(), cloned.path());
            progress.accept(30, "Scanning source files...");
            ScanResult scanResult = sourceScanner.scan(cloned.path(), request.includeTests());
            List<SourceFile> sourceFiles = scanResult.files();
            ScanResult.ScanStats scanStats = scanResult.stats();
            List<AnalyzedFile> analyzedFiles = new ArrayList<>();
            List<QualityFinding> findings = new ArrayList<>();
            List<String> parseErrors = new ArrayList<>();
            int totalClasses = 0;
            int totalMethods = 0;

            int total = sourceFiles.size();
            int processed = 0;
            for (SourceFile sourceFile : sourceFiles) {
                FileMetrics metrics = metrics(sourceFile.content());
                analyzedFiles.add(new AnalyzedFile(
                        sourceFile.relativePath(),
                        sourceFile.language(),
                        sourceFile.sizeBytes(),
                        metrics.lineCount(),
                        metrics.codeLines(),
                        metrics.commentLines(),
                        metrics.blankLines(),
                        sourceFile.content()
                ));

                if ("java".equals(sourceFile.language())) {
                    JavaParseResult parseResult = javaSourceAnalyzer.parse(sourceFile);
                    List<ParsedDeclaration> declarations = parseResult.declarations();
                    parseErrors.addAll(parseResult.parseErrors());
                    totalClasses += (int) declarations.stream().filter(d -> "CLASS".equals(d.kind()) || "INTERFACE".equals(d.kind())).count();
                    totalMethods += (int) declarations.stream().filter(d -> "METHOD".equals(d.kind())).count();
                    findings.addAll(ruleEngine.evaluate(sourceFile, declarations));
                }
                processed++;
                if (processed == 1 || processed == total || processed % 10 == 0) {
                    int pct = 35 + (int) ((processed * 55L) / Math.max(total, 1));
                    progress.accept(Math.min(pct, 90), "Analyzing files (" + processed + "/" + total + ")...");
                }
            }

            progress.accept(95, "Building report...");

            Map<String, Integer> langDist = analyzedFiles.stream()
                    .collect(Collectors.groupingBy(AnalyzedFile::language, LinkedHashMap::new, Collectors.collectingAndThen(Collectors.counting(), Long::intValue)));
            Map<String, Integer> confidenceByLanguage = confidenceByLanguage(langDist);
            int overallConfidence = overallConfidence(confidenceByLanguage, langDist);

            int critical = (int) findings.stream().filter(f -> f.getSeverity() == Severity.CRITICAL).count();
            int major = (int) findings.stream().filter(f -> f.getSeverity() == Severity.MAJOR).count();
            int minor = (int) findings.stream().filter(f -> f.getSeverity() == Severity.MINOR).count();
            int smells = (int) findings.stream().filter(f -> f.getCategory() == FindingCategory.CODE_SMELL).count();
            String gate = critical > 0 ? "FAIL" : (major > 15 ? "WARN" : "PASS");

            AnalysisSummary summary = new AnalysisSummary(
                    analyzedFiles.size(),
                    analyzedFiles.stream().mapToLong(AnalyzedFile::lineCount).sum(),
                    totalClasses,
                    totalMethods,
                    langDist,
                    critical, major, minor, smells,
                    scanStats.scannedFiles(), scanStats.ignoredFiles(), scanStats.unsupportedFiles(),
                    scanStats.oversizedFiles(), scanStats.unreadableFiles(), parseErrors.size()
            );

            List<String> notes = new ArrayList<>();
            notes.add("Every analysis run is treated as a new run; repository archive is stored for cache/eviction management.");
            notes.add("Java files receive AST/rule analysis; other supported languages receive file/size/LOC metrics only in this baseline.");
            notes.add("Scan limits: max files=" + scanStats.scannedFiles() + " scanned (cap configured), max file size configured via codeinsight.scan.max-file-bytes.");
            if (scanStats.ignoredFiles() > 0 || scanStats.unsupportedFiles() > 0 || scanStats.oversizedFiles() > 0 || scanStats.unreadableFiles() > 0) {
                notes.add("Scan guardrails: ignored=" + scanStats.ignoredFiles() + ", unsupported=" + scanStats.unsupportedFiles()
                        + ", oversized/skipped-by-limit=" + scanStats.oversizedFiles() + ", unreadable=" + scanStats.unreadableFiles() + ".");
            }
            long javaFiles = analyzedFiles.stream().filter(f -> "java".equals(f.language())).count();
            long javaParsed = javaFiles - parseErrors.size();
            if (javaFiles > 0) {
                notes.add("Java AST parsed " + Math.max(javaParsed, 0) + "/" + javaFiles + " Java files.");
            }
            if (!parseErrors.isEmpty()) {
                notes.add("Java parse diagnostics: " + parseErrors.size() + " file(s) had parse issues; results may be partial.");
                parseErrors.stream().limit(5).forEach(err -> notes.add("Parse diagnostic: " + err));
            }
            if (langDist.keySet().stream().anyMatch(l -> !"java".equals(l))) {
                notes.add("Non-Java files are detected but not deeply rule-analyzed yet.");
            }

            Instant finished = Instant.now();
            return new AnalysisReport(
                    UUID.randomUUID().toString(),
                    request.repositoryUrl(),
                    request.reference(),
                    cloned.commit(),
                    started,
                    finished,
                    finished.toEpochMilli() - started.toEpochMilli(),
                    summary,
                    analyzedFiles.stream().sorted(Comparator.comparing(AnalyzedFile::relativePath)).toList(),
                    findings,
                    confidenceByLanguage,
                    overallConfidence,
                    gate,
                    notes
            );
        } finally {
            try {
                gitRepositoryService.cleanup(cloned.path().getParent());
            } catch (java.io.IOException e) {
                log.warn("Failed to cleanup cloned repository for {}", request.repositoryUrl(), e);
            }
        }
    }

    private Map<String, Integer> confidenceByLanguage(Map<String, Integer> langDist) {
        Map<String, Integer> result = new LinkedHashMap<>();
        for (String lang : langDist.keySet()) {
            result.put(lang, switch (lang.toLowerCase()) {
                case "java" -> 95;
                case "kt", "kotlin" -> 80;
                case "py", "js", "ts" -> 60;
                default -> 50;
            });
        }
        return result;
    }

    private int overallConfidence(Map<String, Integer> confidenceByLanguage, Map<String, Integer> langDist) {
        int totalFiles = langDist.values().stream().mapToInt(Integer::intValue).sum();
        if (totalFiles == 0) return 0;
        int weighted = 0;
        for (Map.Entry<String, Integer> e : langDist.entrySet()) {
            weighted += confidenceByLanguage.getOrDefault(e.getKey(), 50) * e.getValue();
        }
        return weighted / totalFiles;
    }

    private FileMetrics metrics(String content) {
        String[] lines = content.split("\\R", -1);
        int lineCount = lines.length;
        int blank = 0;
        int comment = 0;
        int code = 0;
        boolean inBlock = false;
        for (String raw : lines) {
            String line = raw.trim();
            if (line.isEmpty()) {
                blank++;
                if (inBlock) comment++;
                continue;
            }
            if (inBlock) {
                comment++;
                if (line.contains("*/")) inBlock = false;
                continue;
            }
            if (line.startsWith("//")) {
                comment++;
            } else if (line.startsWith("/*")) {
                comment++;
                if (!line.contains("*/")) inBlock = true;
            } else {
                code++;
            }
        }
        return new FileMetrics(lineCount, code, comment, blank);
    }

    private record FileMetrics(int lineCount, int codeLines, int commentLines, int blankLines) {}
}
