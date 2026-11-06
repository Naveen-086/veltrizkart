package com.veltrizkart.user.repository;

import java.util.Optional;
import java.util.List;
import java.util.Set;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.veltrizkart.user.entity.User;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmail(String email);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<User> findByEmailVerificationTokenHash(String tokenHash);

    boolean existsByEmail(String email);

    @Query("SELECT DISTINCT u FROM User u JOIN u.roles r WHERE r.name IN :roleNames AND u.enabled = true")
    List<User> findEnabledUsersByRoleNames(@Param("roleNames") Set<String> roleNames);

    @Query("SELECT COUNT(u) FROM User u JOIN u.roles r WHERE r.name = :roleName")
    long countByRoleName(@Param("roleName") String roleName);

    @org.springframework.data.jpa.repository.Modifying
    @Query("UPDATE User u SET u.enabled = false WHERE u.id = :id")
    void softDeleteUser(@Param("id") Long id);
}