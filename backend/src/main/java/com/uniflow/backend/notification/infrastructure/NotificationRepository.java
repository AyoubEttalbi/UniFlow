package com.uniflow.backend.notification.infrastructure;

import com.uniflow.backend.notification.domain.Notification;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface NotificationRepository extends JpaRepository<Notification, UUID> {

    @Query("""
            select n from Notification n
            where n.userId = :userId
              and n.deliverAt <= :now
              and (n.expiresAt is null or n.expiresAt > :now)
            order by n.createdAt desc, n.id desc
            """)
    Page<Notification> findActiveByUserId(
            @Param("userId") UUID userId,
            @Param("now") Instant now,
            Pageable pageable
    );

    @Query("""
            select n from Notification n
            where n.userId = :userId
              and n.readAt is null
              and n.deliverAt <= :now
              and (n.expiresAt is null or n.expiresAt > :now)
            order by n.createdAt desc, n.id desc
            """)
    Page<Notification> findActiveUnreadByUserId(
            @Param("userId") UUID userId,
            @Param("now") Instant now,
            Pageable pageable
    );

    Optional<Notification> findByIdAndUserId(UUID id, UUID userId);

    @Query("""
            select count(n) from Notification n
            where n.userId = :userId
              and n.readAt is null
              and n.deliverAt <= :now
              and (n.expiresAt is null or n.expiresAt > :now)
            """)
    long countActiveUnreadByUserId(@Param("userId") UUID userId, @Param("now") Instant now);

    boolean existsByUserIdAndTypeAndDedupKey(UUID userId, String type, String dedupKey);

    @Query("""
            select n from Notification n
            where n.deliverAt <= :now
              and n.pushedAt is null
              and (n.expiresAt is null or n.expiresAt > :now)
            order by n.deliverAt asc, n.id asc
            """)
    java.util.List<Notification> findDueUnpushed(@Param("now") Instant now, Pageable pageable);
}
