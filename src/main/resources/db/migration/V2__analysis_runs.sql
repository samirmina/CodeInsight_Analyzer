CREATE TABLE analysis_run (
    id VARCHAR(64) PRIMARY KEY,
    state VARCHAR(32) NOT NULL,
    progress INTEGER NOT NULL,
    message TEXT,
    repository_url VARCHAR(1024),
    requested_ref VARCHAR(255),
    resolved_commit VARCHAR(128),
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    duration_ms BIGINT,
    quality_gate_status VARCHAR(32),
    overall_confidence INTEGER,
    total_files INTEGER,
    critical_issues INTEGER,
    major_issues INTEGER,
    minor_issues INTEGER,
    report_json TEXT
);

CREATE INDEX idx_analysis_run_updated_at ON analysis_run(updated_at DESC);
CREATE INDEX idx_analysis_run_state ON analysis_run(state);
