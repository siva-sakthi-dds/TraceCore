package com.tracecore.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.concurrent.ThreadLocalRandom;

/**
 * Simulates the post-deploy health-check pipeline stage.
 */
@Service
public class HealthCheckService {

    private static final Logger log = LoggerFactory.getLogger(HealthCheckService.class);

    public boolean checkHealth(String targetName, boolean forceFailure) {
        int simulatedMillis = ThreadLocalRandom.current().nextInt(20, 120);
        try {
            Thread.sleep(simulatedMillis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        if (forceFailure) {
            log.warn("Health check for target {} failed (chaos-triggered)", targetName);
            return false;
        }

        log.info("Health check for target {} passed in ~{}ms", targetName, simulatedMillis);
        return true;
    }
}
