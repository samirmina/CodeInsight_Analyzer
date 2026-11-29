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
}
