package com.uniflow.backend.evaluation.infrastructure;

import com.uniflow.backend.evaluation.domain.PeerReview;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface PeerReviewRepository extends JpaRepository<PeerReview, UUID> {

    List<PeerReview> findAllByGroupIdOrderByCreatedAtDesc(UUID groupId);

    boolean existsByGroupIdAndReviewerMemberIdAndRevieweeMemberId(
            UUID groupId, UUID reviewerMemberId, UUID revieweeMemberId);
}
