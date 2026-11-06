package com.veltrizkart.order.repository;
import java.math.BigDecimal;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.veltrizkart.order.entity.OrderItem;
import com.veltrizkart.order.entity.Order.OrderStatus;

public interface OrderItemRepository extends JpaRepository<OrderItem, Long> {
	java.util.List<OrderItem> findByProductSellerId(Long sellerId);
	java.util.List<OrderItem> findByOrderIdOrderByIdAsc(Long orderId);
	boolean existsByProductIdAndOrderUserIdAndOrderStatus(Long productId, Long userId, OrderStatus status);

	@Query(value = """
		SELECT oi.* FROM order_items oi
		JOIN orders o ON o.id = oi.order_id
		JOIN payments p ON p.order_id = o.id
		WHERE oi.seller_id = :sellerId
		  AND o.status <> 'CANCELLED'
		  AND p.status = 'SUCCESS'
		""", nativeQuery = true)
	java.util.List<OrderItem> findPaidItemsForSeller(@Param("sellerId") Long sellerId);

	@Query(value = """
		SELECT COUNT(DISTINCT o.id) FROM order_items oi
		JOIN orders o ON o.id = oi.order_id
		JOIN payments p ON p.order_id = o.id
		WHERE oi.seller_id = :sellerId
		  AND o.status <> 'CANCELLED'
		  AND p.status = 'SUCCESS'
		""", nativeQuery = true)
	long countPaidOrdersForSeller(@Param("sellerId") Long sellerId);

	@Query("SELECT oi FROM OrderItem oi WHERE oi.isSettled = false")
	java.util.List<OrderItem> findBySettledFalse();

	@Query("SELECT oi FROM OrderItem oi WHERE oi.isSettled = true ORDER BY oi.settledAt DESC")
	java.util.List<OrderItem> findBySettledTrue();

	// Direct seller_id column queries (fast — no join through product)
	java.util.List<OrderItem> findBySellerIdAndIsSettledFalse(Long sellerId);
	java.util.List<OrderItem> findBySellerIdOrderByIdDesc(Long sellerId);

	@Query(value = """
		SELECT oi.* FROM order_items oi
		JOIN orders o ON o.id = oi.order_id
		JOIN payments p ON p.order_id = o.id
		WHERE oi.seller_id = :sellerId
		  AND oi.is_settled = false
		  AND oi.settlement_id IS NULL
		  AND o.status = 'READY_FOR_PICKUP'
		  AND p.status = 'SUCCESS'
		FOR UPDATE OF oi
		""", nativeQuery = true)
	java.util.List<OrderItem> findEligibleItemsForSettlement(@Param("sellerId") Long sellerId);

	@Query(value = """
		SELECT oi.* FROM order_items oi
		JOIN orders o ON o.id = oi.order_id
		JOIN payments p ON p.order_id = o.id
		WHERE oi.seller_id = :sellerId
		  AND oi.order_id = :orderId
		  AND oi.is_settled = false
		  AND oi.settlement_id IS NULL
		  AND o.status = 'READY_FOR_PICKUP'
		  AND p.status = 'SUCCESS'
		FOR UPDATE OF oi
		""", nativeQuery = true)
	java.util.List<OrderItem> findEligibleItemsForSettlementByOrder(
			@Param("sellerId") Long sellerId, @Param("orderId") Long orderId);

	@Query(value = """
		SELECT oi.* FROM order_items oi
		JOIN orders o ON o.id = oi.order_id
		JOIN payments p ON p.order_id = o.id
		WHERE oi.seller_id = :sellerId
		    AND o.status = 'READY_FOR_PICKUP'
		  AND p.status = 'SUCCESS'
		""", nativeQuery = true)
	java.util.List<OrderItem> findPaidReadyForPickupItemsForSeller(@Param("sellerId") Long sellerId);

	java.util.List<OrderItem> findBySettlementId(Long settlementId);

	@Query("SELECT oi FROM OrderItem oi WHERE oi.product.seller.id = :sellerId AND oi.isSettled = false")
	java.util.List<OrderItem> findByProductSellerIdAndSettledFalse(@Param("sellerId") Long sellerId);

	@Query("SELECT SUM(oi.lineTotal) FROM OrderItem oi WHERE oi.product.seller.user.id = :userId")
	BigDecimal sumLineTotalByUserId(@Param("userId") Long userId);

	@Query("SELECT oi FROM OrderItem oi WHERE oi.product.seller.user.id = :userId AND oi.isSettled = false")
	java.util.List<OrderItem> findByProduct_Seller_User_IdAndIsSettledFalse(@Param("userId") Long userId);

	@Query("SELECT oi FROM OrderItem oi WHERE oi.product.seller.user.id = :userId AND oi.isSettled = true")
	java.util.List<OrderItem> findByProduct_Seller_User_IdAndIsSettledTrue(@Param("userId") Long userId);
}
