package com.codeinsight.analyzer.service.analysis;

import com.codeinsight.analyzer.domain.AnalysisReport;
import com.codeinsight.analyzer.domain.AnalysisSummary;
import com.codeinsight.analyzer.repository.AnalysisRunRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@Import({AnalysisRunPersistenceService.class, AnalysisRunRegistry.class, org.springframework.boot.autoconfigure.jackson.JacksonAutoConfiguration.class})
@TestPropertySource(properties = {
        "codeinsight.analysis.max-runs=200",
        "codeinsight.analysis.retention-days=30",
        "codeinsight.analysis.max-report-chars=2000000"
})
class AnalysisRunRegistryTest {

    @Autowired
    AnalysisRunRegistry registry;

    @Autowired
    AnalysisRunRepository repository;

    @Autowired
    ObjectMapper objectMapper;

    @Test
    void createUpdateCompleteFailAndList() {
        String id = registry.create();
        assertThat(registry.get(id)).isPresent();
        assertThat(registry.get(id).orElseThrow().state()).isEqualTo("QUEUED");

        registry.update(id, "RUNNING", 50, "working");
        assertThat(registry.get(id).orElseThrow().progress()).isEqualTo(50);

        registry.complete(id, report(id));
        AnalysisRunRegistry.RunStatus done = registry.get(id).orElseThrow();
        assertThat(done.state()).isEqualTo("COMPLETED");
        assertThat(done.report()).isNotNull();
        assertThat(done.report().repositoryUrl()).isEqualTo("u");

        String id2 = registry.create();
        registry.fail(id2, "boom");
        assertThat(registry.get(id2).orElseThrow().state()).isEqualTo("FAILED");
        assertThat(registry.get(id2).orElseThrow().message()).isEqualTo("boom");

        assertThat(registry.list()).extracting(AnalysisRunRegistry.RunStatus::id).contains(id, id2);
        assertThat(registry.get("missing")).isEmpty();
        assertThat(repository.count()).isGreaterThanOrEqualTo(2);
    }

    private AnalysisReport report(String id) {
        Instant now = Instant.now();
        AnalysisSummary summary = new AnalysisSummary(0, 0, 0, 0, Map.of(), 0, 0, 0, 0);
        return new AnalysisReport(id, "u", "main", "c", now, now, 1L, summary, List.of(), List.of(), Map.of(), 0, "PASS", List.of());
    }
}
