package com.tracecore.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * Business-rule validation of {@code targetName} against the allow-list
 * (staging / production-sim / canary-sim) happens in the service layer per
 * Section 4.5 — it depends on data this DTO alone doesn't carry.
 */
public record DeployRequest(
        @NotBlank(message = "targetName is required") String targetName,
        boolean simulateFailure
) {
}
