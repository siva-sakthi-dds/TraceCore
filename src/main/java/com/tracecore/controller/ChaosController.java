package com.tracecore.controller;

import com.tracecore.dto.DeployResponse;
import com.tracecore.model.Deploy;
import com.tracecore.repository.UserRepository;
import com.tracecore.service.DeployPipelineService;
import com.tracecore.service.NotificationService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/**
 * The presenter's reliable, repeatable, on-demand failure control (Section 1.1),
 * kept deliberately separate from the randomized demo traffic generator (Section 9.9).
 * ADMIN-only per Section 8.2 (chaos-toggle access).
 */
@RestController
@RequestMapping("/api/v1/chaos")
public class ChaosController {

    private final DeployPipelineService deployPipelineService;
    private final UserRepository userRepository;
    private final NotificationService notificationService;

    public ChaosController(DeployPipelineService deployPipelineService,
                            UserRepository userRepository,
                            NotificationService notificationService) {
        this.deployPipelineService = deployPipelineService;
        this.userRepository = userRepository;
        this.notificationService = notificationService;
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/break-the-build")
    public ResponseEntity<DeployResponse> breakTheBuild(@RequestParam(defaultValue = "production-sim") String targetName,
                                                          Authentication authentication) {
        UUID userId = userRepository.findByUsername(authentication.getName())
                .orElseThrow().getId();

        notificationService.recordAudit(userId, "CHAOS_TOGGLED", "target=" + targetName);

        Deploy deploy = deployPipelineService.triggerDeploy(userId, targetName, true);
        return ResponseEntity.ok(DeployResponse.from(deploy));
    }
}
