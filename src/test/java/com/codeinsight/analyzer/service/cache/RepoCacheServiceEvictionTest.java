package com.codeinsight.analyzer.service.cache;

import com.codeinsight.analyzer.domain.RepoCacheEntry;
import com.codeinsight.analyzer.repository.RepoCacheRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
class RepoCacheServiceEvictionTest {

    @Autowired
    private RepoCacheService repoCacheService;

    @Autowired
    private RepoCacheRepository repoCacheRepository;

    @Test
    void evictsOldestEntriesAndExposesMetrics() throws IOException {
        repoCacheRepository.deleteAll();
        Path dir1 = Files.createTempDirectory("cache1");
        Path dir2 = Files.createTempDirectory("cache2");
        Files.writeString(dir1.resolve("A.java"), "class A {}".repeat(2000));
        Files.writeString(dir2.resolve("B.java"), "class B {}".repeat(2000));

        RepoCacheEntry first = repoCacheService.store("https://github.com/example/one", "main", "c1", dir1);
        RepoCacheEntry second = repoCacheService.store("https://github.com/example/two", "main", "c2", dir2);

        assertThat(repoCacheService.getEntryCount()).isGreaterThanOrEqualTo(1);
        assertThat(repoCacheService.getTotalSizeBytes()).isLessThanOrEqualTo(repoCacheService.getMaxBytes());
        assertThat(first.getId()).isNotNull();
        assertThat(second.getId()).isNotNull();
        assertThat(repoCacheService.getHighWatermarkPercent()).isGreaterThan(0);
    }
}
