package com.codeinsight.analyzer.service.git;

import com.codeinsight.analyzer.domain.AnalysisRequest;
import org.eclipse.jgit.api.CloneCommand;
import org.eclipse.jgit.api.Git;
import org.eclipse.jgit.api.errors.InvalidRemoteException;
import org.eclipse.jgit.api.errors.TransportException;
import org.eclipse.jgit.transport.CredentialsProvider;
import org.eclipse.jgit.transport.UsernamePasswordCredentialsProvider;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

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
    void mapsInvalidRemoteToClearMessage() {
        GitRepositoryService service = new GitRepositoryService(temp.toString(), 1024, 10, "", command -> {
            throw new InvalidRemoteException("not found");
        });
        assertThatThrownBy(() -> service.cloneRepository("run-4", new AnalysisRequest("https://github.com/octocat/Hello-World", "", true)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Repository not found or not accessible");
    }

    @Test
    void mapsTransportAuthFailureToClearMessage() {
        GitRepositoryService service = new GitRepositoryService(temp.toString(), 1024, 10, "", command -> {
            throw new TransportException("Authentication is required but no CredentialsProvider has been registered");
        });
        assertThatThrownBy(() -> service.cloneRepository("run-5", new AnalysisRequest("https://github.com/octocat/Hello-World", "", true)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("authentication/authorization")
                .hasMessageContaining("github-token");
    }

    @Test
    void mapsTransportTimeoutToClearMessage() {
        GitRepositoryService service = new GitRepositoryService(temp.toString(), 1024, 10, "", command -> {
            throw new TransportException("Read timed out after 10s");
        });
        assertThatThrownBy(() -> service.cloneRepository("run-6", new AnalysisRequest("https://github.com/octocat/Hello-World", "", true)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("timed out")
                .hasMessageContaining("10s");
    }

    @Test
    void mapsGenericTransportFailure() {
        GitRepositoryService service = new GitRepositoryService(temp.toString(), 1024, 10, "", command -> {
            throw new TransportException("network down");
        });
        assertThatThrownBy(() -> service.cloneRepository("run-7", new AnalysisRequest("https://github.com/octocat/Hello-World", "", true)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Git clone failed")
                .hasMessageContaining("network down");
    }

    @Test
    void wiresGithubTokenWhenConfigured() throws Exception {
        AtomicReference<CloneCommand> captured = new AtomicReference<>();
        Git git = mock(Git.class, RETURNS_DEEP_STUBS);
        when(git.getRepository().resolve("HEAD").getName()).thenReturn("abc123");
        GitRepositoryService service = new GitRepositoryService(temp.toString(), 1024 * 1024, 10, "secret-token", command -> {
            captured.set(command);
            try { Files.createDirectories(temp.resolve("run-8").resolve("repo")); } catch (IOException e) { throw new RuntimeException(e); }
            return git;
        });

        GitRepositoryService.GitCheckout checkout = service.cloneRepository("run-8", new AnalysisRequest("https://github.com/octocat/Hello-World", "main", true));

        assertThat(checkout.commit()).isEqualTo("abc123");
        CloneCommand command = captured.get();
        assertThat(command).isNotNull();
        Object provider = readField(command, "credentialsProvider");
        assertThat(provider).isInstanceOf(UsernamePasswordCredentialsProvider.class);
        verify(git).close();
    }

    @Test
    void doesNotWireTokenWhenBlank() throws Exception {
        AtomicReference<CloneCommand> captured = new AtomicReference<>();
        Git git = mock(Git.class, RETURNS_DEEP_STUBS);
        when(git.getRepository().resolve("HEAD").getName()).thenReturn("def456");
        GitRepositoryService service = new GitRepositoryService(temp.toString(), 1024 * 1024, 10, "  ", command -> {
            captured.set(command);
            try { Files.createDirectories(temp.resolve("run-9").resolve("repo")); } catch (IOException e) { throw new RuntimeException(e); }
            return git;
        });

        service.cloneRepository("run-9", new AnalysisRequest("https://github.com/octocat/Hello-World", "", true));

        assertThat(readField(captured.get(), "credentialsProvider")).isNull();
    }

    @Test
    void reportsUnresolvedRefAfterClone() throws Exception {
        Git git = mock(Git.class, RETURNS_DEEP_STUBS);
        when(git.getRepository().resolve("HEAD")).thenReturn(null);
        GitRepositoryService service = new GitRepositoryService(temp.toString(), 1024 * 1024, 10, "", command -> {
            try { Files.createDirectories(temp.resolve("run-10").resolve("repo")); } catch (IOException e) { throw new RuntimeException(e); }
            return git;
        });

        assertThatThrownBy(() -> service.cloneRepository("run-10", new AnalysisRequest("https://github.com/octocat/Hello-World", "missing-branch", true)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Unable to resolve git ref")
                .hasMessageContaining("missing-branch");
    }

    private static Object readField(Object target, String name) throws Exception {
        Class<?> type = target.getClass();
        while (type != null) {
            try {
                var field = type.getDeclaredField(name);
                field.setAccessible(true);
                return field.get(target);
            } catch (NoSuchFieldException ignored) {
                type = type.getSuperclass();
            }
        }
        throw new NoSuchFieldException(name);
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
