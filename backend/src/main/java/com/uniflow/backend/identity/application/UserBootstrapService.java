package com.uniflow.backend.identity.application;

import com.uniflow.backend.identity.domain.Role;
import com.uniflow.backend.identity.domain.User;
import com.uniflow.backend.identity.infrastructure.RoleRepository;
import com.uniflow.backend.identity.infrastructure.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class UserBootstrapService {

    private static final Logger log = LoggerFactory.getLogger(UserBootstrapService.class);

    private final RoleRepository roleRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserBootstrapService(
            RoleRepository roleRepository,
            UserRepository userRepository,
            PasswordEncoder passwordEncoder
    ) {
        this.roleRepository = roleRepository;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public UUID bootstrapAdmin(UUID schoolId, String adminEmail, String adminPassword) {
        Role adminRole = roleRepository.findByCode("ADMIN")
                .orElseGet(() -> roleRepository.save(new Role("ADMIN", "Administrator")));

        User admin = userRepository.findByEmailIgnoreCase(adminEmail).orElseGet(() -> {
            User created = new User(
                    schoolId,
                    adminEmail,
                    passwordEncoder.encode(adminPassword),
                    "System",
                    "Admin"
            );
            created.addRole(adminRole);
            User saved = userRepository.save(created);
            log.info("Bootstrapped default admin user: {}", adminEmail);
            return saved;
        });
        return admin.getId();
    }
}
