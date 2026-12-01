package com.codeinsight.analyzer.service.cache;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class RepoCacheMetricsTest {
    @Test
    void delegatesToRepoCacheService() {
        RepoCacheService service = mock(RepoCacheService.class);
        when(service.getTotalSizeBytes()).thenReturn(100L);
        when(service.getMaxBytes()).thenReturn(1000L);
        when(service.getEntryCount()).thenReturn(5L);
        when(service.getHighWatermarkPercent()).thenReturn(80);
        when(service.getEvictLowWatermarkPercent()).thenReturn(70);
        when(service.getEvictionCount()).thenReturn(2L);
        when(service.getLastEvictionEpochMs()).thenReturn(1234L);
        when(service.getLastEvictedBytes()).thenReturn(55L);

        RepoCacheMetrics m = new RepoCacheMetrics(service);
        assertThat(m.totalSizeBytes()).isEqualTo(100L);
        assertThat(m.maxBytes()).isEqualTo(1000L);
        assertThat(m.entryCount()).isEqualTo(5L);
        assertThat(m.highWatermarkPercent()).isEqualTo(80);
        assertThat(m.evictLowWatermarkPercent()).isEqualTo(70);
        assertThat(m.evictionCount()).isEqualTo(2L);
        assertThat(m.lastEvictionEpochMs()).isEqualTo(1234L);
        assertThat(m.lastEvictedBytes()).isEqualTo(55L);
    }
}
