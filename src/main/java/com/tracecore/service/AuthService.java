package com.tracecore.service;

import com.tracecore.dto.CreateUserRequest;
import com.tracecore.dto.LoginRequest;
import com.tracecore.dto.LoginResponse;
import com.tracecore.exception.RateLimitExceededException;
import com.tracecore.exception.ResourceNotFoundException;
import com.tracecore.model.Role;
import com.tracecore.model.User;
import com.tracecore.repository.UserRepository;
import com.tracecore.security.JwtUtil;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final UserRepository userRepository;
    private final JwtUtil jwtUtil;
    private final NotificationService notificationService;
    private final PasswordEncoder passwordEncoder;

    public AuthService(AuthenticationManager authenticationManager,
                        UserRepository userRepository,
                        JwtUtil jwtUtil,
                        NotificationService notificationService,
                        PasswordEncoder passwordEncoder) {
        this.authenticationManager = authenticationManager;
        this.userRepository = userRepository;
        this.jwtUtil = jwtUtil;
        this.notificationService = notificationService;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public LoginResponse login(LoginRequest request, String clientKey, boolean rateLimitAllowed) {
        if (!rateLimitAllowed) {
            throw new RateLimitExceededException("Too many login attempts. Please wait and try again.");
        }

        try {
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(request.username(), request.password()));
        } catch (BadCredentialsException ex) {
            notificationService.recordAudit(null, "LOGIN_FAILED", "username=" + request.username());
            throw ex;
        }

        User user = userRepository.findByUsername(request.username())
                .orElseThrow(() -> new BadCredentialsException("Invalid username or password"));

        String token = jwtUtil.generateToken(user.getUsername(), user.getRole().name());
        notificationService.recordAudit(user.getId(), "LOGIN_SUCCESS", "username=" + user.getUsername());

        return new LoginResponse(token, user.getUsername(), user.getRole().name(), jwtUtil.getExpiryInSeconds());
    }

    @Transactional
    public User createUser(CreateUserRequest request, UUID actingAdminId) {
        if (userRepository.existsByUsername(request.username())) {
            throw new IllegalArgumentException("Username already taken: " + request.username());
        }
        User user = new User(request.username(), passwordEncoder.encode(request.password()),
                Role.valueOf(request.role().toUpperCase()));
        User saved = userRepository.save(user);
        notificationService.recordAudit(actingAdminId, "USER_CREATED", "username=" + saved.getUsername());
        return saved;
    }

    @Transactional(readOnly = true)
    public List<User> listUsers() {
        return userRepository.findAll();
    }

    @Transactional
    public User changeUserRole(UUID userId, Role newRole, UUID actingAdminId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + userId));
        user.changeRole(newRole);
        User saved = userRepository.save(user);
        notificationService.recordAudit(actingAdminId, "ROLE_CHANGED",
                "username=" + user.getUsername() + " newRole=" + newRole);
        return saved;
    }
}
