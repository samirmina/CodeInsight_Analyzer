package com.codeinsight.analyzer.service.analysis;

import java.util.List;

public record ScanResult(List<SourceFile> files, ScanStats stats) {
    public ScanResult {
        files = files == null ? List.of() : List.copyOf(files);
        stats = stats == null ? new ScanStats(0, 0, 0, 0, 0, 0) : stats;
    }

    @Override
    public List<SourceFile> files() { return List.copyOf(files); }

    public record ScanStats(int candidateFiles, int scannedFiles, int ignoredFiles, int unsupportedFiles,
                            int oversizedFiles, int unreadableFiles) {}
}
