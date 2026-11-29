package com.codeinsight.analyzer.service.analysis;

import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

@Component
public class SourceScanner {
    private static final Set<String> SUPPORTED = Set.of("java", "kt", "py", "js", "ts", "go", "rb", "cs", "cpp", "c", "rs");

    public List<SourceFile> scan(Path root, boolean includeTests) {
        try (Stream<Path> walk = Files.walk(root)) {
            return walk.filter(Files::isRegularFile)
                    .filter(p -> !isIgnored(root, p, includeTests))
                    .filter(p -> SUPPORTED.contains(extension(p)))
                    .map(p -> toSourceFile(root, p))
                    .filter(f -> f != null)
                    .toList();
        } catch (IOException e) {
            throw new IllegalStateException("Failed to scan repository: " + e.getMessage(), e);
        }
    }

    private boolean isIgnored(Path root, Path path, boolean includeTests) {
        String rel = root.relativize(path).toString().replace('\\', '/');
        if (rel.contains("/.git/") || rel.startsWith(".git/")) return true;
        if (rel.contains("/target/") || rel.contains("/build/") || rel.contains("/node_modules/")) return true;
        if (!includeTests && (rel.contains("/src/test/") || rel.contains("/tests/") || rel.endsWith("Test.java"))) return true;
        return false;
    }

    private String extension(Path path) {
        Path fileName = path.getFileName();
        if (fileName == null) {
            return "";
        }
        String name = fileName.toString();
        int idx = name.lastIndexOf('.');
        return idx < 0 ? "" : name.substring(idx + 1).toLowerCase();
    }

    private SourceFile toSourceFile(Path root, Path path) {
        try {
            String content = Files.readString(path);
            String rel = root.relativize(path).toString().replace('\\', '/');
            return new SourceFile(path, rel, extension(path), Files.size(path), content);
        } catch (IOException e) {
            return null;
        }
    }
}
