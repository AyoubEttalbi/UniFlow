package com.uniflow.backend.resource.infrastructure;

import com.uniflow.backend.resource.domain.GeneratedQuestion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface GeneratedQuestionRepository extends JpaRepository<GeneratedQuestion, UUID> {

    List<GeneratedQuestion> findAllByMaterialVersionIdOrderByCreatedAtDesc(UUID materialVersionId);
}
