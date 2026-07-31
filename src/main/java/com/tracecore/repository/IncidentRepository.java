package com.tracecore.repository;

import com.tracecore.model.Incident;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface IncidentRepository extends JpaRepository<Incident, UUID> {

    List<Incident> findAllByOrderByCreatedAtDesc();

    Optional<Incident> findByDeployId(UUID deployId);

    long countByStatusNot(Incident.Status status);
}
