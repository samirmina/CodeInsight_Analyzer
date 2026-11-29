package com.codeinsight.analyzer.domain;

import java.util.Map;

public record AnalysisSummary(
        int totalFiles,
        long totalLinesOfCode,
        int totalClasses,
        int totalMethods,
        Map<String, Integer> languageDistribution,
        int criticalIssues,
        int majorIssues,
        int minorIssues,
        int codeSmellsCount
) {
    public AnalysisSummary {
        languageDistribution = languageDistribution == null ? Map.of() : Map.copyOf(languageDistribution);
    }

    @Override
    public Map<String, Integer> languageDistribution() { return Map.copyOf(languageDistribution); }
}
