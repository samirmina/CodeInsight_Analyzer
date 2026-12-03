package com.codeinsight.analyzer.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "analysis_run")
public class AnalysisRunEntity {

    @Id
    @Column(length = 64)
    private String id;

    @Column(nullable = false, length = 32)
    private String state;

    @Column(nullable = false)
    private int progress;

    @Column(columnDefinition = "text")
    private String message;

    @Column(name = "repository_url", length = 1024)
    private String repositoryUrl;

    @Column(name = "requested_ref", length = 255)
    private String requestedRef;

    @Column(name = "resolved_commit", length = 128)
    private String resolvedCommit;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Column(name = "duration_ms")
    private Long durationMs;

    @Column(name = "quality_gate_status", length = 32)
    private String qualityGateStatus;

    @Column(name = "overall_confidence")
    private Integer overallConfidence;

    @Column(name = "total_files")
    private Integer totalFiles;

    @Column(name = "critical_issues")
    private Integer criticalIssues;

    @Column(name = "major_issues")
    private Integer majorIssues;

    @Column(name = "minor_issues")
    private Integer minorIssues;

    @Lob
    @Column(name = "report_json", columnDefinition = "text")
    @org.hibernate.annotations.JdbcTypeCode(java.sql.Types.LONGVARCHAR)
    private String reportJson;

    protected AnalysisRunEntity() {
    }

    public AnalysisRunEntity(String id, String state, int progress, String message, Instant createdAt, Instant updatedAt) {
        this.id = id;
        this.state = state;
        this.progress = progress;
        this.message = message;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public String getId() { return id; }
    public String getState() { return state; }
    public void setState(String state) { this.state = state; }
    public int getProgress() { return progress; }
    public void setProgress(int progress) { this.progress = progress; }
    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
    public String getRepositoryUrl() { return repositoryUrl; }
    public void setRepositoryUrl(String repositoryUrl) { this.repositoryUrl = repositoryUrl; }
    public String getRequestedRef() { return requestedRef; }
    public void setRequestedRef(String requestedRef) { this.requestedRef = requestedRef; }
    public String getResolvedCommit() { return resolvedCommit; }
    public void setResolvedCommit(String resolvedCommit) { this.resolvedCommit = resolvedCommit; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
    public Long getDurationMs() { return durationMs; }
    public void setDurationMs(Long durationMs) { this.durationMs = durationMs; }
    public String getQualityGateStatus() { return qualityGateStatus; }
    public void setQualityGateStatus(String qualityGateStatus) { this.qualityGateStatus = qualityGateStatus; }
    public Integer getOverallConfidence() { return overallConfidence; }
    public void setOverallConfidence(Integer overallConfidence) { this.overallConfidence = overallConfidence; }
    public Integer getTotalFiles() { return totalFiles; }
    public void setTotalFiles(Integer totalFiles) { this.totalFiles = totalFiles; }
    public Integer getCriticalIssues() { return criticalIssues; }
    public void setCriticalIssues(Integer criticalIssues) { this.criticalIssues = criticalIssues; }
    public Integer getMajorIssues() { return majorIssues; }
    public void setMajorIssues(Integer majorIssues) { this.majorIssues = majorIssues; }
    public Integer getMinorIssues() { return minorIssues; }
    public void setMinorIssues(Integer minorIssues) { this.minorIssues = minorIssues; }
    public String getReportJson() { return reportJson; }
    public void setReportJson(String reportJson) { this.reportJson = reportJson; }
}
