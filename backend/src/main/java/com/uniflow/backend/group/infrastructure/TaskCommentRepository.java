package com.uniflow.backend.group.infrastructure;

import com.uniflow.backend.group.domain.TaskComment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TaskCommentRepository extends JpaRepository<TaskComment, UUID> {

    List<TaskComment> findAllByTaskIdAndDeletedAtIsNullOrderByCreatedAtAsc(UUID taskId);

    Optional<TaskComment> findByIdAndTaskId(UUID id, UUID taskId);
}
