package com.tracecore.controller;

import com.tracecore.config.RateLimitConfig;
import com.tracecore.dto.LoginRequest;
import com.tracecore.dto.LoginResponse;
import com.tracecore.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthService authService;
    private final RateLimitConfig.LoginRateLimiter loginRateLimiter;

    public AuthController(AuthService authService, RateLimitConfig.LoginRateLimiter loginRateLimiter) {
        this.authService = authService;
        this.loginRateLimiter = loginRateLimiter;
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest request,
                                                HttpServletRequest httpRequest) {
        String clientKey = httpRequest.getRemoteAddr();
        boolean allowed = loginRateLimiter.tryConsume(clientKey);
        LoginResponse response = authService.login(request, clientKey, allowed);
        return ResponseEntity.ok(response);
    }
}
