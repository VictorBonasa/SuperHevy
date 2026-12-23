CREATE TABLE training_snapshots (
    user_id VARCHAR(200) PRIMARY KEY,
    snapshot_json TEXT NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    version BIGINT NOT NULL DEFAULT 0
);
