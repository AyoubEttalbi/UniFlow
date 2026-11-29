package com.uniflow.backend.group.infrastructure;

import com.uniflow.backend.group.domain.TaskSubmission;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TaskSubmissionRepository extends JpaRepository<TaskSubmission, UUID> {

    Optional<TaskSubmission> findByTaskId(UUID taskId);

    List<TaskSubmission> findAllByTaskIdIn(Collection<UUID> taskIds);
}
