package com.veltrizkart.courier.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.veltrizkart.courier.entity.CourierApplication;
import com.veltrizkart.courier.entity.CourierApplication.Status;

public interface CourierApplicationRepository extends JpaRepository<CourierApplication, Long> {
    Optional<CourierApplication> findByUserId(Long userId);
    List<CourierApplication> findByStatusOrderByCreatedAtAsc(Status status);
}
