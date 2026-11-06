package com.veltrizkart.courier.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.veltrizkart.courier.entity.CourierAssignment;

public interface CourierAssignmentRepository extends JpaRepository<CourierAssignment, Long> {
    @Modifying
    @Query(value = """
            INSERT INTO courier_assignments (order_id, seller_id, courier_partner_id, assigned_at)
            VALUES (:orderId, :sellerId, :partnerId, CURRENT_TIMESTAMP)
            ON CONFLICT (order_id, seller_id) DO NOTHING
            """, nativeQuery = true)
    int insertIfAbsent(
            @Param("orderId") Long orderId,
            @Param("sellerId") Long sellerId,
            @Param("partnerId") Long partnerId);

    List<CourierAssignment> findByCourierPartnerUserIdOrderByAssignedAtDesc(Long userId);
    List<CourierAssignment> findByOrderId(Long orderId);

    @Query("SELECT assignment FROM CourierAssignment assignment WHERE assignment.seller.user.id = :userId")
    List<CourierAssignment> findBySellerUserId(@Param("userId") Long userId);

    Optional<CourierAssignment> findByOrderIdAndSellerId(Long orderId, Long sellerId);
}
