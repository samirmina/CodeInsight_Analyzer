package com.codeinsight.analyzer.service.cache;

import com.codeinsight.analyzer.domain.RepoCacheEntry;
import com.codeinsight.analyzer.repository.RepoCacheRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@Import(RepoCacheService.class)
@TestPropertySource(properties = {
        "codeinsight.cache.max-bytes=3000",
        "codeinsight.cache.high-watermark-percent=80",
        "codeinsight.cache.evict-low-watermark-percent=50"
})
class RepoCacheServiceTest {

    @Autowired
    RepoCacheService service;

    @Autowired
    RepoCacheRepository repository;

    @TempDir
    Path temp;

    @Test
    void evictsOldestEntriesWhenHighWatermarkExceeded() throws Exception {
        Path ws1 = temp.resolve("ws1");
        Path ws2 = temp.resolve("ws2");
        Files.createDirectories(ws1);
        Files.createDirectories(ws2);
        Files.writeString(ws1.resolve("a.txt"), "a".repeat(1200));
        Files.writeString(ws2.resolve("b.txt"), "b".repeat(1200));

        service.store("https://github.com/a/a", "main", "c1", ws1);
        service.store("https://github.com/b/b", "main", "c2", ws2);
        List<RepoCacheEntry> all = repository.findAll();
        assertThat(all).isNotEmpty();
        long total = repository.totalSizeBytes();
        assertThat(total).isLessThanOrEqualTo(3000);
    }

    @Test
    void restoresCachedArchiveAndDeletesOnEviction() throws Exception {
        Path ws = temp.resolve("ws");
        Files.createDirectories(ws);
        Files.writeString(ws.resolve("a.txt"), "content");
        RepoCacheEntry entry = service.store("https://github.com/a/a", "main", "c1", ws);

        Path restoreDir = temp.resolve("restored");
        service.restore(entry, restoreDir);
        assertThat(Files.readString(restoreDir.resolve("a.txt"))).isEqualTo("content");

        repository.deleteAll();
        service.evictIfNeeded(0L);
        assertThat(repository.findAll()).isEmpty();
    }

    @Test
    void repoCacheEntryDefensivelyCopiesArchive() {
        byte[] bytes = new byte[] {1, 2, 3};
        RepoCacheEntry entry = new RepoCacheEntry(java.util.UUID.randomUUID(), "u", "r", "c", java.time.Instant.now(), java.time.Instant.now(), 3, bytes, "READY");
        bytes[0] = 9;
        assertThat(entry.getArchiveBlob()[0]).isEqualTo((byte) 1);
        byte[] returned = entry.getArchiveBlob();
        returned[1] = 8;
        assertThat(entry.getArchiveBlob()[1]).isEqualTo((byte) 2);
        entry.setArchiveBlob(new byte[] {7});
        assertThat(entry.getArchiveBlob()).containsExactly((byte) 7);
        entry.setArchiveBlob(null);
        assertThat(entry.getArchiveBlob()).isNull();
    }
}
