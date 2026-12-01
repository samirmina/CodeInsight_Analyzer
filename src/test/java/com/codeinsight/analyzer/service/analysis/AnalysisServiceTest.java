package com.codeinsight.analyzer.service.analysis;

import com.codeinsight.analyzer.domain.AnalysisRequest;
import com.codeinsight.analyzer.domain.RepoCacheEntry;
import com.codeinsight.analyzer.service.cache.RepoCacheService;
import com.codeinsight.analyzer.service.git.GitRepositoryService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import java.time.Instant;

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
        var report = service.analyze(new AnalysisRequest("https://github.com/o/r", "main", true));

        assertThat(report.resolvedCommit()).isEqualTo("abc123");
        assertThat(report.summary().totalFiles()).isGreaterThanOrEqualTo(1);
        assertThat(report.summary().totalMethods()).isGreaterThanOrEqualTo(1);
    }
}
