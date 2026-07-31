package com.tracecore.model;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

/**
 * An incident created when a deploy fails or the chaos control is triggered.
 * Moves through a locked state machine: DETECTED -> DIAGNOSING -> RESOLVED -> VERIFIED -> RECOVERED.
 */
@Entity
@Table(name = "incidents")
public class Incident {

    public enum Status {
        DETECTED, DIAGNOSING, RESOLVED, VERIFIED, RECOVERED
    }

    @Id
    @GeneratedValue
    private UUID id;

    @Column(name = "deploy_id", nullable = false)
    private UUID deployId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Status status;

    @Column(name = "root_cause_note", columnDefinition = "TEXT")
    private String rootCauseNote;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected Incident() {
        // JPA
    }

    public Incident(UUID deployId) {
        this.deployId = deployId;
        this.status = Status.DETECTED;
    }

    @PrePersist
    void onCreate() {
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    /**
     * Guards legal state transitions so the Incident Board can never be pushed
     * into an invalid state from the UI (Section 9.8).
     */
    public void transitionTo(Status next) {
        boolean legal = switch (this.status) {
            case DETECTED -> next == Status.DIAGNOSING;
            case DIAGNOSING -> next == Status.RESOLVED;
            case RESOLVED -> next == Status.VERIFIED;
            case VERIFIED -> next == Status.RECOVERED;
            case RECOVERED -> false;
        };
        if (!legal) {
            throw new IllegalStateException(
                    "Cannot transition incident from " + this.status + " to " + next);
        }
        this.status = next;
        this.updatedAt = Instant.now();
    }

    public void attachRootCauseNote(String note) {
        this.rootCauseNote = note;
        this.updatedAt = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public UUID getDeployId() {
        return deployId;
    }

    public Status getStatus() {
        return status;
    }

    public String getRootCauseNote() {
        return rootCauseNote;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
