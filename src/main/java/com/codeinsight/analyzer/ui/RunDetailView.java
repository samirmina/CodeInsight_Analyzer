package com.codeinsight.analyzer.ui;

import com.codeinsight.analyzer.domain.AnalysisReport;
import com.codeinsight.analyzer.domain.QualityFinding;
import com.codeinsight.analyzer.domain.Severity;
import com.codeinsight.analyzer.service.analysis.AnalysisRunRegistry;
import com.codeinsight.analyzer.service.report.ReportExportService;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.Anchor;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Pre;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.value.ValueChangeMode;
import com.vaadin.flow.router.BeforeEvent;
import com.vaadin.flow.router.HasUrlParameter;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.server.StreamResource;

import org.springframework.beans.factory.annotation.Autowired;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Route(value = "runs/detail", layout = MainLayout.class)
@PageTitle("Run Detail | CodeInsight Analyzer")
public class RunDetailView extends VerticalLayout implements HasUrlParameter<String> {

    private static final long serialVersionUID = 1L;

    private final transient AnalysisRunRegistry registry;
    private final transient ReportExportService exportService;
    private String runId;

    RunDetailView(AnalysisRunRegistry registry) {
        this(registry, new ReportExportService(new ObjectMapper().findAndRegisterModules()));
    }

    @Autowired
    public RunDetailView(AnalysisRunRegistry registry, ReportExportService exportService) {
        this.registry = registry;
        this.exportService = exportService;
        setSizeFull();
        setPadding(true);
    }

    RunDetailView(AnalysisRunRegistry registry, ObjectMapper objectMapper) {
        this(registry, new ReportExportService(objectMapper));
    }

    @Override
    public void setParameter(BeforeEvent event, String parameter) {
        this.runId = parameter;
        render();
    }

    private void render() {
        removeAll();
        add(new H2("Run Detail"));
        Button refresh = new Button("Refresh", e -> render());
        add(refresh);
        registry.get(runId).ifPresentOrElse(status -> {
            add(new Paragraph("Run ID: " + status.id()));
            add(new Paragraph("State: " + status.state() + " (" + status.progress() + "%)"));
            add(new Paragraph("Message: " + status.message()));
            AnalysisReport report = status.report();
            if (report != null) {
                renderReport(report);
            } else {
                add(new Paragraph("Report not ready yet. Refresh when analysis completes."));
            }
        }, () -> add(new Paragraph("Run not found: " + runId)));
    }

    private void renderReport(AnalysisReport report) {
        add(new H3("Summary"));
        add(new Paragraph("Repository: " + report.repositoryUrl()));
        add(new Paragraph("Requested ref: " + (report.requestedRef() == null ? "" : report.requestedRef()) + " | Resolved commit: " + report.resolvedCommit()));
        add(new Paragraph("Duration: " + report.durationMs() + " ms | Quality gate: " + report.qualityGateStatus() + " | Confidence: " + report.overallConfidence() + "%"));
        add(new Paragraph("Files: " + report.summary().totalFiles() + ", LOC: " + report.summary().totalLinesOfCode() + ", Classes: " + report.summary().totalClasses() + ", Methods: " + report.summary().totalMethods()));
        add(new Paragraph("Critical: " + report.summary().criticalIssues() + ", Major: " + report.summary().majorIssues() + ", Minor: " + report.summary().minorIssues()));
        add(new Paragraph("Scanned: " + report.summary().scannedFiles() + ", Ignored: " + report.summary().ignoredFiles()
                + ", Unsupported: " + report.summary().unsupportedFiles() + ", Oversized/limit: " + report.summary().oversizedFiles()
                + ", Unreadable: " + report.summary().unreadableFiles() + ", Parse errors: " + report.summary().parseErrorFiles()));

        add(new H3("Insights"));
        add(new Paragraph("Severity counts: " + countBySeverity(report)));
        add(new Paragraph("Category counts: " + countByCategory(report)));
        add(new Paragraph("Rule counts: " + countByRule(report)));
        add(new Paragraph("Top files by findings: " + topFiles(report)));
        add(new HorizontalLayout(
                buildExport(report, "json", "application/json", "Download JSON report"),
                buildExport(report, "csv", "text/csv", "Download CSV report"),
                buildExport(report, "md", "text/markdown", "Download Markdown report")
        ));

        add(new H3("Findings"));
        ComboBox<Severity> severityFilter = new ComboBox<>("Severity");
        severityFilter.setItems(Severity.values());
        severityFilter.setClearButtonVisible(true);
        ComboBox<String> ruleFilter = new ComboBox<>("Rule");
        ruleFilter.setItems(report.findings().stream().map(QualityFinding::getRuleName).distinct().sorted().toList());
        ruleFilter.setClearButtonVisible(true);
        TextField fileFilter = new TextField("File contains");
        fileFilter.setValueChangeMode(ValueChangeMode.EAGER);
        fileFilter.setClearButtonVisible(true);
        TextField messageFilter = new TextField("Message contains");
        messageFilter.setValueChangeMode(ValueChangeMode.EAGER);
        messageFilter.setClearButtonVisible(true);

        Grid<QualityFinding> findingGrid = new Grid<>(QualityFinding.class, false);
        findingGrid.addColumn(QualityFinding::getSeverity).setHeader("Severity").setAutoWidth(true).setSortable(true);
        findingGrid.addColumn(QualityFinding::getRuleName).setHeader("Rule").setAutoWidth(true).setSortable(true);
        findingGrid.addColumn(QualityFinding::getFilePath).setHeader("File").setAutoWidth(true).setFlexGrow(1).setSortable(true);
        findingGrid.addColumn(f -> f.getStartLine() == null ? "" : String.valueOf(f.getStartLine())).setHeader("Line").setAutoWidth(true);
        findingGrid.addColumn(QualityFinding::getMessage).setHeader("Message").setAutoWidth(true).setFlexGrow(2);

        Runnable applyFilters = () -> findingGrid.setItems(report.findings().stream()
                .filter(f -> severityFilter.getValue() == null || f.getSeverity() == severityFilter.getValue())
                .filter(f -> ruleFilter.getValue() == null || ruleFilter.getValue().equals(f.getRuleName()))
                .filter(f -> containsIgnoreCase(f.getFilePath(), fileFilter.getValue()))
                .filter(f -> containsIgnoreCase(f.getMessage(), messageFilter.getValue()))
                .toList());
        severityFilter.addValueChangeListener(e -> applyFilters.run());
        ruleFilter.addValueChangeListener(e -> applyFilters.run());
        fileFilter.addValueChangeListener(e -> applyFilters.run());
        messageFilter.addValueChangeListener(e -> applyFilters.run());

        findingGrid.setItems(report.findings());
        findingGrid.setHeight("320px");
        add(new HorizontalLayout(severityFilter, ruleFilter, fileFilter, messageFilter));
        add(findingGrid);

        add(new H3("Notes"));
        Pre notes = new Pre(String.join("\n", report.notes()));
        notes.setWidthFull();
        add(notes);
    }

