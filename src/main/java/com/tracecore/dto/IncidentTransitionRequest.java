package com.tracecore.dto;

import jakarta.validation.constraints.NotBlank;

public record IncidentTransitionRequest(
        @NotBlank(message = "targetStatus is required") String targetStatus,
        String rootCauseNote
) {
}
