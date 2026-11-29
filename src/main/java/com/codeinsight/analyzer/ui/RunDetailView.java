package com.codeinsight.analyzer.ui;

import com.codeinsight.analyzer.domain.AnalysisReport;
import com.codeinsight.analyzer.domain.QualityFinding;
import com.codeinsight.analyzer.service.analysis.AnalysisRunRegistry;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Pre;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.BeforeEvent;
import com.vaadin.flow.router.HasUrlParameter;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;

import java.util.List;

@Route(value = "runs/detail", layout = MainLayout.class)
@PageTitle("Run Detail | CodeInsight Analyzer")
public class RunDetailView extends VerticalLayout implements HasUrlParameter<String> {

    private static final long serialVersionUID = 1L;

    private final transient AnalysisRunRegistry registry;
    private String runId;

    public RunDetailView(AnalysisRunRegistry registry) {
        this.registry = registry;
        setSizeFull();
        setPadding(true);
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

        add(new H3("Findings"));
        Grid<QualityFinding> findingGrid = new Grid<>(QualityFinding.class, false);
        findingGrid.addColumn(QualityFinding::getSeverity).setHeader("Severity").setAutoWidth(true);
        findingGrid.addColumn(QualityFinding::getRuleName).setHeader("Rule").setAutoWidth(true);
        findingGrid.addColumn(QualityFinding::getFilePath).setHeader("File").setAutoWidth(true).setFlexGrow(1);
        findingGrid.addColumn(f -> f.getStartLine() == null ? "" : String.valueOf(f.getStartLine())).setHeader("Line").setAutoWidth(true);
        findingGrid.addColumn(QualityFinding::getMessage).setHeader("Message").setAutoWidth(true).setFlexGrow(2);
        findingGrid.setItems(report.findings());
        findingGrid.setHeight("320px");
        add(findingGrid);

        add(new H3("Notes"));
        Pre notes = new Pre(String.join("\n", report.notes()));
        notes.setWidthFull();
        add(notes);
    }
}
