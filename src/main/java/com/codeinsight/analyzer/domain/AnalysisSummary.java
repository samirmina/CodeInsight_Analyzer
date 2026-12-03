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
        int codeSmellsCount,
        int scannedFiles,
        int ignoredFiles,
        int unsupportedFiles,
        int oversizedFiles,
        int unreadableFiles,
        int parseErrorFiles
) {
    public AnalysisSummary {
        languageDistribution = languageDistribution == null ? Map.of() : Map.copyOf(languageDistribution);
    }

    public AnalysisSummary(int totalFiles, long totalLinesOfCode, int totalClasses, int totalMethods,
                           Map<String, Integer> languageDistribution, int criticalIssues, int majorIssues,
                           int minorIssues, int codeSmellsCount) {
        this(totalFiles, totalLinesOfCode, totalClasses, totalMethods, languageDistribution,
                criticalIssues, majorIssues, minorIssues, codeSmellsCount,
                totalFiles, 0, 0, 0, 0, 0);
    }

    @Override
    public Map<String, Integer> languageDistribution() { return Map.copyOf(languageDistribution); }
}
