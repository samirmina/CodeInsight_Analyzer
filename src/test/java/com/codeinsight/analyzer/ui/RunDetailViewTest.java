package com.codeinsight.analyzer.ui;

import com.codeinsight.analyzer.domain.AnalysisReport;
import com.codeinsight.analyzer.domain.AnalysisSummary;
import com.codeinsight.analyzer.domain.FindingCategory;
import com.codeinsight.analyzer.domain.QualityFinding;
import com.codeinsight.analyzer.domain.Severity;
import com.codeinsight.analyzer.service.analysis.AnalysisRunRegistry;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.mvysny.kaributesting.v10.MockVaadin;
import com.github.mvysny.kaributesting.v10.Routes;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.Anchor;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.router.BeforeEvent;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static com.github.mvysny.kaributesting.v10.LocatorJ._find;
import static com.github.mvysny.kaributesting.v10.LocatorJ._get;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class RunDetailViewTest {
    @BeforeEach void setup() { MockVaadin.setup(new Routes()); }
    @AfterEach void tearDown() { MockVaadin.tearDown(); }

    @Test
    void rendersNotFound() {
        AnalysisRunRegistry registry = TestRunRegistryFactory.inMemory();
        RunDetailView view = new RunDetailView(registry);
        UI.getCurrent().add(view);
        view.setParameter(mock(BeforeEvent.class), "missing");
        assertThat(_find(view, Button.class, spec -> spec.withText("Refresh"))).isNotEmpty();
    }

    @Test
    void rendersReportForKnownRun() {
        AnalysisRunRegistry registry = TestRunRegistryFactory.inMemory();
        String id = registry.create();
        registry.complete(id, report(id));

        RunDetailView view = new RunDetailView(registry, new ObjectMapper().findAndRegisterModules());
        UI.getCurrent().add(view);
        view.setParameter(mock(BeforeEvent.class), id);

        assertThat(_get(view, Grid.class).getColumns()).isNotEmpty();
        assertThat(_find(view, Button.class, spec -> spec.withText("Refresh"))).isNotEmpty();
        assertThat(_find(view, Paragraph.class, spec -> spec.withPredicate(p -> p.getText().contains("Parse errors: 2")))).isNotEmpty();
        assertThat(_find(view, Paragraph.class, spec -> spec.withPredicate(p -> p.getText().contains("Severity counts:")))).isNotEmpty();
        assertThat(_find(view, Paragraph.class, spec -> spec.withPredicate(p -> p.getText().contains("Top files by findings:")))).isNotEmpty();
        Anchor json = _get(view, Anchor.class, spec -> spec.withText("Download JSON report"));
        Anchor csv = _get(view, Anchor.class, spec -> spec.withText("Download CSV report"));
        Anchor md = _get(view, Anchor.class, spec -> spec.withText("Download Markdown report"));
        assertThat(json.getHref()).isNotBlank();
        assertThat(csv.getHref()).isNotBlank();
        assertThat(md.getHref()).isNotBlank();
        assertThat(json.getElement().getAttribute("download")).isNotNull();
        assertThat(csv.getElement().getAttribute("download")).isNotNull();
        assertThat(md.getElement().getAttribute("download")).isNotNull();
    }

    private AnalysisReport report(String id) {
        QualityFinding finding = new QualityFinding(
                "R1", "RuleA", Severity.MAJOR, FindingCategory.CODE_SMELL,
                "msg", "desc", "src/Main.java", 10, 12, "Main", "fix");
        AnalysisSummary summary = new AnalysisSummary(1, 10, 1, 2, Map.of("Java", 1), 0, 1, 0, 1,
                5, 2, 1, 1, 0, 2);
        Instant now = Instant.now();
        return new AnalysisReport(id, "https://github.com/a/b", "main", "abc123",
                now, now, 123L, summary, List.of(), List.of(finding), Map.of("Java", 90), 90, "FAIL", List.of("note"));
    }
}
