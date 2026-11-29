package com.codeinsight.analyzer.service.git;

import com.codeinsight.analyzer.domain.AnalysisRequest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

class GitRepositoryServiceTest {

    @TempDir
    Path temp;

    @Test
    void rejectsNonGithubUrls() {
        GitRepositoryService service = new GitRepositoryService(temp.toString(), 1024, 10);
        AnalysisRequest request = new AnalysisRequest("file:///tmp/repo", "", true);
        assertThatThrownBy(() -> service.cloneRepository("run-1", request))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("GitHub");
    }

    @Test
    void rejectsUnsafeRef() {
        GitRepositoryService service = new GitRepositoryService(temp.toString(), 1024, 10);
        AnalysisRequest request = new AnalysisRequest("https://github.com/octocat/Hello-World", "--upload-pack=evil", true);
        assertThatThrownBy(() -> service.cloneRepository("run-2", request))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Invalid git ref");
    }

    @Test
    void rejectsOversizedRepositoryLimitConfigOnNegative() {
        GitRepositoryService service = new GitRepositoryService(temp.toString(), 0, 10);
        assertThatThrownBy(() -> service.cloneRepository("run-3", new AnalysisRequest("https://github.com/octocat/Hello-World", "", true)))
                .isInstanceOf(Exception.class);
    }
}
