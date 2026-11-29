package com.codeinsight.analyzer.domain;

public record AnalyzedFile(
        String relativePath,
        String language,
        long sizeBytes,
        int lineCount,
        int codeLines,
        int commentLines,
        int blankLines,
        String content
) {
}
