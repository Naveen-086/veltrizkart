package com.veltrizkart.seller.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

import com.veltrizkart.seller.entity.SellerApplication;
import com.veltrizkart.seller.entity.SellerApplication.ApplicationStatus;

public interface SellerApplicationRepository
        extends JpaRepository<SellerApplication, Long> {

    List<SellerApplication> findByStatus(ApplicationStatus status);
    long countByStatus(ApplicationStatus status);

    Optional<SellerApplication> findByUserId(Long userId);
    boolean existsByUserId(Long userId);
}