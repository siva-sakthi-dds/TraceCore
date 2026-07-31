package com.tracecore.service;

import com.tracecore.exception.InvalidDeployTargetException;
import com.tracecore.model.Deploy;
import com.tracecore.model.Incident;
import com.tracecore.repository.DeployRepository;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import io.opentelemetry.api.trace.Span;
import io.opentelemetry.api.trace.StatusCode;
import io.opentelemetry.api.trace.Tracer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * All business logic for the deploy pipeline orchestration lives here (Section 4.2).
 * Stages: Build -> Security Scan -> Deploy -> Health Check -> Notify.
 * Security Scan always runs even if Build "fails" (simulated), to keep the trace
 * waterfall symmetrical for the demo (Section 7.4 comment-policy example).
 */
@Service
public class DeployPipelineService {

    private static final Logger log = LoggerFactory.getLogger(DeployPipelineService.class);

    private static final Set<String> ALLOWED_TARGETS = Set.of("staging", "production-sim", "canary-sim");

    private final DeployRepository deployRepository;
    private final SecurityScanService securityScanService;
    private final HealthCheckService healthCheckService;
    private final IncidentService incidentService;
    private final NotificationService notificationService;
    private final Tracer tracer;

    private final Counter deploysSuccessCounter;
    private final Counter deploysFailedCounter;
    private final java.util.Map<String, Timer> stageDurationTimers;

    private static final List<String> STAGE_NAMES = List.of("build", "security-scan", "deploy", "health-check", "notify");

    public DeployPipelineService(DeployRepository deployRepository,
                                  SecurityScanService securityScanService,
                                  HealthCheckService healthCheckService,
                                  IncidentService incidentService,
                                  NotificationService notificationService,
                                  Tracer tracer,
                                  MeterRegistry meterRegistry) {
        this.deployRepository = deployRepository;
        this.securityScanService = securityScanService;
        this.healthCheckService = healthCheckService;
        this.incidentService = incidentService;
        this.notificationService = notificationService;
        this.tracer = tracer;

        this.deploysSuccessCounter = Counter.builder("tracecore_deployments_success_total")
                .description("Total successful simulated deployments")
                .register(meterRegistry);
        this.deploysFailedCounter = Counter.builder("tracecore_deployments_failed_total")
                .description("Total failed simulated deployments")
                .register(meterRegistry);

        // One Timer per named pipeline stage, tagged by "stage" (Section 9.2), pre-registered
        // so the histogram buckets exist from startup for Grafana/alert queries to filter on.
        java.util.Map<String, Timer> timers = new java.util.HashMap<>();
        for (String stage : STAGE_NAMES) {
            timers.put(stage, Timer.builder("tracecore_pipeline_stage_duration_seconds")
                    .description("Duration of each deploy pipeline stage")
                    .tag("stage", stage)
                    .publishPercentileHistogram()
                    .register(meterRegistry));
        }
        this.stageDurationTimers = timers;
    }

    public void validateTarget(String targetName) {
        if (!ALLOWED_TARGETS.contains(targetName)) {
            throw new InvalidDeployTargetException(
                    "Unknown deploy target '" + targetName + "'. Allowed: " + ALLOWED_TARGETS);
        }
    }

    @Transactional
    public Deploy triggerDeploy(UUID userId, String targetName, boolean simulateFailure) {
        validateTarget(targetName);

        Span rootSpan = tracer.spanBuilder("deploy.pipeline")
                .setAttribute("deploy.target", targetName)
                .startSpan();

        String traceId = rootSpan.getSpanContext().getTraceId();
        Deploy deploy = deployRepository.save(new Deploy(userId, targetName, traceId));

        MDC.put("traceId", traceId);
        MDC.put("deployId", deploy.getId().toString());

        try (var scope = rootSpan.makeCurrent()) {
            rootSpan.setAttribute("deploy.id", deploy.getId().toString());

            boolean buildOk = runStage("build", deploy, () -> simulateBuild(simulateFailure));
            // Security scan always runs even if build "failed", to keep the trace waterfall
            // symmetrical for the demo (Section 7.4 comment-policy example).
            boolean scanOk = runStage("security-scan", deploy, () -> securityScanService.runScan(targetName, simulateFailure));
            boolean deployOk = buildOk && runStage("deploy", deploy, () -> simulateDeployStage(targetName, simulateFailure));
            boolean healthOk = deployOk && runStage("health-check", deploy, () -> healthCheckService.checkHealth(targetName, simulateFailure));

            boolean overallSuccess = buildOk && scanOk && deployOk && healthOk;

            runStage("notify", deploy, () -> {
                notificationService.notifyDeployOutcome(deploy.getId(), targetName, overallSuccess);
                return true;
            });

            if (overallSuccess) {
                deploy.markSuccess();
                deploysSuccessCounter.increment();
                rootSpan.setStatus(StatusCode.OK);
            } else {
                deploy.markFailed();
                deploysFailedCounter.increment();
                rootSpan.setStatus(StatusCode.ERROR, "Pipeline failed");
                incidentService.createIncident(deploy.getId());
            }

            return deployRepository.save(deploy);
        } finally {
            rootSpan.end();
            MDC.remove("traceId");
            MDC.remove("deployId");
        }
    }

    private boolean simulateBuild(boolean simulateFailure) {
        sleepBriefly(60, 200);
        boolean ok = !simulateFailure || ThreadLocalRandom.current().nextBoolean();
        if (!ok) {
            log.warn("Build stage failed (chaos-triggered)");
        } else {
            log.info("Build stage completed successfully");
        }
        return ok;
    }

    private boolean simulateDeployStage(String targetName, boolean simulateFailure) {
        sleepBriefly(80, 250);
        boolean ok = !simulateFailure;
        if (!ok) {
            log.warn("Deploy stage to {} failed (chaos-triggered)", targetName);
        } else {
            log.info("Deploy stage to {} completed successfully", targetName);
        }
        return ok;
    }

    private void sleepBriefly(int minMs, int maxMs) {
        try {
            Thread.sleep(ThreadLocalRandom.current().nextInt(minMs, maxMs));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    /**
     * Wraps a single pipeline stage in its own manual span (tagged with deploy.id
     * and deploy.target per Section 9.3), a structured log field via MDC (Section 9.1),
     * and a {@code tracecore_pipeline_stage_duration_seconds} timer tagged by stage.
     */
    private boolean runStage(String stageName, Deploy deploy, StageAction action) {
        MDC.put("stage", stageName);
        Span span = tracer.spanBuilder("deploy.stage." + stageName)
                .setAttribute("deploy.id", deploy.getId().toString())
                .setAttribute("deploy.target", deploy.getTargetName())
                .setAttribute("stage", stageName)
                .startSpan();

        Instant start = Instant.now();
        try (var scope = span.makeCurrent()) {
            boolean result = action.run();
            span.setStatus(result ? StatusCode.OK : StatusCode.ERROR);
            return result;
        } finally {
            Timer timer = stageDurationTimers.get(stageName);
            if (timer != null) {
                timer.record(Duration.between(start, Instant.now()));
            }
            span.end();
            MDC.remove("stage");
        }
    }

    @Transactional(readOnly = true)
    public List<Deploy> listAll() {
        return deployRepository.findAllByOrderByStartedAtDesc();
    }

    /** Used only by the ADMIN "Reset Demo State" control (Section 14.6 demo checklist). */
    @Transactional
    public void resetDemoState() {
        incidentService.clearAll();
        deployRepository.deleteAll();
    }

    @FunctionalInterface
    private interface StageAction {
        boolean run();
    }
}
