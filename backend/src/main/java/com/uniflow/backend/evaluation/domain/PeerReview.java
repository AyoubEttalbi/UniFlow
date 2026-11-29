package com.uniflow.backend.evaluation.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "peer_reviews")
public class PeerReview {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "group_id", nullable = false)
    private UUID groupId;

    @Column(name = "reviewer_member_id", nullable = false)
    private UUID reviewerMemberId;

    @Column(name = "reviewee_member_id", nullable = false)
    private UUID revieweeMemberId;

    @Column(name = "task_id")
    private UUID taskId;

    @Column(nullable = false, precision = 5, scale = 2)
    private BigDecimal score;

    @Column(columnDefinition = "text")
    private String comment;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    protected PeerReview() {
    }

    public PeerReview(UUID groupId, UUID reviewerMemberId, UUID revieweeMemberId,
                      UUID taskId, BigDecimal score, String comment, Instant createdAt) {
        this.groupId = groupId;
        this.reviewerMemberId = reviewerMemberId;
        this.revieweeMemberId = revieweeMemberId;
        this.taskId = taskId;
        this.score = score;
        this.comment = comment;
        this.createdAt = createdAt == null ? Instant.now() : createdAt;
    }

    public UUID getId() {
        return id;
    }

    public UUID getGroupId() {
        return groupId;
    }

    public UUID getReviewerMemberId() {
        return reviewerMemberId;
    }

    public UUID getRevieweeMemberId() {
        return revieweeMemberId;
    }

    public UUID getTaskId() {
        return taskId;
    }

    public BigDecimal getScore() {
        return score;
    }

    public String getComment() {
        return comment;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
