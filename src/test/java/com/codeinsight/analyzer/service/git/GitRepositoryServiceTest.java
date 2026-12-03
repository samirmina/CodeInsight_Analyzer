package com.codeinsight.analyzer.service.git;

import com.codeinsight.analyzer.domain.AnalysisRequest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class GitRepositoryServiceTest {

    @TempDir
    Path temp;

    @Test
    void rejectsNonGithubUrls() {
        GitRepositoryService service = new GitRepositoryService(temp.toString(), 1024, 10, "");
        AnalysisRequest request = new AnalysisRequest("file:///tmp/repo", "", true);
        assertThatThrownBy(() -> service.cloneRepository("run-1", request))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("GitHub");
    }

    @Test
    void rejectsMissingRepositoryUrl() {
        GitRepositoryService service = new GitRepositoryService(temp.toString(), 1024, 10, "");
        AnalysisRequest request = new AnalysisRequest(" ", "", true);
        assertThatThrownBy(() -> service.cloneRepository("run-1b", request))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("required");
    }

    @Test
    void rejectsUnsafeRef() {
        GitRepositoryService service = new GitRepositoryService(temp.toString(), 1024, 10, "");
        AnalysisRequest request = new AnalysisRequest("https://github.com/octocat/Hello-World", "--upload-pack=evil", true);
        assertThatThrownBy(() -> service.cloneRepository("run-2", request))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Invalid git ref");
    }

    @Test
    void rejectsPathTraversalRef() {
        GitRepositoryService service = new GitRepositoryService(temp.toString(), 1024, 10, "");
        AnalysisRequest request = new AnalysisRequest("https://github.com/octocat/Hello-World", "refs/../heads/main", true);
        assertThatThrownBy(() -> service.cloneRepository("run-2b", request))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Invalid git ref");
    }

    @Test
    void rejectsOversizedRepositoryLimitConfigOnNegative() {
        GitRepositoryService service = new GitRepositoryService(temp.toString(), 0, 10, "");
        assertThatThrownBy(() -> service.cloneRepository("run-3", new AnalysisRequest("https://github.com/octocat/Hello-World", "", true)))
                .isInstanceOf(Exception.class);
    }

    @Test
    void cleanupRemovesDirectory() throws Exception {
        GitRepositoryService service = new GitRepositoryService(temp.toString(), 1024, 10, "");
        Path dir = temp.resolve("to-delete/sub");
        Files.createDirectories(dir);
        Files.writeString(dir.resolve("file.txt"), "x");
        service.cleanup(temp.resolve("to-delete"));
        assertThat(Files.exists(temp.resolve("to-delete"))).isFalse();
    }

    @Test
    void cleanupIgnoresNullAndMissing() throws Exception {
        GitRepositoryService service = new GitRepositoryService(temp.toString(), 1024, 10, "");
        service.cleanup(null);
        service.cleanup(temp.resolve("missing"));
        assertThat(Files.exists(temp.resolve("missing"))).isFalse();
    }
}
