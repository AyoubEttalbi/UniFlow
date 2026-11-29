package com.uniflow.backend.resource.infrastructure;

import com.uniflow.backend.resource.domain.MaterialChunk;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface MaterialChunkRepository extends JpaRepository<MaterialChunk, UUID> {

    List<MaterialChunk> findAllByMaterialVersionIdOrderByOrdinalAsc(UUID materialVersionId);

    List<MaterialChunk> findAllByMaterialVersionIdInOrderByOrdinalAsc(java.util.Collection<UUID> versionIds);
}
