package com.veltrizkart.courier.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.veltrizkart.courier.entity.CourierPartner;

public interface CourierPartnerRepository extends JpaRepository<CourierPartner, Long> {
    Optional<CourierPartner> findByUserId(Long userId);
    List<CourierPartner> findByActiveTrueAndAvailableTrue();
}
