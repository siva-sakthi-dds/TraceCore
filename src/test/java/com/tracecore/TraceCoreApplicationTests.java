package com.tracecore;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("default")
class TraceCoreApplicationTests {

    @Test
    void contextLoads() {
        // Verifies the full Spring context (security, JPA, OTel tracer, scheduling)
        // wires up cleanly against the H2 in-memory fallback database.
    }
}
