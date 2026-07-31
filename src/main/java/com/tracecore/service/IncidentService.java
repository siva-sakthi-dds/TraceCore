package com.tracecore.service;

import com.tracecore.exception.ResourceNotFoundException;
import com.tracecore.model.Incident;
import com.tracecore.repository.IncidentRepository;
import io.micrometer.core.instrument.MeterRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

@Service
public class IncidentService {

    private static final Logger log = LoggerFactory.getLogger(IncidentService.class);

    private final IncidentRepository incidentRepository;
    private final AtomicInteger openIncidentsGauge;

    public IncidentService(IncidentRepository incidentRepository, MeterRegistry meterRegistry) {
        this.incidentRepository = incidentRepository;
        this.openIncidentsGauge = meterRegistry.gauge("tracecore_incidents_open", new AtomicInteger(0));
        refreshOpenIncidentsGauge();
    }

    @Transactional
    public Incident createIncident(UUID deployId) {
        Incident incident = new Incident(deployId);
        Incident saved = incidentRepository.save(incident);
        log.info("Incident {} created for deploy {} in state DETECTED", saved.getId(), deployId);
        refreshOpenIncidentsGauge();
        return saved;
    }

    @Transactional(readOnly = true)
    public List<Incident> listAll() {
        return incidentRepository.findAllByOrderByCreatedAtDesc();
    }

    @Transactional(readOnly = true)
    public Incident getById(UUID id) {
        return incidentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Incident not found: " + id));
    }

    @Transactional
    public Incident transition(UUID id, Incident.Status targetStatus, String rootCauseNote) {
        Incident incident = getById(id);
        incident.transitionTo(targetStatus);
        if (rootCauseNote != null && !rootCauseNote.isBlank()) {
            incident.attachRootCauseNote(rootCauseNote);
        }
        Incident saved = incidentRepository.save(incident);
        log.info("Incident {} transitioned to {}", saved.getId(), targetStatus);
        refreshOpenIncidentsGauge();
        return saved;
    }

    /** Used only by the ADMIN "Reset Demo State" control (Section 14.6 demo checklist). */
    @Transactional
    public void clearAll() {
        incidentRepository.deleteAll();
        refreshOpenIncidentsGauge();
    }

    private void refreshOpenIncidentsGauge() {
        long open = incidentRepository.countByStatusNot(Incident.Status.RECOVERED);
        openIncidentsGauge.set((int) open);
    }
}
