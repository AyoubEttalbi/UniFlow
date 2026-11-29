package com.uniflow.backend.audit.infrastructure;

import com.uniflow.backend.audit.domain.AuditLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {

    Page<AuditLog> findAllBySchoolIdOrderByCreatedAtDesc(UUID schoolId, Pageable pageable);
}
