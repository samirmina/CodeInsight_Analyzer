package com.codeinsight.analyzer.service.analysis;

public record ParsedDeclaration(String name, String kind, int startLine, int endLine, int complexity, int parameterCount) {
}
