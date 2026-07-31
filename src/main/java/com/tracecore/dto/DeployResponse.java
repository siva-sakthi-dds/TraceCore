package com.tracecore.dto;

import com.tracecore.model.Deploy;

import java.time.Instant;
import java.util.UUID;

public record DeployResponse(
        UUID id,
        String targetName,
        String status,
        String traceId,
        Instant startedAt,
        Instant completedAt
) {
    public static DeployResponse from(Deploy deploy) {
        return new DeployResponse(
                deploy.getId(),
                deploy.getTargetName(),
                deploy.getStatus().name(),
                deploy.getTraceId(),
                deploy.getStartedAt(),
                deploy.getCompletedAt()
        );
    }
}
