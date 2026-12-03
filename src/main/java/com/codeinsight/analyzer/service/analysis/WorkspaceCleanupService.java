package com.codeinsight.analyzer.service.analysis;

import org.apache.commons.io.FileUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Stream;

@Service
public class WorkspaceCleanupService {
    private static final Logger log = LoggerFactory.getLogger(WorkspaceCleanupService.class);

    private final Path workspaceRoot;
    private final Duration maxAge;
    private final AtomicLong deletedDirectories = new AtomicLong();
    private final AtomicLong deletedBytes = new AtomicLong();
    private final AtomicLong lastCleanupEpochMs = new AtomicLong();

    public WorkspaceCleanupService(
            @Value("${codeinsight.workspace-root:${java.io.tmpdir}/codeinsight-workspaces}") String workspaceRoot,
            @Value("${codeinsight.workspace-cleanup-max-age-hours:24}") long maxAgeHours) {
        this.workspaceRoot = Path.of(workspaceRoot);
        this.maxAge = Duration.ofHours(Math.max(1, maxAgeHours));
    }

    @Scheduled(fixedDelayString = "${codeinsight.workspace-cleanup-interval-ms:3600000}")
    public void cleanupOldWorkspaces() {
        cleanup(true);
    }

    public CleanupResult cleanup(boolean onlyOld) {
        if (!Files.exists(workspaceRoot)) {
            return new CleanupResult(0, 0);
        }
        Instant cutoff = Instant.now().minus(maxAge);
        long dirs = 0;
        long bytes = 0;
        try (Stream<Path> children = Files.list(workspaceRoot)) {
            for (Path child : children.filter(Files::isDirectory).toList()) {
                if (onlyOld && !isOlderThan(child, cutoff)) {
                    continue;
                }
                long size = sizeOf(child);
                try {
                    FileUtils.deleteDirectory(child.toFile());
                    dirs++;
                    bytes += size;
                    log.info("Cleaned workspace {} ({} bytes)", child, size);
                } catch (IOException e) {
                    log.warn("Failed to clean workspace {}", child, e);
                }
            }
        } catch (IOException e) {
            log.warn("Failed to scan workspace root {}", workspaceRoot, e);
        }
        if (dirs > 0) {
            deletedDirectories.addAndGet(dirs);
            deletedBytes.addAndGet(bytes);
            lastCleanupEpochMs.set(Instant.now().toEpochMilli());
        }
        return new CleanupResult(dirs, bytes);
    }

    private boolean isOlderThan(Path path, Instant cutoff) {
        try {
            Instant modified = Files.getLastModifiedTime(path).toInstant();
            return modified.isBefore(cutoff);
        } catch (IOException e) {
            log.warn("Failed to read modified time for {}", path, e);
            return false;
        }
    }

    private long sizeOf(Path path) {
        try (Stream<Path> walk = Files.walk(path)) {
            return walk.filter(Files::isRegularFile)
                    .mapToLong(p -> {
                        try {
                            return Files.size(p);
                        } catch (IOException e) {
                            return 0L;
                        }
                    })
                    .sum();
        } catch (IOException e) {
            return 0L;
        }
    }

    public long getDeletedDirectories() {
        return deletedDirectories.get();
    }

    public long getDeletedBytes() {
        return deletedBytes.get();
    }

    public long getLastCleanupEpochMs() {
        return lastCleanupEpochMs.get();
    }

    public Path getWorkspaceRoot() {
        return workspaceRoot;
    }

    public record CleanupResult(long deletedDirectories, long deletedBytes) {}
}
