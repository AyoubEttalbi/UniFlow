package com.uniflow.backend.activity.infrastructure;

import com.uniflow.backend.activity.domain.ActivityAttachment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ActivityAttachmentRepository extends JpaRepository<ActivityAttachment, UUID> {

    List<ActivityAttachment> findAllByActivityIdOrderByCreatedAtAsc(UUID activityId);

    Optional<ActivityAttachment> findByIdAndActivityId(UUID id, UUID activityId);
}
