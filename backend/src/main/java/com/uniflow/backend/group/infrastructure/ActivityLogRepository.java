package com.uniflow.backend.group.infrastructure;

import com.uniflow.backend.group.domain.ActivityLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface ActivityLogRepository extends JpaRepository<ActivityLog, Long> {

    List<ActivityLog> findAllByGroupIdOrderByCreatedAtDesc(UUID groupId);

    List<ActivityLog> findAllByGroupIdInAndCreatedAtAfter(Collection<UUID> groupIds, Instant since);
}
