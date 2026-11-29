package com.uniflow.backend.group.infrastructure;

import com.uniflow.backend.group.domain.ProjectGroup;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ProjectGroupRepository extends JpaRepository<ProjectGroup, UUID> {

    List<ProjectGroup> findAllByActivityIdOrderByCreatedAtAsc(UUID activityId);

    List<ProjectGroup> findAllByActivityIdInOrderByCreatedAtAsc(Collection<UUID> activityIds);

    Optional<ProjectGroup> findByInviteCode(String inviteCode);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select g from ProjectGroup g where g.id = :id")
    Optional<ProjectGroup> findByIdForUpdate(@Param("id") UUID id);

    boolean existsByActivityIdAndNameIgnoreCase(UUID activityId, String name);
}
