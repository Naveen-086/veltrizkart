package com.veltrizkart.seller.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.veltrizkart.seller.entity.Settlement;

public interface SettlementRepository extends JpaRepository<Settlement, Long> {
    List<Settlement> findBySellerIdOrderBySettledAtDesc(Long sellerId);
    List<Settlement> findByOrderIdAndSellerIdOrderByCreatedAtDescIdDesc(Long orderId, Long sellerId);
    List<Settlement> findAllByOrderBySettledAtDesc();
}
