package com.veltrizkart.notification.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.veltrizkart.notification.entity.SellerNotification;

public interface SellerNotificationRepository extends JpaRepository<SellerNotification, Long> {
    List<SellerNotification> findBySellerIdOrderByCreatedAtDesc(Long sellerId);
    Optional<SellerNotification> findBySellerIdAndOrderIdAndNotificationType(
            Long sellerId, Long orderId, String notificationType);

    @Query("SELECT n FROM SellerNotification n JOIN FETCH n.seller WHERE n.id = :id")
    Optional<SellerNotification> findByIdWithSeller(@Param("id") Long id);
}
