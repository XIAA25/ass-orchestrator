package com.ass.services;

import com.ass.domain.user.UserRegistrationBuilder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;

/** Creates the first admin from ADMIN_USERNAME / ADMIN_PASSWORD. Never modifies an existing user. */
@Service
public class AdminBootstrapService {

    private static final Logger log = LoggerFactory.getLogger(AdminBootstrapService.class);

    @Value("${ass.admin.username:}")
    private String adminUsername;

    @Value("${ass.admin.password:}")
    private String adminPassword;

    @Autowired
    private UserService userService;

    // An invalid ADMIN_PASSWORD throws here and stops the application: a misconfiguration should fail loudly.
    @EventListener(ApplicationReadyEvent.class)
    public void ensureAdminExists() {
        if (adminUsername.isBlank() || adminPassword.isBlank()) {
            log.warn("ADMIN_USERNAME / ADMIN_PASSWORD are not set: no admin account is created at startup");
            return;
        }
        if (userService.findByUsername(adminUsername).isPresent()) {
            log.info("Admin bootstrap: user '{}' already exists and is left unchanged", adminUsername.trim());
            return;
        }
        userService.createAdmin(UserRegistrationBuilder.builder()
                .username(adminUsername)
                .password(adminPassword)
                .gachaOptIn(true)
                .achievementsOptIn(true)
                .build());
        log.info("Admin bootstrap: created admin user '{}'", adminUsername.trim());
    }
}
