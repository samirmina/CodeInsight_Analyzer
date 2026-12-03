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
@Import({AnalysisRunPersistenceService.class, org.springframework.boot.autoconfigure.jackson.JacksonAutoConfiguration.class})
@TestPropertySource(properties = {
        "codeinsight.analysis.max-runs=2",
        "codeinsight.analysis.retention-days=30",
        "codeinsight.analysis.max-report-chars=50"
})
class AnalysisRunPersistenceServiceTest {

    @Autowired
    AnalysisRunPersistenceService service;

    @Autowired
    AnalysisRunRepository repository;

    @Autowired
    ObjectMapper objectMapper;

    @Test
    void enforcesMaxRunsRetention() {
        Instant base = Instant.parse("2026-12-03T00:00:00Z");
        service.create("r1");
        repository.findById("r1").orElseThrow().setCreatedAt(base);
        repository.flush();
        service.create("r2");
        repository.findById("r2").orElseThrow().setCreatedAt(base.plusSeconds(1));
        repository.flush();
        service.create("r3");
        repository.findById("r3").orElseThrow().setCreatedAt(base.plusSeconds(2));
        repository.flush();
        service.create("r4");
        repository.findById("r4").orElseThrow().setCreatedAt(base.plusSeconds(3));
        repository.flush();
        service.update("r4", "RUNNING", 1, "x");
        List<String> ids = repository.findAll().stream().map(e -> e.getId()).sorted().toList();
        assertThat(ids).hasSizeLessThanOrEqualTo(2);
        assertThat(ids).doesNotContain("r1", "r2");
    }

    @Test
    void dropsOversizedReportPayload() {
        service.create("r5");
        Instant now = Instant.parse("2026-12-03T00:00:00Z");
        AnalysisSummary summary = new AnalysisSummary(1, 1, 1, 1, Map.of("Java", 1), 0, 0, 0, 0);
        AnalysisReport report = new AnalysisReport("r5", "https://github.com/a/b", "main", "abc",
                now, now, 1L, summary, List.of(), List.of(), Map.of("Java", 90), 90, "PASS", List.of("x".repeat(500)));
        service.complete("r5", report);
        AnalysisRunRegistry.RunStatus status = service.get("r5").orElseThrow();
        assertThat(status.state()).isEqualTo("COMPLETED");
        assertThat(status.report()).isNull();
    }
}
