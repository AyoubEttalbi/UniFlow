package com.uniflow.backend.group.infrastructure;

import com.uniflow.backend.group.domain.Task;
import com.uniflow.backend.group.domain.TaskStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TaskRepository extends JpaRepository<Task, UUID> {

    List<Task> findAllByGroupIdOrderByCreatedAtAsc(UUID groupId);

    List<Task> findAllByGroupIdInOrderByCreatedAtAsc(Collection<UUID> groupIds);

    Optional<Task> findByIdAndGroupId(UUID id, UUID groupId);

    List<Task> findByGroupIdAndAssigneeMemberIdAndStatusNotIn(
            UUID groupId, UUID assigneeMemberId, Collection<TaskStatus> statuses);
}
