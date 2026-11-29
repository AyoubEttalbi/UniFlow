package com.uniflow.backend.resource.infrastructure;

import com.uniflow.backend.resource.domain.Material;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface MaterialRepository extends JpaRepository<Material, UUID> {

    List<Material> findAllByModuleIdOrderByCreatedAtDesc(UUID moduleId);
}
