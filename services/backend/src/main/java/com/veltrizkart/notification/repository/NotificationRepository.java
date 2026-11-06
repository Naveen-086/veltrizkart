package com.veltrizkart.notification.repository;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.veltrizkart.notification.entity.Notification;

public interface NotificationRepository extends JpaRepository<Notification, Long> {
    List<Notification> findTop10ByUserIdOrderByCreatedAtDescIdDesc(Long userId);
    Optional<Notification> findByIdAndUserId(Long id, Long userId);
    long countByUserIdAndReadAtIsNull(Long userId);

    @Modifying(flushAutomatically = true)
    @Query(value = """
        DELETE FROM notifications
        WHERE user_id = :userId
          AND id NOT IN (
              SELECT id FROM notifications
              WHERE user_id = :userId
              ORDER BY created_at DESC, id DESC
              LIMIT 10
          )
        """, nativeQuery = true)
    int deleteOlderThanLatest10ByUserId(@Param("userId") Long userId);

    @Modifying
    @Query("UPDATE Notification n SET n.readAt = :readAt WHERE n.user.id = :userId AND n.readAt IS NULL")
    int markAllRead(@Param("userId") Long userId, @Param("readAt") OffsetDateTime readAt);
}
