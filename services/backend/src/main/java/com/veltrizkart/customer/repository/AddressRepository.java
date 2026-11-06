package com.veltrizkart.customer.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.veltrizkart.customer.entity.Address;
import com.veltrizkart.user.entity.User;

public interface AddressRepository extends JpaRepository<Address, Long> {

    List<Address> findAllByUserOrderByIdDesc(User user);
    Optional<Address> findByIdAndUser(Long id, User user);
    
    boolean existsByIdAndUser(Long id, User user);

    Optional<Address> findByUserAndDefaultAddressTrue(User user);

}