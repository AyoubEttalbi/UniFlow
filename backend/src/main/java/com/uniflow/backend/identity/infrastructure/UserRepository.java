package com.uniflow.backend.identity.infrastructure;

import com.uniflow.backend.identity.domain.User;
import org.springframework.data.jpa.repository.JpaRepository;

import com.uniflow.backend.identity.domain.UserStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.Optional;
import java.util.UUID;

public interface UserRepository extends JpaRepository<User, UUID> {
    Optional<User> findByEmailIgnoreCase(String email);
    boolean existsByEmailIgnoreCase(String email);
    long countBySchoolId(UUID schoolId);

    /** Admin search; callers pass "%" for no text filter, "" for any role and every status for no status filter. */
    @Query(value = """
            select distinct u from User u left join u.roles r
            where u.schoolId = :schoolId
              and (:role = '' or r.code = :role)
              and u.status in :statuses
              and (lower(u.email) like :q or lower(u.firstName) like :q or lower(u.lastName) like :q
                   or lower(concat(u.firstName, ' ', u.lastName)) like :q)
            order by u.lastName, u.firstName, u.email
            """,
            countQuery = """
            select count(distinct u) from User u left join u.roles r
            where u.schoolId = :schoolId
              and (:role = '' or r.code = :role)
              and u.status in :statuses
              and (lower(u.email) like :q or lower(u.firstName) like :q or lower(u.lastName) like :q
                   or lower(concat(u.firstName, ' ', u.lastName)) like :q)
            """)
    Page<User> search(@Param("schoolId") UUID schoolId,
                      @Param("role") String role,
                      @Param("statuses") Collection<UserStatus> statuses,
                      @Param("q") String q,
                      Pageable pageable);
}
