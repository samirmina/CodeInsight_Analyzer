package com.codeinsight.analyzer.service.analysis;

import com.codeinsight.analyzer.domain.AnalysisReport;
import com.codeinsight.analyzer.domain.AnalysisSummary;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class AnalysisRunRegistryTest {
    @Test
    void createUpdateCompleteFailAndList() {
        AnalysisRunRegistry registry = new AnalysisRunRegistry();
        String id = registry.create();
        assertThat(registry.get(id)).isPresent();
        assertThat(registry.get(id).orElseThrow().state()).isEqualTo("QUEUED");

        registry.update(id, "RUNNING", 50, "working");
        assertThat(registry.get(id).orElseThrow().progress()).isEqualTo(50);

        registry.complete(id, report(id));
        AnalysisRunRegistry.RunStatus done = registry.get(id).orElseThrow();
        assertThat(done.state()).isEqualTo("COMPLETED");
        assertThat(done.report()).isNotNull();

        String id2 = registry.create();
        registry.fail(id2, "boom");
        assertThat(registry.get(id2).orElseThrow().state()).isEqualTo("FAILED");
        assertThat(registry.get(id2).orElseThrow().message()).isEqualTo("boom");

        assertThat(registry.list()).extracting(AnalysisRunRegistry.RunStatus::id).contains(id, id2);
        assertThat(registry.get("missing")).isEmpty();
    }

    private AnalysisReport report(String id) {
        Instant now = Instant.now();
        AnalysisSummary summary = new AnalysisSummary(0, 0, 0, 0, Map.of(), 0, 0, 0, 0);
        return new AnalysisReport(id, "u", "main", "c", now, now, 1L, summary, List.of(), List.of(), Map.of(), 0, "PASS", List.of());
    }
}
