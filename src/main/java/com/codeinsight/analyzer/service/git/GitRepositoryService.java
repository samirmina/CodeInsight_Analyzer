package com.codeinsight.analyzer.service.git;

import com.codeinsight.analyzer.domain.AnalysisRequest;
import org.eclipse.jgit.api.CloneCommand;
import org.eclipse.jgit.api.Git;
import org.eclipse.jgit.api.errors.GitAPIException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.Locale;
import java.util.regex.Pattern;
import java.util.stream.Stream;

@Service
public class GitRepositoryService {

    private static final Pattern GITHUB_URL = Pattern.compile("^https://github\\.com/([A-Za-z0-9_.-]+)/([A-Za-z0-9_.-]+?)(\\.git)?/?$");
    private static final Pattern SAFE_REF = Pattern.compile("^[A-Za-z0-9._/\\-]{1,200}$");
    private final Path workspaceRoot;
    private final long maxRepoBytes;
    private final int cloneTimeoutSeconds;

    public GitRepositoryService(
            @Value("${codeinsight.workspace:/tmp/codeinsight-workspaces}") String workspaceRoot,
            @Value("${codeinsight.git.max-repo-bytes:262144000}") long maxRepoBytes,
            @Value("${codeinsight.git.clone-timeout-seconds:120}") int cloneTimeoutSeconds) {
        this.workspaceRoot = Path.of(workspaceRoot);
        this.maxRepoBytes = maxRepoBytes;
        this.cloneTimeoutSeconds = cloneTimeoutSeconds;
    }

    public GitCheckout cloneRepository(String runId, AnalysisRequest request) throws IOException, GitAPIException {
        URI uri = normalize(request.repositoryUrl());
        String safeRef = sanitizeRef(request.reference());
        Path target = Files.createDirectories(workspaceRoot.resolve(runId)).resolve("repo");
        Files.createDirectories(target);
        CloneCommand clone = Git.cloneRepository()
                .setURI(uri.toString())
                .setDirectory(target.toFile())
                .setDepth(1)
                .setCloneAllBranches(false)
                .setNoTags()
                .setTimeout(cloneTimeoutSeconds);
        if (safeRef != null && !safeRef.isBlank()) {
            clone.setBranch(safeRef);
        }
        try (Git git = clone.call()) {
            if (safeRef != null && !safeRef.isBlank() && git.getRepository().resolve("HEAD") == null) {
                throw new IllegalArgumentException("Unable to resolve ref: " + safeRef);
            }
            String commit = git.getRepository().resolve("HEAD").getName();
            long size = directorySize(target);
            if (size > maxRepoBytes) {
                throw new IllegalArgumentException("Repository exceeds size limit");
            }
            return new GitCheckout(target, uri.toString(), commit, size);
        }
    }

    public void cleanup(Path path) throws IOException {
        if (path == null || !Files.exists(path)) {
            return;
        }
        try (Stream<Path> walk = Files.walk(path)) {
            for (Path p : walk.sorted(Comparator.reverseOrder()).toList()) {
                Files.deleteIfExists(p);
            }
        }
    }

    private URI normalize(String repositoryUrl) {
        if (repositoryUrl == null || repositoryUrl.isBlank()) {
            throw new IllegalArgumentException("Repository URL is required");
        }
        String normalized = repositoryUrl.trim();
        if (!GITHUB_URL.matcher(normalized).matches()) {
            throw new IllegalArgumentException("Only public GitHub https://github.com/owner/repo URLs are supported");
        }
        return URI.create(normalized.endsWith(".git") ? normalized.substring(0, normalized.length() - 4) : normalized);
    }

    private String sanitizeRef(String ref) {
        if (ref == null || ref.isBlank()) {
            return null;
        }
        String trimmed = ref.trim();
        if (trimmed.startsWith("-") || trimmed.contains("..") || trimmed.contains("\\") || !SAFE_REF.matcher(trimmed).matches()) {
            throw new IllegalArgumentException("Invalid git ref");
        }
        return trimmed;
    }

    private long directorySize(Path root) throws IOException {
        try (Stream<Path> walk = Files.walk(root)) {
            return walk.filter(Files::isRegularFile).mapToLong(p -> {
                try { return Files.size(p); } catch (IOException e) { return 0L; }
            }).sum();
        }
    }

    public record GitCheckout(Path path, String repositoryUrl, String commit, long sizeBytes) {}
}
