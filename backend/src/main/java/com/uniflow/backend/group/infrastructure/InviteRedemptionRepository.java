package com.uniflow.backend.group.infrastructure;

import com.uniflow.backend.group.domain.InviteRedemption;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface InviteRedemptionRepository extends JpaRepository<InviteRedemption, UUID> {

    boolean existsByInviteCodeAndStudentId(String inviteCode, UUID studentId);
}
