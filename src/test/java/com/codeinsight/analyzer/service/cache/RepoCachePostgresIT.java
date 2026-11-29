package com.codeinsight.analyzer.service.cache;

import com.codeinsight.analyzer.domain.RepoCacheEntry;
import com.codeinsight.analyzer.repository.RepoCacheRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.TestPropertySource;
import org.testcontainers.DockerClientFactory;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

@Testcontainers(disabledWithoutDocker = true)
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(RepoCacheService.class)
@TestPropertySource(properties = {
        "spring.flyway.enabled=true",
        "spring.jpa.hibernate.ddl-auto=validate",
        "codeinsight.cache.max-bytes=5000000",
        "codeinsight.cache.high-watermark-percent=80",
        "codeinsight.cache.evict-low-watermark-percent=70"
})
class RepoCachePostgresIT {

    static PostgreSQLContainer<?> postgres;
    static {
        try {
            if (DockerClientFactory.instance().isDockerAvailable()) {
                postgres = new PostgreSQLContainer<>("postgres:16-alpine");
                postgres.start();
            }
        } catch (Throwable ignored) {
        }
    }

    @DynamicPropertySource
    static void props(DynamicPropertyRegistry registry) {
        assumeTrue(postgres != null && postgres.isRunning(), "Docker/Testcontainers not available");
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
        registry.add("spring.datasource.driver-class-name", postgres::getDriverClassName);
    }

    @Autowired
    RepoCacheService service;

    @Autowired
    RepoCacheRepository repository;

    @TempDir
    Path temp;

    @Test
    void storesAndRestoresLargeArchiveInPostgres() throws Exception {
        assumeTrue(postgres != null && postgres.isRunning(), "Docker/Testcontainers not available");
        Path ws = temp.resolve("ws");
        Files.createDirectories(ws.resolve("src"));
        StringBuilder payload = new StringBuilder();
        for (int i = 0; i < 20000; i++) payload.append("line-").append(i).append("-").append(java.util.UUID.randomUUID()).append("\n");
        Files.writeString(ws.resolve("src/Main.java"), "class Main{}\n" + payload);
        RepoCacheEntry entry = service.store("https://github.com/o/r", "main", "abc123", ws);
        assertThat(entry.getArchiveBlob()).isNotEmpty();
        assertThat(entry.getSizeBytes()).isGreaterThan(0);

        Path restored = temp.resolve("restored");
        RepoCacheEntry saved = repository.findById(entry.getId()).orElseThrow();
        service.restore(saved, restored);
        String restoredText = Files.readString(restored.resolve("src/Main.java"));
        assertThat(restoredText).contains("class Main");
        assertThat(restoredText).contains("line-19999-");
    }
}
