package com.superhevy.connector.data;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;

@Entity
@Table(name = "training_snapshots")
public class TrainingSnapshot {
    @Id
    @Column(name = "user_id", nullable = false, updatable = false, length = 200)
    private String userId;

    @Column(name = "snapshot_json", nullable = false, columnDefinition = "text")
    private String snapshotJson;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Version
    private long version;

    protected TrainingSnapshot() {}

    public TrainingSnapshot(String userId, String snapshotJson) {
        this.userId = userId;
        this.snapshotJson = snapshotJson;
        this.updatedAt = Instant.now();
    }

    public String getUserId() { return userId; }
    public String getSnapshotJson() { return snapshotJson; }
    public Instant getUpdatedAt() { return updatedAt; }
    public long getVersion() { return version; }

    public void replaceSnapshot(String json) {
        this.snapshotJson = json;
        this.updatedAt = Instant.now();
    }
}