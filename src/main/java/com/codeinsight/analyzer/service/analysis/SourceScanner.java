package com.codeinsight.analyzer.service.analysis;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

@Component
public class SourceScanner {
    private static final Set<String> SUPPORTED = Set.of("java", "kt", "py", "js", "ts", "go", "rb", "cs", "cpp", "c", "rs");
    private static final Set<String> IGNORED_DIRS = Set.of(
            ".git", "target", "build", "node_modules", "dist", "vendor", ".venv", "venv",
            ".idea", ".gradle", ".mvn", "bin", "out", "__pycache__", ".next", "coverage"
    );

    private final int maxFiles;
    private final long maxFileBytes;

    public SourceScanner(
            @Value("${codeinsight.scan.max-files:5000}") int maxFiles,
            @Value("${codeinsight.scan.max-file-bytes:2097152}") long maxFileBytes) {
        this.maxFiles = Math.max(1, maxFiles);
        this.maxFileBytes = Math.max(1024, maxFileBytes);
    }

    public ScanResult scan(Path root, boolean includeTests) {
        List<SourceFile> files = new ArrayList<>();
        int candidateFiles = 0;
        int ignoredFiles = 0;
        int unsupportedFiles = 0;
        int oversizedFiles = 0;
        int unreadableFiles = 0;
        int skippedByLimit = 0;

        try (Stream<Path> walk = Files.walk(root)) {
            for (Path path : (Iterable<Path>) walk.filter(Files::isRegularFile)::iterator) {
                candidateFiles++;
                if (isIgnored(root, path, includeTests)) {
                    ignoredFiles++;
                    continue;
                }
                String ext = extension(path);
                if (!SUPPORTED.contains(ext)) {
                    unsupportedFiles++;
                    continue;
                }
                if (files.size() >= maxFiles) {
                    skippedByLimit++;
                    continue;
                }
                try {
                    long size = Files.size(path);
                    if (size > maxFileBytes) {
                        oversizedFiles++;
                        continue;
                    }
                    String content = Files.readString(path);
                    String rel = root.relativize(path).toString().replace('\\', '/');
                    files.add(new SourceFile(path, rel, ext, size, content));
                } catch (IOException e) {
                    unreadableFiles++;
                }
            }
        } catch (IOException e) {
            throw new IllegalStateException("Failed to scan repository: " + e.getMessage(), e);
        }

        ScanResult.ScanStats stats = new ScanResult.ScanStats(candidateFiles, files.size(), ignoredFiles,
                unsupportedFiles, oversizedFiles + skippedByLimit, unreadableFiles);
        return new ScanResult(files, stats);
    }

    private boolean isIgnored(Path root, Path path, boolean includeTests) {
        Path rel = root.relativize(path);
        for (Path part : rel) {
            String name = part.toString();
            if (IGNORED_DIRS.contains(name)) return true;
        }
        String relStr = rel.toString().replace('\\', '/');
        if (!includeTests && (relStr.contains("/src/test/") || relStr.contains("/tests/") || relStr.endsWith("Test.java") || relStr.endsWith("IT.java"))) {
            return true;
        }
        return relStr.startsWith(".git/") || relStr.contains("/.");
    }

    private String extension(Path path) {
        Path fileName = path.getFileName();
        if (fileName == null) return "";
        String name = fileName.toString();
        int idx = name.lastIndexOf('.');
        return idx < 0 ? "" : name.substring(idx + 1).toLowerCase();
    }
}
