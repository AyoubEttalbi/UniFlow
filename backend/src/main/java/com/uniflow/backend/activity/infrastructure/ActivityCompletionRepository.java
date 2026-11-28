package com.uniflow.backend.activity.infrastructure;

import com.uniflow.backend.activity.domain.ActivityCompletion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ActivityCompletionRepository extends JpaRepository<ActivityCompletion, UUID> {

    List<ActivityCompletion> findAllByStudentIdAndActivityIdIn(UUID studentId, Collection<UUID> activityIds);

    Optional<ActivityCompletion> findByActivityIdAndStudentId(UUID activityId, UUID studentId);
}
