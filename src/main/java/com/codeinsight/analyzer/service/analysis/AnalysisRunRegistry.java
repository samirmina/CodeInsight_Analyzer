package com.codeinsight.analyzer.service.analysis;

import com.codeinsight.analyzer.domain.AnalysisReport;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Component
public class AnalysisRunRegistry {
    public record RunStatus(String id, String state, int progress, String message, Instant updatedAt, AnalysisReport report) {}

    private final AnalysisRunPersistenceService persistence;

    public AnalysisRunRegistry(AnalysisRunPersistenceService persistence) {
        this.persistence = persistence;
    }

    public String create() {
        String id = java.util.UUID.randomUUID().toString();
        persistence.create(id);
        return id;
    }

    public void update(String id, String state, int progress, String message) {
        persistence.update(id, state, progress, message);
    }

    public void complete(String id, AnalysisReport report) {
        persistence.complete(id, report);
    }

    public void fail(String id, String message) {
        persistence.fail(id, message);
    }

    public Optional<RunStatus> get(String id) {
        return persistence.get(id);
    }

    public List<RunStatus> list() {
        return persistence.list();
    }
}
