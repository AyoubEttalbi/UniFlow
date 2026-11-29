package com.uniflow.backend.group.infrastructure;

import com.uniflow.backend.group.domain.SubmissionVersion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SubmissionVersionRepository extends JpaRepository<SubmissionVersion, UUID> {

    List<SubmissionVersion> findAllBySubmissionIdOrderByVersionNoDesc(UUID submissionId);

    Optional<SubmissionVersion> findBySubmissionIdAndVersionNo(UUID submissionId, int versionNo);
}
