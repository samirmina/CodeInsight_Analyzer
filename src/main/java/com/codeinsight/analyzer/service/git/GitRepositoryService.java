package com.codeinsight.analyzer.service.git;

import com.codeinsight.analyzer.domain.AnalysisRequest;
import org.eclipse.jgit.api.CloneCommand;
import org.eclipse.jgit.api.Git;
import org.eclipse.jgit.api.errors.GitAPIException;
import org.eclipse.jgit.api.errors.InvalidRemoteException;
import org.eclipse.jgit.api.errors.TransportException;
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
    private final String githubToken;
    private final CloneExecutor cloneExecutor;

    @FunctionalInterface
    interface CloneExecutor {
        Git execute(CloneCommand command) throws GitAPIException;
    }

    @org.springframework.beans.factory.annotation.Autowired
    public GitRepositoryService(
            @Value("${codeinsight.workspace:/tmp/codeinsight-workspaces}") String workspaceRoot,
            @Value("${codeinsight.git.max-repo-bytes:262144000}") long maxRepoBytes,
            @Value("${codeinsight.git.clone-timeout-seconds:120}") int cloneTimeoutSeconds,
            @Value("${codeinsight.git.github-token:}") String githubToken) {
        this(workspaceRoot, maxRepoBytes, cloneTimeoutSeconds, githubToken, CloneCommand::call);
    }

    GitRepositoryService(String workspaceRoot, long maxRepoBytes, int cloneTimeoutSeconds, String githubToken, CloneExecutor cloneExecutor) {
        this.workspaceRoot = Path.of(workspaceRoot);
        this.maxRepoBytes = maxRepoBytes;
        this.cloneTimeoutSeconds = cloneTimeoutSeconds;
        this.githubToken = githubToken == null ? "" : githubToken.trim();
        this.cloneExecutor = cloneExecutor;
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
        if (!githubToken.isBlank()) {
            clone.setCredentialsProvider(new org.eclipse.jgit.transport.UsernamePasswordCredentialsProvider("x-access-token", githubToken));
        }
        if (safeRef != null && !safeRef.isBlank()) {
            clone.setBranch(safeRef);
        }
        try (Git git = cloneExecutor.execute(clone)) {
            if (safeRef != null && !safeRef.isBlank() && git.getRepository().resolve("HEAD") == null) {
                throw new IllegalArgumentException("Unable to resolve git ref '" + safeRef + "'. Check branch/tag name.");
            }
            String commit = git.getRepository().resolve("HEAD").getName();
            long size = directorySize(target);
            if (size > maxRepoBytes) {
                throw new IllegalArgumentException("Repository exceeds configured size limit (" + maxRepoBytes + " bytes).");
            }
            return new GitCheckout(target, uri.toString(), commit, size);
        } catch (InvalidRemoteException e) {
            throw new IllegalArgumentException("Repository not found or not accessible: " + uri + ". Ensure the URL is a public GitHub repo.", e);
        } catch (TransportException e) {
            String msg = e.getMessage() == null ? "" : e.getMessage().toLowerCase(Locale.ROOT);
            if (msg.contains("authentication") || msg.contains("401") || msg.contains("403")) {
                throw new IllegalArgumentException("Git clone failed due to authentication/authorization. If the repo is private, set codeinsight.git.github-token.", e);
            }
            if (msg.contains("timed out") || msg.contains("timeout")) {
                throw new IllegalArgumentException("Git clone timed out after " + cloneTimeoutSeconds + "s. Try again or use a smaller repository/ref.", e);
            }
            throw new IllegalArgumentException("Git clone failed: " + (e.getMessage() == null ? "transport error" : e.getMessage()), e);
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
            throw new IllegalArgumentException("Repository URL is required.");
        }
        String normalized = repositoryUrl.trim();
        if (!GITHUB_URL.matcher(normalized).matches()) {
            throw new IllegalArgumentException("Only public GitHub https://github.com/owner/repo URLs are supported.");
        }
        return URI.create(normalized.endsWith(".git") ? normalized.substring(0, normalized.length() - 4) : normalized);
    }

    private String sanitizeRef(String ref) {
        if (ref == null || ref.isBlank()) {
            return null;
        }
        String trimmed = ref.trim();
        if (trimmed.startsWith("-") || trimmed.contains("..") || trimmed.contains("\\") || !SAFE_REF.matcher(trimmed).matches()) {
            throw new IllegalArgumentException("Invalid git ref '" + trimmed + "'. Use branch/tag names like main, develop, or release/1.0 without '..' or backslashes.");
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
