package com.codeinsight.analyzer.domain;

import java.time.Instant;
import java.util.List;
import java.util.Map;

public record AnalysisReport(
        String id,
        String repositoryUrl,
        String requestedRef,
        String resolvedCommit,
        Instant startedAt,
        Instant finishedAt,
        long durationMs,
        AnalysisSummary summary,
        List<AnalyzedFile> files,
        List<QualityFinding> findings,
        Map<String, Integer> confidenceByLanguage,
        int overallConfidence,
        String qualityGateStatus,
        List<String> notes
) {
    public AnalysisReport {
        files = files == null ? List.of() : List.copyOf(files);
        findings = findings == null ? List.of() : List.copyOf(findings);
        confidenceByLanguage = confidenceByLanguage == null ? Map.of() : Map.copyOf(confidenceByLanguage);
        notes = notes == null ? List.of() : List.copyOf(notes);
    }

    @Override
    public List<AnalyzedFile> files() { return List.copyOf(files); }
    @Override
    public List<QualityFinding> findings() { return List.copyOf(findings); }
    @Override
    public Map<String, Integer> confidenceByLanguage() { return Map.copyOf(confidenceByLanguage); }
    @Override
    public List<String> notes() { return List.copyOf(notes); }
}
