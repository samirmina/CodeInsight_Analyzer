package com.codeinsight.analyzer.ui;

import com.codeinsight.analyzer.service.analysis.AnalysisRunRegistry;
import com.github.mvysny.kaributesting.v10.MockVaadin;
import com.github.mvysny.kaributesting.v10.Routes;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.grid.Grid;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static com.github.mvysny.kaributesting.v10.LocatorJ._get;
import static org.assertj.core.api.Assertions.assertThat;

class RunsViewTest {
    @BeforeEach void setup() { MockVaadin.setup(new Routes()); }
    @AfterEach void tearDown() { MockVaadin.tearDown(); }

    @Test
    void rendersGrid() {
        RunsView view = new RunsView(TestRunRegistryFactory.inMemory());
        UI.getCurrent().add(view);
        _get(view, RunsView.class);
        Grid<?> grid = _get(view, Grid.class);
        assertThat(grid).isNotNull();
    }
}
