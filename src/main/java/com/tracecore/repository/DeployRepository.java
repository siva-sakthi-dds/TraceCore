package com.tracecore.repository;

import com.tracecore.model.Deploy;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface DeployRepository extends JpaRepository<Deploy, UUID> {

    List<Deploy> findAllByOrderByStartedAtDesc();

    List<Deploy> findByUserIdOrderByStartedAtDesc(UUID userId);

    Optional<Deploy> findByTraceId(String traceId);
}
