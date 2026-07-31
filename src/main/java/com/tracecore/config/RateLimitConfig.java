package com.tracecore.config;

import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import io.github.bucket4j.Refill;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/**
 * In-memory Bucket4j token-bucket rate limiting. No external dependency (e.g. Redis)
 * is required at hackathon scale (Section 2, Section 8.8).
 *
 * One bucket per client key (IP for login, username for deploy) is kept in a
 * ConcurrentHashMap for the lifetime of the JVM.
 */
@Configuration
public class RateLimitConfig {

    @Component
    public static class LoginRateLimiter {
        private final ConcurrentMap<String, Bucket> buckets = new ConcurrentHashMap<>();
        private final int capacity;
        private final int refillPerMinute;

        public LoginRateLimiter(@Value("${tracecore.rate-limit.login.capacity}") int capacity,
                                 @Value("${tracecore.rate-limit.login.refill-per-minute}") int refillPerMinute) {
            this.capacity = capacity;
            this.refillPerMinute = refillPerMinute;
        }

        public boolean tryConsume(String key) {
            Bucket bucket = buckets.computeIfAbsent(key, k -> newBucket(capacity, refillPerMinute));
            return bucket.tryConsume(1);
        }
    }

    @Component
    public static class DeployRateLimiter {
        private final ConcurrentMap<String, Bucket> buckets = new ConcurrentHashMap<>();
        private final int capacity;
        private final int refillPerMinute;

        public DeployRateLimiter(@Value("${tracecore.rate-limit.deploy.capacity}") int capacity,
                                  @Value("${tracecore.rate-limit.deploy.refill-per-minute}") int refillPerMinute) {
            this.capacity = capacity;
            this.refillPerMinute = refillPerMinute;
        }

        public boolean tryConsume(String key) {
            Bucket bucket = buckets.computeIfAbsent(key, k -> newBucket(capacity, refillPerMinute));
            return bucket.tryConsume(1);
        }
    }

    private static Bucket newBucket(int capacity, int refillPerMinute) {
        Bandwidth limit = Bandwidth.classic(capacity,
                Refill.intervally(refillPerMinute, Duration.ofMinutes(1)));
        return Bucket.builder().addLimit(limit).build();
    }
}
