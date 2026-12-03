package com.codeinsight.analyzer.ui;

import com.codeinsight.analyzer.service.analysis.AnalysisExecutionService;
import com.codeinsight.analyzer.service.analysis.AnalysisRunRegistry;
import com.github.mvysny.kaributesting.v10.MockVaadin;
import com.github.mvysny.kaributesting.v10.Routes;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.textfield.TextField;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import static com.github.mvysny.kaributesting.v10.LocatorJ._get;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AnalyzeViewTest {

    @BeforeEach
    void setup() {
        MockVaadin.setup(new Routes());
    }

    @AfterEach
    void tearDown() { MockVaadin.tearDown(); }

    @Test
    void rendersFormAndStartsAnalysis() {
        AnalysisExecutionService exec = Mockito.mock(AnalysisExecutionService.class);
        AnalysisRunRegistry reg = TestRunRegistryFactory.inMemory();
        when(exec.start(any())).thenReturn("run-1");
        AnalyzeView view = new AnalyzeView(exec, reg);
        UI.getCurrent().add(view);

        TextField url = _get(view, TextField.class, spec -> spec.withLabel("GitHub repository URL"));
        Button start = _get(view, Button.class, spec -> spec.withText("Start analysis"));
        url.setValue("https://github.com/octocat/Hello-World");
        com.github.mvysny.kaributesting.v10.LocatorJ._click(start);

        verify(exec).start(any());
    }
}
