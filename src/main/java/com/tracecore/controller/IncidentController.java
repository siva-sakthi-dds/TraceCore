package com.tracecore.controller;

import com.tracecore.dto.IncidentResponse;
import com.tracecore.dto.IncidentTransitionRequest;
import com.tracecore.model.Incident;
import com.tracecore.service.IncidentService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/incidents")
public class IncidentController {

    private final IncidentService incidentService;

    public IncidentController(IncidentService incidentService) {
        this.incidentService = incidentService;
    }

    @PreAuthorize("hasAnyRole('ENGINEER', 'ADMIN')")
    @GetMapping
    public ResponseEntity<List<IncidentResponse>> listAll() {
        List<IncidentResponse> responses = incidentService.listAll().stream()
                .map(IncidentResponse::from)
                .toList();
        return ResponseEntity.ok(responses);
    }

    @PreAuthorize("hasAnyRole('ENGINEER', 'ADMIN')")
    @GetMapping("/{id}")
    public ResponseEntity<IncidentResponse> getById(@PathVariable UUID id) {
        return ResponseEntity.ok(IncidentResponse.from(incidentService.getById(id)));
    }

    // Advancing incident state is an ADMIN-only action (Section 8.2, Section 9.8).
    @PreAuthorize("hasRole('ADMIN')")
    @PatchMapping("/{id}/transition")
    public ResponseEntity<IncidentResponse> transition(@PathVariable UUID id,
                                                         @Valid @RequestBody IncidentTransitionRequest request) {
        Incident.Status targetStatus = Incident.Status.valueOf(request.targetStatus().toUpperCase());
        Incident updated = incidentService.transition(id, targetStatus, request.rootCauseNote());
        return ResponseEntity.ok(IncidentResponse.from(updated));
    }
}
