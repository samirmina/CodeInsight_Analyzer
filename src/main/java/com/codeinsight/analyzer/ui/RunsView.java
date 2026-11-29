package com.codeinsight.analyzer.ui;

import com.codeinsight.analyzer.service.analysis.AnalysisRunRegistry;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;

@Route(value = "runs", layout = MainLayout.class)
@PageTitle("Runs | CodeInsight Analyzer")
public class RunsView extends VerticalLayout {

    private static final long serialVersionUID = 1L;

    private final transient AnalysisRunRegistry registry;
    private final Grid<AnalysisRunRegistry.RunStatus> grid = new Grid<>(AnalysisRunRegistry.RunStatus.class, false);

    public RunsView(AnalysisRunRegistry registry) {
        this.registry = registry;
        setSizeFull();
        add(new H2("Analysis Runs"));

        grid.addColumn(AnalysisRunRegistry.RunStatus::id).setHeader("Run ID").setAutoWidth(true).setFlexGrow(1);
        grid.addColumn(AnalysisRunRegistry.RunStatus::state).setHeader("State").setAutoWidth(true);
        grid.addColumn(AnalysisRunRegistry.RunStatus::progress).setHeader("Progress").setAutoWidth(true);
        grid.addColumn(AnalysisRunRegistry.RunStatus::message).setHeader("Message").setAutoWidth(true).setFlexGrow(1);
        grid.addColumn(s -> s.updatedAt() == null ? "" : s.updatedAt().toString()).setHeader("Updated").setAutoWidth(true);
        grid.addItemClickListener(e -> UI.getCurrent().navigate(RunDetailView.class, e.getItem().id()));
        grid.setSizeFull();

        Button refresh = new Button("Refresh", e -> refresh());
        add(new HorizontalLayout(refresh), grid);
        expand(grid);
        refresh();
    }

    private void refresh() {
        grid.setItems(registry.list());
    }
}
