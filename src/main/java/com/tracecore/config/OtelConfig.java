package com.tracecore.config;

import io.opentelemetry.api.GlobalOpenTelemetry;
import io.opentelemetry.api.trace.Tracer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * HTTP and JDBC spans are auto-instrumented by the OpenTelemetry Java agent
 * (attached in the Dockerfile) with zero manual code. This bean exposes the
 * global Tracer so {@code DeployPipelineService} can create manual spans
 * around the five named pipeline stages (Section 9.3) — the one place the
 * constitution calls for direct OTel API usage.
 */
@Configuration
public class OtelConfig {

    private static final String INSTRUMENTATION_NAME = "com.tracecore.deploy-pipeline";

    @Bean
    public Tracer tracecoreTracer() {
        return GlobalOpenTelemetry.getTracer(INSTRUMENTATION_NAME);
    }
}
