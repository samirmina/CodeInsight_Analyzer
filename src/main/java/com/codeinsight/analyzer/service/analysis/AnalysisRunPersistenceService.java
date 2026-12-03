package com.codeinsight.analyzer.service.analysis;

import com.codeinsight.analyzer.domain.AnalysisReport;
import com.codeinsight.analyzer.domain.AnalysisRunEntity;
import com.codeinsight.analyzer.repository.AnalysisRunRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;

@Service
public class AnalysisRunPersistenceService {
    private static final Logger log = LoggerFactory.getLogger(AnalysisRunPersistenceService.class);

    private final AnalysisRunRepository repository;
    private final ObjectMapper objectMapper;
    private final int maxRuns;
    private final int retentionDays;
    private final int maxReportChars;

    public AnalysisRunPersistenceService(AnalysisRunRepository repository, ObjectMapper objectMapper,
                                         @Value("${codeinsight.analysis.max-runs:200}") int maxRuns,
                                         @Value("${codeinsight.analysis.retention-days:30}") int retentionDays,
                                         @Value("${codeinsight.analysis.max-report-chars:2000000}") int maxReportChars) {
        this.repository = repository;
        this.objectMapper = objectMapper;
        this.maxRuns = Math.max(1, maxRuns);
        this.retentionDays = Math.max(1, retentionDays);
        this.maxReportChars = Math.max(1, maxReportChars);
    }

    @Transactional
    public AnalysisRunEntity create(String id) {
        Instant now = Instant.now();
        AnalysisRunEntity entity = new AnalysisRunEntity(id, "QUEUED", 0, "Queued", now, now);
        repository.save(entity);
        enforceRetention();
        return entity;
    }

    @Transactional
    public void update(String id, String state, int progress, String message) {
        repository.findById(id).ifPresent(entity -> {
            entity.setState(state);
            entity.setProgress(progress);
            entity.setMessage(truncate(message, 4000));
            entity.setUpdatedAt(Instant.now());
            repository.save(entity);
        });
    }

    @Transactional
    public void complete(String id, AnalysisReport report) {
        repository.findById(id).ifPresent(entity -> {
            Instant now = Instant.now();
            entity.setState("COMPLETED");
            entity.setProgress(100);
            entity.setMessage("Completed");
            entity.setUpdatedAt(now);
            entity.setRepositoryUrl(report.repositoryUrl());
            entity.setRequestedRef(report.requestedRef());
            entity.setResolvedCommit(report.resolvedCommit());
            entity.setDurationMs(report.durationMs());
            entity.setQualityGateStatus(report.qualityGateStatus());
            entity.setOverallConfidence(report.overallConfidence());
            entity.setTotalFiles(report.summary().totalFiles());
            entity.setCriticalIssues(report.summary().criticalIssues());
            entity.setMajorIssues(report.summary().majorIssues());
            entity.setMinorIssues(report.summary().minorIssues());
            entity.setReportJson(serializeReport(report));
            repository.save(entity);
            enforceRetention();
        });
    }

    @Transactional
    public void fail(String id, String message) {
        repository.findById(id).ifPresent(entity -> {
            entity.setState("FAILED");
            entity.setProgress(100);
            entity.setMessage(truncate(message, 4000));
            entity.setUpdatedAt(Instant.now());
            repository.save(entity);
            enforceRetention();
        });
    }

    @Transactional(readOnly = true)
    public Optional<AnalysisRunRegistry.RunStatus> get(String id) {
        return repository.findById(id).map(this::toStatus);
    }

    @Transactional(readOnly = true)
    public List<AnalysisRunRegistry.RunStatus> list() {
        return repository.findAllByOrderByUpdatedAtDesc(PageRequest.of(0, maxRuns)).stream()
                .map(this::toStatus)
                .toList();
    }

    @Transactional
    public void enforceRetention() {
        Instant cutoff = Instant.now().minus(retentionDays, ChronoUnit.DAYS);
        List<String> oldIds = repository.findIdsOlderThan(cutoff, PageRequest.of(0, 500));
        if (!oldIds.isEmpty()) {
            repository.deleteAllByIdInBatch(oldIds);
            log.info("Evicted {} analysis runs older than {} days", oldIds.size(), retentionDays);
        }
        long count = repository.count();
        if (count > maxRuns) {
            int excess = (int) Math.min(500, count - maxRuns);
            List<AnalysisRunEntity> oldest = repository.findAllByOrderByUpdatedAtDesc(PageRequest.of(0, (int) Math.min(count, 5000)));
            List<String> toDelete = oldest.stream()
                    .sorted((a, b) -> a.getUpdatedAt().compareTo(b.getUpdatedAt()))
                    .limit(excess)
                    .map(AnalysisRunEntity::getId)
                    .toList();
            if (!toDelete.isEmpty()) {
                repository.deleteAllByIdInBatch(toDelete);
                log.info("Evicted {} analysis runs above max-runs {}", toDelete.size(), maxRuns);
            }
        }
    }

    private AnalysisRunRegistry.RunStatus toStatus(AnalysisRunEntity entity) {
        AnalysisReport report = deserializeReport(entity.getReportJson());
        return new AnalysisRunRegistry.RunStatus(entity.getId(), entity.getState(), entity.getProgress(),
                entity.getMessage(), entity.getUpdatedAt(), report);
    }

    private String serializeReport(AnalysisReport report) {
        try {
            String json = objectMapper.writeValueAsString(report);
            if (json.length() > maxReportChars) {
                log.warn("Analysis report {} exceeded max-report-chars {}, storing without report payload", report.id(), maxReportChars);
                return null;
            }
            return json;
        } catch (JsonProcessingException e) {
            log.warn("Failed to serialize analysis report {}", report.id(), e);
            return null;
        }
    }

    private AnalysisReport deserializeReport(String json) {
        if (json == null || json.isBlank()) return null;
        try {
            return objectMapper.readValue(json, AnalysisReport.class);
        } catch (Exception e) {
            log.warn("Failed to deserialize analysis report payload", e);
            return null;
        }
    }

    private static String truncate(String value, int max) {
        if (value == null) return null;
        return value.length() <= max ? value : value.substring(0, max);
    }
}
