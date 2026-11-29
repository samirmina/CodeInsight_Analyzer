CREATE TABLE repo_cache_entry (
    id UUID PRIMARY KEY,
    repository_url VARCHAR(1024) NOT NULL,
    requested_ref VARCHAR(255),
    resolved_commit VARCHAR(128),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    last_accessed_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    size_bytes BIGINT NOT NULL,
    archive_blob BYTEA NOT NULL,
    status VARCHAR(32) NOT NULL
);

CREATE INDEX idx_repo_cache_created_at ON repo_cache_entry(created_at);
CREATE INDEX idx_repo_cache_last_accessed_at ON repo_cache_entry(last_accessed_at);
CREATE INDEX idx_repo_cache_status ON repo_cache_entry(status);
