package com.uniflow.backend.group.infrastructure;

import com.uniflow.backend.group.domain.ProjectGroup;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ProjectGroupRepository extends JpaRepository<ProjectGroup, UUID> {

    List<ProjectGroup> findAllByActivityIdOrderByCreatedAtAsc(UUID activityId);

    List<ProjectGroup> findAllByActivityIdInOrderByCreatedAtAsc(Collection<UUID> activityIds);

    Optional<ProjectGroup> findByInviteCode(String inviteCode);

    boolean existsByActivityIdAndNameIgnoreCase(UUID activityId, String name);
}
