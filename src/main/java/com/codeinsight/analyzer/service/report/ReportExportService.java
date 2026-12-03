package com.codeinsight.analyzer.service.report;

import com.codeinsight.analyzer.domain.AnalysisReport;
import com.codeinsight.analyzer.domain.QualityFinding;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
public class ReportExportService {

    private final ObjectMapper objectMapper;

    public ReportExportService(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public byte[] toJson(AnalysisReport report) {
        Objects.requireNonNull(report, "report");
        try {
            return objectMapper.writerWithDefaultPrettyPrinter().writeValueAsBytes(report);
        } catch (JsonProcessingException e) {
            return "{\"error\":\"Failed to serialize report\"}".getBytes(StandardCharsets.UTF_8);
        }
    }

    public byte[] toCsv(AnalysisReport report) {
        Objects.requireNonNull(report, "report");
        StringBuilder sb = new StringBuilder();
        sb.append("id,ruleId,ruleName,severity,category,filePath,startLine,endLine,elementName,message,description,suggestion\n");
        for (QualityFinding f : report.findings()) {
            csv(sb, f.getId()).append(',');
            csv(sb, f.getRuleId()).append(',');
            csv(sb, f.getRuleName()).append(',');
            csv(sb, f.getSeverity() == null ? "" : f.getSeverity().name()).append(',');
            csv(sb, f.getCategory() == null ? "" : f.getCategory().name()).append(',');
            csv(sb, f.getFilePath()).append(',');
            csv(sb, f.getStartLine() == null ? "" : String.valueOf(f.getStartLine())).append(',');
            csv(sb, f.getEndLine() == null ? "" : String.valueOf(f.getEndLine())).append(',');
            csv(sb, f.getElementName()).append(',');
            csv(sb, f.getMessage()).append(',');
            csv(sb, f.getDescription()).append(',');
            csv(sb, f.getSuggestion()).append('\n');
        }
        return sb.toString().getBytes(StandardCharsets.UTF_8);
    }

    public byte[] toMarkdown(AnalysisReport report) {
        Objects.requireNonNull(report, "report");
        StringBuilder sb = new StringBuilder();
        sb.append("# Analysis Report\n\n");
        sb.append("- Run ID: ").append(safe(report.id())).append('\n');
        sb.append("- Repository: ").append(safe(report.repositoryUrl())).append('\n');
        sb.append("- Requested ref: ").append(safe(report.requestedRef())).append('\n');
        sb.append("- Resolved commit: ").append(safe(report.resolvedCommit())).append('\n');
        sb.append("- Started: ").append(report.startedAt()).append('\n');
        sb.append("- Finished: ").append(report.finishedAt()).append('\n');
        sb.append("- Duration ms: ").append(report.durationMs()).append('\n');
        sb.append("- Quality gate: ").append(safe(report.qualityGateStatus())).append('\n');
        sb.append("- Confidence: ").append(report.overallConfidence()).append("%\n\n");

        sb.append("## Summary\n\n");
        sb.append("| Metric | Value |\n|---|---:|\n");
        sb.append("| Files | ").append(report.summary().totalFiles()).append(" |\n");
        sb.append("| LOC | ").append(report.summary().totalLinesOfCode()).append(" |\n");
        sb.append("| Classes | ").append(report.summary().totalClasses()).append(" |\n");
        sb.append("| Methods | ").append(report.summary().totalMethods()).append(" |\n");
        sb.append("| Critical | ").append(report.summary().criticalIssues()).append(" |\n");
        sb.append("| Major | ").append(report.summary().majorIssues()).append(" |\n");
        sb.append("| Minor | ").append(report.summary().minorIssues()).append(" |\n");
        sb.append("| Scanned files | ").append(report.summary().scannedFiles()).append(" |\n");
        sb.append("| Ignored files | ").append(report.summary().ignoredFiles()).append(" |\n");
        sb.append("| Unsupported files | ").append(report.summary().unsupportedFiles()).append(" |\n");
        sb.append("| Oversized/limit files | ").append(report.summary().oversizedFiles()).append(" |\n");
        sb.append("| Unreadable files | ").append(report.summary().unreadableFiles()).append(" |\n");
        sb.append("| Parse error files | ").append(report.summary().parseErrorFiles()).append(" |\n\n");

        sb.append("## Findings\n\n");
        sb.append("| Severity | Rule | File | Line | Message |\n|---|---|---|---:|---|\n");
        for (QualityFinding f : report.findings()) {
            sb.append("| ").append(safe(f.getSeverity() == null ? "" : f.getSeverity().name()))
                    .append(" | ").append(safe(f.getRuleName()))
                    .append(" | ").append(mdCell(f.getFilePath()))
                    .append(" | ").append(f.getStartLine() == null ? "" : f.getStartLine())
                    .append(" | ").append(mdCell(f.getMessage()))
                    .append(" |\n");
        }
        if (report.findings().isEmpty()) {
            sb.append("| - | - | - | - | No findings |\n");
        }
        sb.append('\n');

        sb.append("## Rule Counts\n\n");
        Map<String, Long> byRule = report.findings().stream()
                .collect(Collectors.groupingBy(QualityFinding::getRuleName, Collectors.counting()))
                .entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue(Comparator.reverseOrder()).thenComparing(Map.Entry.comparingByKey()))
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue, (a, b) -> a, LinkedHashMap::new));
        if (byRule.isEmpty()) {
            sb.append("No findings.\n");
        } else {
            for (var e : byRule.entrySet()) sb.append("- ").append(safe(e.getKey())).append(": ").append(e.getValue()).append('\n');
        }
        sb.append("\n## Notes\n\n");
        if (report.notes().isEmpty()) sb.append("None.\n");
        else for (String note : report.notes()) sb.append("- ").append(safe(note)).append('\n');
        return sb.toString().getBytes(StandardCharsets.UTF_8);
    }

    public String fileName(AnalysisReport report, String ext) {
        String id = report == null || report.id() == null || report.id().isBlank() ? "unknown" : report.id().replaceAll("[^a-zA-Z0-9_-]", "_");
        String cleanExt = ext == null ? "txt" : ext.replaceAll("[^a-zA-Z0-9]", "");
        return "analysis-report-" + id + "." + cleanExt;
    }

    private static StringBuilder csv(StringBuilder sb, String value) {
        String v = value == null ? "" : value;
        boolean quote = v.contains(",") || v.contains("\"") || v.contains("\n") || v.contains("\r");
        if (quote) {
            sb.append('"').append(v.replace("\"", "\"\"")).append('"');
        } else {
            sb.append(v);
        }
        return sb;
    }

    private static String safe(String value) {
        return value == null ? "" : value;
    }

    private static String mdCell(String value) {
        return safe(value).replace("|", "\\|").replace("\n", " ").replace("\r", "");
    }
}
