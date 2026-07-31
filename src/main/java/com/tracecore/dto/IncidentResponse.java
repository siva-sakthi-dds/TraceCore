package com.tracecore.dto;

import com.tracecore.model.Incident;

import java.time.Instant;
import java.util.UUID;

public record IncidentResponse(
        UUID id,
        UUID deployId,
        String status,
        String rootCauseNote,
        Instant createdAt,
        Instant updatedAt
) {
    public static IncidentResponse from(Incident incident) {
        return new IncidentResponse(
                incident.getId(),
                incident.getDeployId(),
                incident.getStatus().name(),
                incident.getRootCauseNote(),
                incident.getCreatedAt(),
                incident.getUpdatedAt()
        );
    }
}
