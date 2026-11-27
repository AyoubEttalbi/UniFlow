package com.uniflow.backend.identity.application;

import com.uniflow.backend.identity.domain.User;
import com.uniflow.backend.identity.infrastructure.UserRepository;
import com.uniflow.shared.dto.UserSummary;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class DefaultUserLookupService implements UserLookupService {

    private final UserRepository userRepository;

    public DefaultUserLookupService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<UserSummary> findUserById(UUID userId) {
        return userRepository.findById(userId)
                .map(this::toSummary);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean hasRole(UUID userId, String roleCode) {
        return userRepository.findById(userId)
                .map(user -> user.getRoles().stream().anyMatch(r -> r.getCode().equalsIgnoreCase(roleCode)))
                .orElse(false);
    }

    private UserSummary toSummary(User user) {
        Set<String> roles = user.getRoles().stream()
                .map(r -> r.getCode())
                .collect(Collectors.toSet());
        return new UserSummary(
                user.getId(),
                user.getSchoolId(),
                user.getEmail(),
                user.getFirstName(),
                user.getLastName(),
                roles
        );
    }
}
