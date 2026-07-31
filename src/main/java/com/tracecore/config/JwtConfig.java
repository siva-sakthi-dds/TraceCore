package com.tracecore.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * Binds JWT configuration from application.yml (tracecore.jwt.*).
 * Wiring only — consumed by {@code com.tracecore.security.JwtUtil}.
 */
@Configuration
@ConfigurationProperties(prefix = "tracecore.jwt")
public class JwtConfig {

    private String secret;
    private long accessTokenExpiryMinutes = 15;

    public String getSecret() {
        return secret;
    }

    public void setSecret(String secret) {
        this.secret = secret;
    }

    public long getAccessTokenExpiryMinutes() {
        return accessTokenExpiryMinutes;
    }

    public void setAccessTokenExpiryMinutes(long accessTokenExpiryMinutes) {
        this.accessTokenExpiryMinutes = accessTokenExpiryMinutes;
    }
}
