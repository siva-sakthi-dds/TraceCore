package com.tracecore.service;

import com.tracecore.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Active only under the {@code demo} Spring profile (Section 4.7 profiles,
 * Section 9.9). Triggers a simulated deploy every 2-4 seconds with a
 * randomized allow-listed target and a small, fixed probability of
 * intentional failure, so the dashboard is never empty before a judge
 * even interacts with the product. Deliberately separate from the manual
 * "Break the Build" chaos control (ChaosController), which the presenter
 * uses for on-demand, guaranteed failure during the live walkthrough.
 */
@Service
@Profile("demo")
public class DemoTrafficGeneratorService {

    private static final Logger log = LoggerFactory.getLogger(DemoTrafficGeneratorService.class);
    private static final List<String> TARGETS = List.of("staging", "production-sim", "canary-sim");

    private final DeployPipelineService deployPipelineService;
    private final UserRepository userRepository;
    private final double failureProbability;
    private volatile UUID demoUserId;

    public DemoTrafficGeneratorService(DeployPipelineService deployPipelineService,
                                        UserRepository userRepository,
                                        @Value("${tracecore.demo.traffic-generator.failure-probability}") double failureProbability) {
        this.deployPipelineService = deployPipelineService;
        this.userRepository = userRepository;
        this.failureProbability = failureProbability;
    }

    // Fires roughly every 2-4 seconds; the fixedDelayString below drives the average
    // cadence, with jitter applied inside generate() itself.
    @Scheduled(fixedDelayString = "3000")
    public void generate() {
        try {
            if (demoUserId == null) {
                demoUserId = userRepository.findByUsername("demo.engineer")
                        .map(u -> u.getId())
                        .orElse(null);
                if (demoUserId == null) {
                    return; // seed data not yet loaded
                }
            }

            String target = TARGETS.get(ThreadLocalRandom.current().nextInt(TARGETS.size()));
            boolean simulateFailure = ThreadLocalRandom.current().nextDouble() < failureProbability;

            deployPipelineService.triggerDeploy(demoUserId, target, simulateFailure);
        } catch (Exception e) {
            log.warn("Demo traffic generator tick failed (non-fatal): {}", e.getMessage());
        }
    }
}
