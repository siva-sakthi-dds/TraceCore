package com.tracecore.config;

import com.tracecore.model.Role;
import com.tracecore.model.User;
import com.tracecore.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Seeds the demo admin and engineer accounts on startup. {@code ddl-auto=update}
 * plus a CommandLineRunner is the accepted trade-off for this scope — Flyway/
 * Liquibase are explicitly not required (Section 6.5).
 *
 * Demo credentials (change immediately outside a hackathon demo):
 *   admin.demo / TraceCore#2025Admin  (ADMIN)
 *   demo.engineer / TraceCore#2025Eng (ENGINEER)
 */
@Component
public class DataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public DataSeeder(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        seedUser("admin.demo", "TraceCore#2025Admin", Role.ADMIN);
        seedUser("demo.engineer", "TraceCore#2025Eng", Role.ENGINEER);
    }

    private void seedUser(String username, String rawPassword, Role role) {
        if (userRepository.existsByUsername(username)) {
            return;
        }
        userRepository.save(new User(username, passwordEncoder.encode(rawPassword), role));
        log.info("Seeded demo user '{}' with role {}", username, role);
    }
}
