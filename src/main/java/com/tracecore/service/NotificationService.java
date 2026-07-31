package com.tracecore.service;

import com.tracecore.model.AuditLog;
import com.tracecore.repository.AuditLogRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/**
 * Owns audit-log persistence (Section 8.7) and the simulated "notify" pipeline
 * stage — in a hackathon-scope build this is a log line standing in for a
 * real Slack/email integration (Section 3.2 explicitly excludes third-party
 * paid APIs).
 */
@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    private final AuditLogRepository auditLogRepository;

    public NotificationService(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    @Transactional
    public void recordAudit(UUID userId, String action, String detail) {
        auditLogRepository.save(new AuditLog(userId, action, detail));
    }

    @Transactional(readOnly = true)
    public List<AuditLog> listAuditLogs() {
        return auditLogRepository.findAllByOrderByCreatedAtDesc();
    }

    public void notifyDeployOutcome(UUID deployId, String targetName, boolean success) {
        if (success) {
            log.info("Deploy {} to {} completed successfully — notification sent", deployId, targetName);
        } else {
            log.warn("Deploy {} to {} failed — incident notification sent", deployId, targetName);
        }
    }
}
