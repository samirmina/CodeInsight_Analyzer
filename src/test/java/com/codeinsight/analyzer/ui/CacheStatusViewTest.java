package com.codeinsight.analyzer.ui;

import com.codeinsight.analyzer.service.analysis.WorkspaceCleanupService;
import com.codeinsight.analyzer.service.cache.RepoCacheService;
import com.github.mvysny.kaributesting.v10.MockVaadin;
import com.github.mvysny.kaributesting.v10.Routes;
import com.vaadin.flow.component.UI;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import static com.github.mvysny.kaributesting.v10.LocatorJ._get;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

class CacheStatusViewTest {

    @BeforeEach
    void setup() {
        MockVaadin.setup(new Routes());
    }

    @AfterEach
    void tearDown() {
        MockVaadin.tearDown();
    }

    @Test
    void rendersCacheStatusView() {
        RepoCacheService cache = Mockito.mock(RepoCacheService.class);
        WorkspaceCleanupService cleanup = Mockito.mock(WorkspaceCleanupService.class);
        when(cache.getTotalSizeBytes()).thenReturn(100L);
        when(cache.getMaxBytes()).thenReturn(1000L);
        when(cache.getEntryCount()).thenReturn(2L);
        when(cache.getHighWatermarkPercent()).thenReturn(80);
        when(cache.getEvictLowWatermarkPercent()).thenReturn(70);
        when(cache.getEvictionCount()).thenReturn(1L);
        when(cache.getLastEvictedBytes()).thenReturn(50L);
        when(cache.getLastEvictionEpochMs()).thenReturn(0L);
        when(cleanup.getWorkspaceRoot()).thenReturn(java.nio.file.Path.of("/tmp/codeinsight"));
        when(cleanup.getDeletedDirectories()).thenReturn(0L);
        when(cleanup.getDeletedBytes()).thenReturn(0L);
        when(cleanup.getLastCleanupEpochMs()).thenReturn(0L);

        CacheStatusView view = new CacheStatusView(cache, cleanup);
        UI.getCurrent().add(view);
        assertThat(_get(view, CacheStatusView.class)).isNotNull();
    }
}
