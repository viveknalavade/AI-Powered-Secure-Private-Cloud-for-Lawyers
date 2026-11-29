package com.securelawyercloud.entity;

import com.securelawyercloud.util.PrefixedId;
import jakarta.persistence.*;
import java.time.Instant;

@MappedSuperclass
public abstract class BaseEntity {
    @Id
    @PrefixedId
    @Column(name = "id", length = 12, nullable = false, updatable = false)
    private String id;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Version
    @Column(nullable = false)
    private long version;

    @PrePersist
    protected void initializeTimestamps() {
        createdAt = updatedAt = Instant.now();
    }

    @PreUpdate
    protected void updateTimestamp() { updatedAt = Instant.now(); }

    public String getId() { return id; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public long getVersion() { return version; }
}
