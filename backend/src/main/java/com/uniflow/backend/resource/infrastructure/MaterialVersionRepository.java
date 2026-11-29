package com.uniflow.backend.resource.infrastructure;

import com.uniflow.backend.resource.domain.MaterialVersion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface MaterialVersionRepository extends JpaRepository<MaterialVersion, UUID> {

    List<MaterialVersion> findAllByMaterialIdOrderByVersionNoDesc(UUID materialId);

    Optional<MaterialVersion> findFirstByMaterialIdOrderByVersionNoDesc(UUID materialId);
}
