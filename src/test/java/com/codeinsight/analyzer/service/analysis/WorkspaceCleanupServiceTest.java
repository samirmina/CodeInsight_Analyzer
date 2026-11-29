package com.codeinsight.analyzer.service.analysis;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class WorkspaceCleanupServiceTest {

    @TempDir
    Path tempDir;

    @Test
    void deletesOnlyOldWorkspaces() throws IOException {
        Path oldDir = Files.createDirectories(tempDir.resolve("old-run"));
        Files.writeString(oldDir.resolve("file.txt"), "old");
        Files.setLastModifiedTime(oldDir, FileTime.from(Instant.now().minusSeconds(3 * 24 * 3600)));

        Path newDir = Files.createDirectories(tempDir.resolve("new-run"));
        Files.writeString(newDir.resolve("file.txt"), "new");

        WorkspaceCleanupService service = new WorkspaceCleanupService(tempDir.toString(), 24);
        WorkspaceCleanupService.CleanupResult result = service.cleanup(true);

        assertThat(result.deletedDirectories()).isEqualTo(1);
        assertThat(Files.exists(oldDir)).isFalse();
        assertThat(Files.exists(newDir)).isTrue();
        assertThat(service.getDeletedDirectories()).isEqualTo(1);
        assertThat(service.getDeletedBytes()).isGreaterThan(0);
    }
}
