package com.uniflow.backend.activity.infrastructure;

import com.uniflow.backend.activity.domain.Activity;
import com.uniflow.backend.activity.domain.ActivityStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface ActivityRepository extends JpaRepository<Activity, UUID>, JpaSpecificationExecutor<Activity> {

    List<Activity> findTop500ByModuleIdInAndStatusOrderByDueAtAsc(Collection<UUID> moduleIds, ActivityStatus status);

    List<Activity> findTop500BySchoolIdAndStatusOrderByDueAtAsc(UUID schoolId, ActivityStatus status);

    List<Activity> findAllByModuleIdInAndStatusOrderByDueAtAsc(Collection<UUID> moduleIds, ActivityStatus status);

    List<Activity> findAllBySchoolIdAndStatusOrderByDueAtAsc(UUID schoolId, ActivityStatus status);

    List<Activity> findAllByModuleIdInAndStatusAndDueAtGreaterThanEqualAndDueAtLessThanOrderByDueAtAsc(
            Collection<UUID> moduleIds,
            ActivityStatus status,
            Instant from,
            Instant to
    );

    List<Activity> findAllBySchoolIdAndStatusAndDueAtGreaterThanEqualAndDueAtLessThanOrderByDueAtAsc(
            UUID schoolId,
            ActivityStatus status,
            Instant from,
            Instant to
    );
}
