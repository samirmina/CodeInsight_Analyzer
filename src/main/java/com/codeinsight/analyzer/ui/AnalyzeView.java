package com.codeinsight.analyzer.ui;

import com.codeinsight.analyzer.domain.AnalysisRequest;
import com.codeinsight.analyzer.service.analysis.AnalysisExecutionService;
import com.codeinsight.analyzer.service.analysis.AnalysisRunRegistry;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.formlayout.FormLayout;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;

@Route(value = "", layout = MainLayout.class)
@PageTitle("Analyze | CodeInsight Analyzer")
public class AnalyzeView extends VerticalLayout {

    private static final long serialVersionUID = 1L;

    private final transient AnalysisExecutionService executionService;
    private final transient AnalysisRunRegistry registry;

    public AnalyzeView(AnalysisExecutionService executionService, AnalysisRunRegistry registry) {
        this.executionService = executionService;
        this.registry = registry;
        setSizeFull();
        setPadding(true);
        setSpacing(true);

        add(new H2("Analyze GitHub Repository"));
        add(new Paragraph("Submit a GitHub repository URL. Each run is treated as a new analysis. The cloned repository snapshot is stored in the configured Postgres-backed cache and evicted automatically when cache usage exceeds the configured high watermark."));

        TextField repoUrl = new TextField("GitHub repository URL");
        repoUrl.setPlaceholder("https://github.com/owner/repo");
        repoUrl.setWidthFull();
        TextField ref = new TextField("Branch / tag / commit (optional)");
        ref.setWidthFull();
        Checkbox includeTests = new Checkbox("Include test files", true);

        FormLayout form = new FormLayout(repoUrl, ref, includeTests);
        form.setWidthFull();
        add(form);

        Button analyze = new Button("Start analysis", e -> {
            String url = repoUrl.getValue() == null ? "" : repoUrl.getValue().trim();
            if (url.isEmpty()) {
                Notification.show("Repository URL is required");
                return;
            }
            try {
                String runId = executionService.start(new AnalysisRequest(url, ref.getValue(), includeTests.getValue()));
                Notification.show("Analysis started: " + runId);
                UI.getCurrent().navigate(RunDetailView.class, runId);
            } catch (Exception ex) {
                Notification.show("Failed to start analysis: " + ex.getMessage(), 5000, Notification.Position.MIDDLE);
            }
        });
        add(analyze);
    }
}
