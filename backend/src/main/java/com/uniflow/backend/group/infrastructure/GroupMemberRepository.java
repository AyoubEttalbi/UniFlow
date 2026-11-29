package com.uniflow.backend.group.infrastructure;

import com.uniflow.backend.group.domain.GroupMember;
import com.uniflow.backend.group.domain.GroupRole;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface GroupMemberRepository extends JpaRepository<GroupMember, UUID> {

    List<GroupMember> findAllByGroupIdAndLeftAtIsNullOrderByJoinedAtAsc(UUID groupId);

    List<GroupMember> findAllByStudentIdAndLeftAtIsNullOrderByJoinedAtAsc(UUID studentId);

    List<GroupMember> findAllByGroupIdInAndLeftAtIsNull(Collection<UUID> groupIds);

    Optional<GroupMember> findByGroupIdAndStudentIdAndLeftAtIsNull(UUID groupId, UUID studentId);

    Optional<GroupMember> findByActivityIdAndStudentIdAndLeftAtIsNull(UUID activityId, UUID studentId);

    Optional<GroupMember> findByIdAndGroupId(UUID id, UUID groupId);

    long countByGroupIdAndRoleAndLeftAtIsNull(UUID groupId, GroupRole role);

    boolean existsByActivityIdAndStudentIdAndLeftAtIsNull(UUID activityId, UUID studentId);
}
