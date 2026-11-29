package com.uniflow.backend.exam.infrastructure;

import com.uniflow.backend.exam.domain.ConceptMastery;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ConceptMasteryRepository extends JpaRepository<ConceptMastery, UUID> {

    Optional<ConceptMastery> findByStudentIdAndModuleIdAndConcept(UUID studentId, UUID moduleId, String concept);

    List<ConceptMastery> findAllByStudentIdAndModuleIdAndConceptIn(
            UUID studentId, UUID moduleId, Collection<String> concepts);

    List<ConceptMastery> findAllByStudentIdAndModuleIdOrderByMasteryAsc(UUID studentId, UUID moduleId);

    List<ConceptMastery> findAllByStudentIdAndLastEvaluatedAtAfter(UUID studentId, Instant since);
}
