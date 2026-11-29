package com.codeinsight.analyzer.service.analysis;

import java.nio.file.Path;

public record SourceFile(Path absolutePath, String relativePath, String language, long sizeBytes, String content) {
}
