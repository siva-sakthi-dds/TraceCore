package com.tracecore.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.concurrent.ThreadLocalRandom;

/**
 * Simulates a security-scan pipeline stage. No real scanning tool is invoked
 * (Section 3.2, no third-party paid APIs) — the stage exists to produce a
 * realistic, independently-timed span/metric/log for the demo.
 */
@Service
public class SecurityScanService {

    private static final Logger log = LoggerFactory.getLogger(SecurityScanService.class);

    /**
     * @param forceFailure when true (chaos control), the scan reports a finding and fails the stage.
     * @return true if the scan passed.
     */
    public boolean runScan(String targetName, boolean forceFailure) {
        // Simulated scan latency, kept under the 250ms p95 SLO in the common case (Section 10.1).
        int simulatedMillis = ThreadLocalRandom.current().nextInt(40, 180);
        try {
            Thread.sleep(simulatedMillis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        if (forceFailure) {
            log.warn("Security scan for target {} found a critical finding (chaos-triggered)", targetName);
            return false;
        }

        log.info("Security scan for target {} passed in ~{}ms", targetName, simulatedMillis);
        return true;
    }
}
