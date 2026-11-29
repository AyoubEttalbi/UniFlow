package com.uniflow.backend.resource.application;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface MaterialContentPort {

    Optional<MaterialInfo> findPublishedVersion(UUID versionId);

    List<ChunkInfo> findChunks(UUID versionId);

    void saveGeneratedQuestion(UUID versionId, UUID moduleId, UUID reviewerId,
                               QuestionDraft draft, Instant now);

    record QuestionDraft(String type, String concept, String prompt, String payload,
                         Integer sourcePage, String status) {
    }

    record MaterialInfo(UUID versionId, UUID materialId, UUID moduleId, UUID schoolId,
                        String title, String visibility, UUID uploadedBy) {
    }

    record ChunkInfo(UUID versionId, int pageNumber, int ordinal, String content, int tokenCount) {
    }
}
