package com.codeinsight.analyzer.service.analysis;

import com.codeinsight.analyzer.domain.AnalysisReport;
import com.codeinsight.analyzer.domain.AnalysisRequest;
import com.codeinsight.analyzer.domain.RepoCacheEntry;
import com.codeinsight.analyzer.service.cache.RepoCacheService;
import com.codeinsight.analyzer.service.git.GitRepositoryService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AnalysisServiceTest {

    @TempDir
    Path temp;

    @Test
    void analyzesJavaRepoAndProducesFindings() throws Exception {
        Path ws = temp.resolve("repo");
        Files.createDirectories(ws.resolve("src/main/java/demo"));
        Files.writeString(ws.resolve("src/main/java/demo/Big.java"),
                "package demo; public class Big { public void m(int a,int b,int c,int d,int e,int f){ if(a>0){if(b>0){if(c>0){if(d>0){if(e>0){System.out.println(f);}}}}} } }");

        GitRepositoryService git = mock(GitRepositoryService.class);
        RepoCacheService cache = mock(RepoCacheService.class);
        when(git.cloneRepository(anyString(), any())).thenReturn(new GitRepositoryService.GitCheckout(ws, "https://github.com/o/r", "abc123", 10L));
        when(cache.store(anyString(), any(), anyString(), any())).thenReturn(new RepoCacheEntry(UUID.randomUUID(),"u","r","abc123",Instant.now(),Instant.now(),10,new byte[]{1},"READY"));

        AnalysisService service = new AnalysisService(git, cache, new SourceScanner(5000, 2_097_152L), new JavaSourceAnalyzer(), new RuleEngine());
        AnalysisReport report = service.analyze(new AnalysisRequest("https://github.com/o/r", "main", true));

        assertThat(report.resolvedCommit()).isEqualTo("abc123");
        assertThat(report.summary().totalFiles()).isGreaterThanOrEqualTo(1);
        assertThat(report.summary().totalMethods()).isGreaterThanOrEqualTo(1);
    }

    @Test
    void reportsScanStatsParseDiagnosticsAndProgress() throws Exception {
        Path ws = temp.resolve("repo2");
        Files.createDirectories(ws.resolve("src/main/java/demo"));
        Files.createDirectories(ws.resolve("node_modules/pkg"));
        Files.writeString(ws.resolve("src/main/java/demo/Ok.java"), "package demo; class Ok { void m(){} }");
        Files.writeString(ws.resolve("src/main/java/demo/Bad.java"), "package demo; class Bad { void m( { }");
        Files.writeString(ws.resolve("src/main/java/demo/Big.java"), "x".repeat(2000));
        Files.writeString(ws.resolve("node_modules/pkg/index.js"), "console.log('x')");
        Files.writeString(ws.resolve("README.md"), "readme");

        GitRepositoryService git = mock(GitRepositoryService.class);
        RepoCacheService cache = mock(RepoCacheService.class);
        when(git.cloneRepository(anyString(), any())).thenReturn(new GitRepositoryService.GitCheckout(ws, "https://github.com/o/r", "def456", 10L));
        when(cache.store(anyString(), any(), anyString(), any())).thenReturn(new RepoCacheEntry(UUID.randomUUID(),"u","r","def456",Instant.now(),Instant.now(),10,new byte[]{1},"READY"));

        AnalysisService service = new AnalysisService(git, cache, new SourceScanner(10, 1024), new JavaSourceAnalyzer(), new RuleEngine());
        AtomicInteger maxProgress = new AtomicInteger();
        AnalysisReport report = service.analyze(new AnalysisRequest("https://github.com/o/r", "main", true), (p, m) -> maxProgress.accumulateAndGet(p, Math::max));

        assertThat(report.summary().ignoredFiles()).isGreaterThanOrEqualTo(1);
        assertThat(report.summary().unsupportedFiles()).isGreaterThanOrEqualTo(1);
        assertThat(report.summary().oversizedFiles()).isGreaterThanOrEqualTo(1);
        assertThat(report.summary().parseErrorFiles()).isGreaterThanOrEqualTo(1);
        assertThat(report.notes()).anyMatch(n -> n.contains("Scan guardrails:"));
        assertThat(report.notes()).anyMatch(n -> n.contains("Java parse diagnostics:"));
        assertThat(report.notes()).anyMatch(n -> n.contains("Java AST parsed"));
        assertThat(maxProgress.get()).isGreaterThanOrEqualTo(95);
    }
}
