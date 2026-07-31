package com.tracecore.controller;

import com.tracecore.config.RateLimitConfig;
import com.tracecore.dto.DeployRequest;
import com.tracecore.dto.DeployResponse;
import com.tracecore.exception.RateLimitExceededException;
import com.tracecore.model.Deploy;
import com.tracecore.repository.UserRepository;
import com.tracecore.service.DeployPipelineService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/deploys")
public class DeployController {

    private final DeployPipelineService deployPipelineService;
    private final UserRepository userRepository;
    private final RateLimitConfig.DeployRateLimiter deployRateLimiter;

    public DeployController(DeployPipelineService deployPipelineService,
                             UserRepository userRepository,
                             RateLimitConfig.DeployRateLimiter deployRateLimiter) {
        this.deployPipelineService = deployPipelineService;
        this.userRepository = userRepository;
        this.deployRateLimiter = deployRateLimiter;
    }

    @PreAuthorize("hasAnyRole('ENGINEER', 'ADMIN')")
    @PostMapping
    public ResponseEntity<DeployResponse> trigger(@Valid @RequestBody DeployRequest request,
                                                   Authentication authentication) {
        if (!deployRateLimiter.tryConsume(authentication.getName())) {
            throw new RateLimitExceededException("Too many deploy triggers. Please slow down.");
        }

        UUID userId = userRepository.findByUsername(authentication.getName())
                .orElseThrow().getId();

        Deploy deploy = deployPipelineService.triggerDeploy(userId, request.targetName(), request.simulateFailure());
        return ResponseEntity.ok(DeployResponse.from(deploy));
    }

    @PreAuthorize("hasAnyRole('ENGINEER', 'ADMIN')")
    @GetMapping
    public ResponseEntity<List<DeployResponse>> listAll() {
        List<DeployResponse> responses = deployPipelineService.listAll().stream()
                .map(DeployResponse::from)
                .toList();
        return ResponseEntity.ok(responses);
    }
}
