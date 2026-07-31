package com.tracecore.model;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

/**
 * A single run of the simulated deploy pipeline (Section 1.1 five stages).
 */
@Entity
@Table(name = "deploys")
public class Deploy {

    public enum Status {
        PENDING, SUCCESS, FAILED
    }

    @Id
    @GeneratedValue
    private UUID id;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "target_name", nullable = false)
    private String targetName;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Status status;

    @Column(name = "trace_id")
    private String traceId;

    @Column(name = "started_at", nullable = false)
    private Instant startedAt;

    @Column(name = "completed_at")
    private Instant completedAt;

    protected Deploy() {
        // JPA
    }

    public Deploy(UUID userId, String targetName, String traceId) {
        this.userId = userId;
        this.targetName = targetName;
        this.traceId = traceId;
        this.status = Status.PENDING;
        this.startedAt = Instant.now();
    }

    public void markSuccess() {
        this.status = Status.SUCCESS;
        this.completedAt = Instant.now();
    }

    public void markFailed() {
        this.status = Status.FAILED;
        this.completedAt = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public UUID getUserId() {
        return userId;
    }

    public String getTargetName() {
        return targetName;
    }

    public Status getStatus() {
        return status;
    }

    public String getTraceId() {
        return traceId;
    }

    public Instant getStartedAt() {
        return startedAt;
    }

    public Instant getCompletedAt() {
        return completedAt;
    }
}
