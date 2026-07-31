package com.tracecore.controller;

import com.tracecore.dto.AuditLogResponse;
import com.tracecore.dto.CreateUserRequest;
import com.tracecore.dto.UserResponse;
import com.tracecore.model.Role;
import com.tracecore.repository.UserRepository;
import com.tracecore.service.AuthService;
import com.tracecore.service.DeployPipelineService;
import com.tracecore.service.NotificationService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final AuthService authService;
    private final NotificationService notificationService;
    private final DeployPipelineService deployPipelineService;
    private final UserRepository userRepository;

    public AdminController(AuthService authService,
                            NotificationService notificationService,
                            DeployPipelineService deployPipelineService,
                            UserRepository userRepository) {
        this.authService = authService;
        this.notificationService = notificationService;
        this.deployPipelineService = deployPipelineService;
        this.userRepository = userRepository;
    }

    @GetMapping("/users")
    public ResponseEntity<List<UserResponse>> listUsers() {
        return ResponseEntity.ok(authService.listUsers().stream().map(UserResponse::from).toList());
    }

    @PostMapping("/users")
    public ResponseEntity<UserResponse> createUser(@Valid @RequestBody CreateUserRequest request,
                                                    Authentication authentication) {
        UUID adminId = userRepository.findByUsername(authentication.getName()).orElseThrow().getId();
        return ResponseEntity.ok(UserResponse.from(authService.createUser(request, adminId)));
    }

    @PatchMapping("/users/{id}/role")
    public ResponseEntity<UserResponse> changeRole(@PathVariable UUID id,
                                                    @RequestParam String role,
                                                    Authentication authentication) {
        UUID adminId = userRepository.findByUsername(authentication.getName()).orElseThrow().getId();
        return ResponseEntity.ok(UserResponse.from(
                authService.changeUserRole(id, Role.valueOf(role.toUpperCase()), adminId)));
    }

    @GetMapping("/audit-logs")
    public ResponseEntity<List<AuditLogResponse>> auditLogs() {
        return ResponseEntity.ok(notificationService.listAuditLogs().stream().map(AuditLogResponse::from).toList());
    }

    @PostMapping("/reset-demo-state")
    public ResponseEntity<Void> resetDemoState(Authentication authentication) {
        UUID adminId = userRepository.findByUsername(authentication.getName()).orElseThrow().getId();
        deployPipelineService.resetDemoState();
        notificationService.recordAudit(adminId, "DEMO_STATE_RESET", null);
        return ResponseEntity.noContent().build();
    }
}
