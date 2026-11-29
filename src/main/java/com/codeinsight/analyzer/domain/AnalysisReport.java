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
}
