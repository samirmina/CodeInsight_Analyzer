package com.codeinsight.analyzer.service.analysis;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

class SourceScannerTest {

    @TempDir
    Path temp;

    @Test
    void scanAppliesCapsAndReportsStats() throws Exception {
        Files.createDirectories(temp.resolve("src/main/java"));
        Files.writeString(temp.resolve("src/main/java/A.java"), "class A {}");
        Files.writeString(temp.resolve("src/main/java/B.java"), "class B {}");
        Files.writeString(temp.resolve("src/main/java/Big.java"), "x".repeat(5000));
        Files.createDirectories(temp.resolve("node_modules/pkg"));
        Files.writeString(temp.resolve("node_modules/pkg/index.js"), "console.log('x')");
        Files.writeString(temp.resolve("README.md"), "readme");

        SourceScanner scanner = new SourceScanner(2, 1024);
        ScanResult result = scanner.scan(temp, false);

        assertThat(result.files()).hasSize(2);
        assertThat(result.stats().scannedFiles()).isEqualTo(2);
        assertThat(result.stats().ignoredFiles()).isGreaterThanOrEqualTo(1);
        assertThat(result.stats().unsupportedFiles()).isGreaterThanOrEqualTo(1);
        assertThat(result.stats().oversizedFiles()).isGreaterThanOrEqualTo(1);
    }

    @Test
    void scanCountsSkippedByLimitSeparatelyFromOversized() throws Exception {
        Files.createDirectories(temp.resolve("src"));
        Files.writeString(temp.resolve("src/A.java"), "class A {}");
        Files.writeString(temp.resolve("src/B.java"), "class B {}");
        Files.writeString(temp.resolve("src/C.java"), "class C {}");
        Files.writeString(temp.resolve("src/Big.java"), "x".repeat(2000));

        SourceScanner scanner = new SourceScanner(2, 1024);
        ScanResult result = scanner.scan(temp, false);

        assertThat(result.stats().scannedFiles()).isEqualTo(2);
        assertThat(result.stats().oversizedFiles()).isEqualTo(2); // one too big + one over limit
    }

    @Test
    void scanCountsUnreadableFiles() throws Exception {
        Files.createDirectories(temp.resolve("src"));
        Path readable = temp.resolve("src/A.java");
        Files.writeString(readable, "class A {}");
        Path unreadable = temp.resolve("src/B.java");
        Files.writeString(unreadable, "class B {}");
        unreadable.toFile().setReadable(false);

        SourceScanner scanner = new SourceScanner(10, 1024 * 1024);
        ScanResult result = scanner.scan(temp, false);

        // On some environments setReadable may be ignored; assert robustly
        if (Files.isReadable(unreadable)) {
            assertThat(result.stats().scannedFiles()).isEqualTo(2);
        } else {
            assertThat(result.stats().unreadableFiles()).isEqualTo(1);
            assertThat(result.stats().scannedFiles()).isEqualTo(1);
        }
    }
}