    private Anchor buildExport(AnalysisReport report, String ext, String contentType, String label) {
        String filename = exportService.fileName(report, ext);
        StreamResource resource = new StreamResource(filename, () -> new ByteArrayInputStream(exportBytes(report, ext)));
        resource.setContentType(contentType);
        Anchor anchor = new Anchor(resource, label);
        anchor.getElement().setAttribute("download", true);
        return anchor;
    }

    private byte[] exportBytes(AnalysisReport report, String ext) {
        return switch (ext) {
            case "csv" -> exportService.toCsv(report);
            case "md" -> exportService.toMarkdown(report);
            default -> exportService.toJson(report);
        };
    }

    private String countBySeverity(AnalysisReport report) {
        Map<String, Long> counts = report.findings().stream()
                .collect(Collectors.groupingBy(f -> String.valueOf(f.getSeverity()), LinkedHashMap::new, Collectors.counting()));
        return counts.isEmpty() ? "none" : counts.toString();
    }

    private String countByCategory(AnalysisReport report) {
        Map<String, Long> counts = report.findings().stream()
                .collect(Collectors.groupingBy(f -> String.valueOf(f.getCategory()), LinkedHashMap::new, Collectors.counting()));
        return counts.isEmpty() ? "none" : counts.toString();
    }

    private String countByRule(AnalysisReport report) {
        Map<String, Long> counts = report.findings().stream()
                .collect(Collectors.groupingBy(QualityFinding::getRuleName, Collectors.counting()))
                .entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue(Comparator.reverseOrder()).thenComparing(Map.Entry.comparingByKey()))
                .limit(10)
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue, (a, b) -> a, LinkedHashMap::new));
        return counts.isEmpty() ? "none" : counts.toString();
    }

    private String topFiles(AnalysisReport report) {
        Map<String, Long> counts = report.findings().stream()
                .filter(f -> f.getFilePath() != null && !f.getFilePath().isBlank())
                .collect(Collectors.groupingBy(QualityFinding::getFilePath, Collectors.counting()))
                .entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue(Comparator.reverseOrder()).thenComparing(Map.Entry.comparingByKey()))
                .limit(5)
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue, (a, b) -> a, LinkedHashMap::new));
        return counts.isEmpty() ? "none" : counts.toString();
    }

    private String safeId(String id) {
        if (id == null || id.isBlank()) return "unknown";
        return id.replaceAll("[^a-zA-Z0-9_-]", "_");
    }

    private boolean containsIgnoreCase(String value, String query) {
        if (query == null || query.isBlank()) return true;
        return value != null && value.toLowerCase().contains(query.toLowerCase());
    }
}
