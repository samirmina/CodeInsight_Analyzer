package com.codeinsight.analyzer.service.report;

import com.codeinsight.analyzer.domain.AnalysisReport;
import com.codeinsight.analyzer.domain.AnalysisSummary;
import com.codeinsight.analyzer.domain.FindingCategory;
import com.codeinsight.analyzer.domain.QualityFinding;
import com.codeinsight.analyzer.domain.Severity;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class ReportExportServiceTest {

    private final ReportExportService service = new ReportExportService(new ObjectMapper().findAndRegisterModules());

    @Test
    void exportsJson() throws Exception {
        AnalysisReport report = report();
        byte[] bytes = service.toJson(report);
        JsonNode node = new ObjectMapper().findAndRegisterModules().readTree(bytes);
        assertThat(node.get("id").asText()).isEqualTo("run-1");
        assertThat(node.get("repositoryUrl").asText()).contains("github.com/a/b");
        assertThat(node.get("findings")).hasSize(1);
        assertThat(node.get("summary").get("parseErrorFiles").asInt()).isEqualTo(2);
    }

    @Test
    void exportsCsvWithEscaping() {
        QualityFinding finding = new QualityFinding("R1", "RuleA", Severity.MAJOR, FindingCategory.CODE_SMELL,
                "has,comma and \"quote\"", "desc", "src/Main.java", 10, 12, "Main", "fix");
        AnalysisReport report = report(finding);
        String csv = new String(service.toCsv(report), StandardCharsets.UTF_8);
        assertThat(csv).startsWith("id,ruleId,ruleName,severity,category,filePath,startLine,endLine,elementName,message,description,suggestion");
        assertThat(csv).contains("\"has,comma and \"\"quote\"\"\"");
        assertThat(csv).contains("src/Main.java");
    }

    @Test
    void exportsMarkdown() {
        String md = new String(service.toMarkdown(report()), StandardCharsets.UTF_8);
        assertThat(md).contains("# Analysis Report");
        assertThat(md).contains("| Files | 1 |");
        assertThat(md).contains("| RuleA |");
        assertThat(md).contains("## Notes");
        assertThat(md).contains("- note");
    }

    @Test
    void buildsSafeFileName() {
        assertThat(service.fileName(report(), "json")).isEqualTo("analysis-report-run-1.json");
        assertThat(service.fileName(report(), "csv")).isEqualTo("analysis-report-run-1.csv");
    }

    private AnalysisReport report() {
        QualityFinding finding = new QualityFinding("R1", "RuleA", Severity.MAJOR, FindingCategory.CODE_SMELL,
                "msg", "desc", "src/Main.java", 10, 12, "Main", "fix");
        return report(finding);
    }

    private AnalysisReport report(QualityFinding finding) {
        AnalysisSummary summary = new AnalysisSummary(1, 10, 1, 2, Map.of("Java", 1), 0, 1, 0, 1,
                5, 2, 1, 1, 0, 2);
        Instant now = Instant.parse("2026-12-03T00:00:00Z");
        return new AnalysisReport("run-1", "https://github.com/a/b", "main", "abc123",
                now, now, 123L, summary, List.of(), List.of(finding), Map.of("Java", 90), 90, "FAIL", List.of("note"));
    }
}
