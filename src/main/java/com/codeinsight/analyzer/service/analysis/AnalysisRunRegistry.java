package com.codeinsight.analyzer.service.analysis;

import com.codeinsight.analyzer.domain.AnalysisReport;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class AnalysisRunRegistry {
    public record RunStatus(String id, String state, int progress, String message, Instant updatedAt, AnalysisReport report) {}

    private static final int MAX_RUNS = 200;
    private final Map<String, RunStatus> runs = new ConcurrentHashMap<>();

    public String create() {
        evictIfNeeded();
        String id = UUID.randomUUID().toString();
        runs.put(id, new RunStatus(id, "QUEUED", 0, "Queued", Instant.now(), null));
        return id;
    }

    private void evictIfNeeded() {
        if (runs.size() < MAX_RUNS) {
            return;
        }
        runs.entrySet().stream()
                .sorted(Comparator.comparing(e -> e.getValue().updatedAt()))
                .limit((long) runs.size() - MAX_RUNS + 1)
                .map(Map.Entry::getKey)
                .toList()
                .forEach(runs::remove);
    }

    public void update(String id, String state, int progress, String message) {
        runs.computeIfPresent(id, (k, v) -> new RunStatus(id, state, progress, message, Instant.now(), v.report()));
    }

    public void complete(String id, AnalysisReport report) {
        runs.computeIfPresent(id, (k, v) -> new RunStatus(id, "COMPLETED", 100, "Completed", Instant.now(), report));
    }

    public void fail(String id, String message) {
        runs.computeIfPresent(id, (k, v) -> new RunStatus(id, "FAILED", 100, message, Instant.now(), v.report()));
    }

    public Optional<RunStatus> get(String id) {
        return Optional.ofNullable(runs.get(id));
    }

    public List<RunStatus> list() {
        return runs.values().stream().sorted(Comparator.comparing(RunStatus::updatedAt).reversed()).toList();
    }
}
