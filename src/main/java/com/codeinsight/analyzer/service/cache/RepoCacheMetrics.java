package com.codeinsight.analyzer.service.cache;

import org.springframework.stereotype.Component;

@Component
public class RepoCacheMetrics {
    private final RepoCacheService repoCacheService;

    public RepoCacheMetrics(RepoCacheService repoCacheService) {
        this.repoCacheService = repoCacheService;
    }

    public long totalSizeBytes() {
        return repoCacheService.getTotalSizeBytes();
    }

    public long maxBytes() {
        return repoCacheService.getMaxBytes();
    }

    public long entryCount() {
        return repoCacheService.getEntryCount();
    }

    public int highWatermarkPercent() {
        return repoCacheService.getHighWatermarkPercent();
    }

    public int evictLowWatermarkPercent() {
        return repoCacheService.getEvictLowWatermarkPercent();
    }

    public long evictionCount() {
        return repoCacheService.getEvictionCount();
    }

    public long lastEvictionEpochMs() {
        return repoCacheService.getLastEvictionEpochMs();
    }

    public long lastEvictedBytes() {
        return repoCacheService.getLastEvictedBytes();
    }
}
