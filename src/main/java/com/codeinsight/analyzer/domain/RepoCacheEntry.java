package com.codeinsight.analyzer.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "repo_cache_entry")
public class RepoCacheEntry {

    @Id
    private UUID id;

    @Column(name = "repository_url", nullable = false, length = 1024)
    private String repositoryUrl;

    @Column(name = "requested_ref", length = 255)
    private String requestedRef;

    @Column(name = "resolved_commit", length = 128)
    private String resolvedCommit;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "last_accessed_at", nullable = false)
    private Instant lastAccessedAt;

    @Column(name = "size_bytes", nullable = false)
    private long sizeBytes;

    @jakarta.persistence.Lob
    @Column(name = "archive_blob", nullable = false)
    @org.hibernate.annotations.JdbcTypeCode(java.sql.Types.BINARY)
    private byte[] archiveBlob;

    @Column(name = "status", nullable = false, length = 32)
    private String status;

    protected RepoCacheEntry() {
    }

    public RepoCacheEntry(UUID id, String repositoryUrl, String requestedRef, String resolvedCommit,
                          Instant createdAt, Instant lastAccessedAt, long sizeBytes, byte[] archiveBlob, String status) {
        this.id = id;
        this.repositoryUrl = repositoryUrl;
        this.requestedRef = requestedRef;
        this.resolvedCommit = resolvedCommit;
        this.createdAt = createdAt;
        this.lastAccessedAt = lastAccessedAt;
        this.sizeBytes = sizeBytes;
        this.archiveBlob = archiveBlob == null ? null : archiveBlob.clone();
        this.status = status;
    }

    public UUID getId() { return id; }
    public String getRepositoryUrl() { return repositoryUrl; }
    public String getRequestedRef() { return requestedRef; }
    public String getResolvedCommit() { return resolvedCommit; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getLastAccessedAt() { return lastAccessedAt; }
    public void setLastAccessedAt(Instant lastAccessedAt) { this.lastAccessedAt = lastAccessedAt; }
    public long getSizeBytes() { return sizeBytes; }
    public byte[] getArchiveBlob() { return archiveBlob == null ? null : archiveBlob.clone(); }
    public void setArchiveBlob(byte[] archiveBlob) { this.archiveBlob = archiveBlob == null ? null : archiveBlob.clone(); }
    public String getStatus() { return status; }
}
