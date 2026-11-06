package com.veltrizkart.order.repository;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.veltrizkart.order.entity.Order;

public interface OrderRepository extends JpaRepository<Order, Long> {
	List<Order> findByUserIdOrderByIdDesc(Long userId);
    List<Order> findAllByOrderByIdDesc();
    List<Order> findTop5ByOrderByIdDesc();
	java.util.Optional<Order> findByIdAndUserId(Long id, Long userId);

    @Query("SELECT SUM(o.totalAmount) FROM Order o")
    BigDecimal sumTotalAmount();

    @Query(value = """
            SELECT TO_CHAR(DATE_TRUNC('month', created_at), 'YYYY-MM') AS month,
                   SUM(total_amount) AS revenue
            FROM orders
            WHERE created_at >= :startDate
            GROUP BY DATE_TRUNC('month', created_at)
            ORDER BY DATE_TRUNC('month', created_at)
            """, nativeQuery = true)
    List<Object[]> findMonthlyRevenueSince(@Param("startDate") OffsetDateTime startDate);

    @Query("SELECT SUM(o.commissionAmount) FROM Order o")
    BigDecimal sumCommissionAmount();

    @Query("SELECT SUM(o.sellerPayout) FROM Order o")
    BigDecimal sumSellerPayout();
}
