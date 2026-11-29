package com.uniflow.backend.group.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "group_invite_redemptions")
public class InviteRedemption {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "group_id", nullable = false)
    private UUID groupId;

    @Column(name = "invite_code", nullable = false, length = 16)
    private String inviteCode;

    @Column(name = "student_id", nullable = false)
    private UUID studentId;

    @Column(name = "redeemed_at", nullable = false, updatable = false)
    private Instant redeemedAt = Instant.now();

    protected InviteRedemption() {
    }

    public InviteRedemption(UUID groupId, String inviteCode, UUID studentId, Instant redeemedAt) {
        this.groupId = groupId;
        this.inviteCode = inviteCode;
        this.studentId = studentId;
        this.redeemedAt = redeemedAt == null ? Instant.now() : redeemedAt;
    }

    public UUID getId() {
        return id;
    }

    public UUID getGroupId() {
        return groupId;
    }

    public String getInviteCode() {
        return inviteCode;
    }

    public UUID getStudentId() {
        return studentId;
    }

    public Instant getRedeemedAt() {
        return redeemedAt;
    }
}
