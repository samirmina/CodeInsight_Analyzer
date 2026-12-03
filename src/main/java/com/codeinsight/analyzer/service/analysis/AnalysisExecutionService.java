package com.codeinsight.analyzer.service.analysis;

import com.codeinsight.analyzer.domain.AnalysisRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.task.TaskExecutor;
import org.springframework.stereotype.Service;

@Service
public class AnalysisExecutionService {
    private static final Logger log = LoggerFactory.getLogger(AnalysisExecutionService.class);
    private final AnalysisService analysisService;
    private final AnalysisRunRegistry registry;
    private final TaskExecutor taskExecutor;

    public AnalysisExecutionService(AnalysisService analysisService, AnalysisRunRegistry registry, TaskExecutor taskExecutor) {
        this.analysisService = analysisService;
        this.registry = registry;
        this.taskExecutor = taskExecutor;
    }

    public String start(AnalysisRequest request) {
        String id = registry.create();
        taskExecutor.execute(() -> execute(id, request));
        return id;
    }

    private void execute(String id, AnalysisRequest request) {
        try {
            registry.update(id, "RUNNING", 5, "Starting analysis...");
            var report = analysisService.analyze(request, (progress, message) -> registry.update(id, "RUNNING", progress, message));
            registry.complete(id, report);
        } catch (Exception e) {
            log.error("Analysis failed for run {}", id, e);
            registry.fail(id, e.getMessage() == null ? "Analysis failed" : e.getMessage());
        }
    }
}
