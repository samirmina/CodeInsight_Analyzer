package com.codeinsight.analyzer.service.cache;

import com.codeinsight.analyzer.domain.RepoCacheEntry;
import com.codeinsight.analyzer.repository.RepoCacheRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

@Service
public class RepoCacheService {
    private static final Logger log = LoggerFactory.getLogger(RepoCacheService.class);

    private final RepoCacheRepository repository;
    private final long maxBytes;
    private final int highWatermarkPercent;
    private final int evictLowWatermarkPercent;
    private final java.util.concurrent.atomic.AtomicLong evictionCount = new java.util.concurrent.atomic.AtomicLong();
    private final java.util.concurrent.atomic.AtomicLong lastEvictionEpochMs = new java.util.concurrent.atomic.AtomicLong();
    private final java.util.concurrent.atomic.AtomicLong lastEvictedBytes = new java.util.concurrent.atomic.AtomicLong();

    public RepoCacheService(RepoCacheRepository repository,
                            @Value("${codeinsight.cache.max-bytes:1073741824}") long maxBytes,
                            @Value("${codeinsight.cache.high-watermark-percent:80}") int highWatermarkPercent,
                            @Value("${codeinsight.cache.evict-low-watermark-percent:70}") int evictLowWatermarkPercent) {
        this.repository = repository;
        this.maxBytes = maxBytes;
        this.highWatermarkPercent = highWatermarkPercent;
        this.evictLowWatermarkPercent = evictLowWatermarkPercent;
    }

    @Transactional
    public RepoCacheEntry store(String repositoryUrl, String requestedRef, String resolvedCommit, Path workspaceDir) {
        byte[] archive = zipDirectory(workspaceDir);
        evictIfNeeded(archive.length);
        RepoCacheEntry entry = new RepoCacheEntry(
                UUID.randomUUID(),
                repositoryUrl,
                requestedRef,
                resolvedCommit,
                Instant.now(),
                Instant.now(),
                archive.length,
                archive,
                "READY"
        );
        RepoCacheEntry saved = repository.save(entry);
        log.info("Stored repo cache entry {} size={} bytes", saved.getId(), saved.getSizeBytes());
        return saved;
    }

    @Transactional
    public void evictIfNeeded(long incomingBytes) {
        long current = repository.totalSizeBytes();
        long projected = current + incomingBytes;
        long highWatermark = (maxBytes * highWatermarkPercent) / 100;
        if (projected < highWatermark) {
            return;
        }
        long lowWatermark = (maxBytes * evictLowWatermarkPercent) / 100;
        log.warn("Repo cache projected={} exceeds high watermark={}, evicting to {}", projected, highWatermark, lowWatermark);
        List<RepoCacheEntry> entries = repository.findAllByOrderByLastAccessedAtAsc();
        long evictedBytes = 0;
        int evictedEntries = 0;
        for (RepoCacheEntry entry : entries) {
            if (projected <= lowWatermark) {
                break;
            }
            projected -= entry.getSizeBytes();
            evictedBytes += entry.getSizeBytes();
            evictedEntries++;
            repository.delete(entry);
            log.info("Evicted repo cache entry {} size={} bytes", entry.getId(), entry.getSizeBytes());
        }
        if (evictedEntries > 0) {
            evictionCount.addAndGet(evictedEntries);
            lastEvictionEpochMs.set(Instant.now().toEpochMilli());
            lastEvictedBytes.set(evictedBytes);
        }
    }

    public void restore(RepoCacheEntry entry, Path targetDir) {
        try {
            Files.createDirectories(targetDir);
            try (ZipInputStream zis = new ZipInputStream(new ByteArrayInputStream(entry.getArchiveBlob()))) {
                ZipEntry zipEntry;
                while ((zipEntry = zis.getNextEntry()) != null) {
                    Path resolved = targetDir.resolve(zipEntry.getName()).normalize();
                    if (!resolved.startsWith(targetDir.normalize())) {
                        throw new IOException("Zip entry outside target dir: " + zipEntry.getName());
                    }
                    if (zipEntry.isDirectory()) {
                        Files.createDirectories(resolved);
                    } else {
                        Path parent = resolved.getParent();
                        if (parent != null) {
                            Files.createDirectories(parent);
                        }
                        Files.write(resolved, zis.readAllBytes());
                    }
                }
            }
            entry.setLastAccessedAt(Instant.now());
            repository.save(entry);
        } catch (IOException e) {
            throw new IllegalStateException("Failed to restore cached repository", e);
        }
    }

    @Transactional(readOnly = true)
    public long getTotalSizeBytes() {
        return repository.totalSizeBytes();
    }

    @Transactional(readOnly = true)
    public long getEntryCount() {
        return repository.count();
    }

    public long getMaxBytes() {
        return maxBytes;
    }

    public int getHighWatermarkPercent() {
        return highWatermarkPercent;
    }

    public int getEvictLowWatermarkPercent() {
        return evictLowWatermarkPercent;
    }

    public long getEvictionCount() {
        return evictionCount.get();
    }

    public long getLastEvictionEpochMs() {
        return lastEvictionEpochMs.get();
    }

    public long getLastEvictedBytes() {
        return lastEvictedBytes.get();
    }

    private byte[] zipDirectory(Path sourceDir) {
        try (ByteArrayOutputStream baos = new ByteArrayOutputStream();
             ZipOutputStream zos = new ZipOutputStream(baos)) {
            List<Path> paths;
            try (var stream = Files.walk(sourceDir)) {
                paths = stream.filter(Files::isRegularFile)
                        .sorted(Comparator.naturalOrder())
                        .toList();
            }
            for (Path path : paths) {
                if (path.toString().contains("/.git/") || path.toString().contains("\\.git\\")) {
                    continue;
                }
                String entryName = sourceDir.relativize(path).toString().replace('\\', '/');
                zos.putNextEntry(new ZipEntry(entryName));
                Files.copy(path, zos);
                zos.closeEntry();
            }
            zos.finish();
            return baos.toByteArray();
        } catch (IOException e) {
            throw new IllegalStateException("Failed to archive repository workspace", e);
        }
    }
}
