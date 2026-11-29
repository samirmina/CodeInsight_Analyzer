package com.codeinsight.analyzer.domain;

public record AnalysisRequest(
        String repositoryUrl,
        String reference,
        boolean includeTests
) {
}
