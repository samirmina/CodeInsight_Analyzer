package com.codeinsight.analyzer.ui;

import com.codeinsight.analyzer.service.analysis.WorkspaceCleanupService;
import com.codeinsight.analyzer.service.cache.RepoCacheService;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;

import java.time.Instant;

@Route(value = "cache", layout = MainLayout.class)
@PageTitle("Cache Status | CodeInsight Analyzer")
public class CacheStatusView extends VerticalLayout {

    private static final long serialVersionUID = 1L;

    private final transient RepoCacheService repoCacheService;
    private final transient WorkspaceCleanupService workspaceCleanupService;

    public CacheStatusView(RepoCacheService repoCacheService, WorkspaceCleanupService workspaceCleanupService) {
        this.repoCacheService = repoCacheService;
        this.workspaceCleanupService = workspaceCleanupService;
        setPadding(true);
        setSpacing(true);
        render();
    }

    private void render() {
        removeAll();
        add(new H2("Repo Cache Status"));
        long total = repoCacheService.getTotalSizeBytes();
        long max = repoCacheService.getMaxBytes();
        long entries = repoCacheService.getEntryCount();
        int usagePercent = max == 0 ? 0 : (int) Math.min(100, (total * 100) / max);

        add(new Paragraph("Entries: " + entries));
        add(new Paragraph("Total size: " + total + " bytes (" + usagePercent + "% of max)"));
        add(new Paragraph("Max size: " + max + " bytes"));
        add(new Paragraph("High watermark: " + repoCacheService.getHighWatermarkPercent() + "%"));
        add(new Paragraph("Evict low watermark: " + repoCacheService.getEvictLowWatermarkPercent() + "%"));
        add(new Paragraph("Evictions: " + repoCacheService.getEvictionCount()));
        add(new Paragraph("Last evicted bytes: " + repoCacheService.getLastEvictedBytes()));
        long lastEviction = repoCacheService.getLastEvictionEpochMs();
        add(new Paragraph("Last eviction: " + (lastEviction == 0 ? "never" : Instant.ofEpochMilli(lastEviction).toString())));

        add(new H2("Workspace Cleanup"));
        add(new Paragraph("Workspace root: " + workspaceCleanupService.getWorkspaceRoot()));
        add(new Paragraph("Deleted directories: " + workspaceCleanupService.getDeletedDirectories()));
        add(new Paragraph("Deleted bytes: " + workspaceCleanupService.getDeletedBytes()));
        long lastCleanup = workspaceCleanupService.getLastCleanupEpochMs();
        add(new Paragraph("Last cleanup: " + (lastCleanup == 0 ? "never" : Instant.ofEpochMilli(lastCleanup).toString())));

        add(new Button("Refresh", e -> render()));
        add(new Button("Run Cleanup Now", e -> {
            workspaceCleanupService.cleanup(true);
            render();
        }));
    }
}
