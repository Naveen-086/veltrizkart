package com.veltrizkart.customer.service;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.veltrizkart.customer.dto.CreateAddressRequest;
import com.veltrizkart.customer.dto.UpdateProfileRequest;
import com.veltrizkart.customer.entity.Address;
import com.veltrizkart.customer.repository.AddressRepository;
import com.veltrizkart.user.entity.User;
import com.veltrizkart.user.repository.UserRepository;

@Service
public class CustomerService {

    private final UserRepository userRepository;
    private final AddressRepository addressRepository;

    public CustomerService(UserRepository userRepository,AddressRepository addressRepository) {
        this.userRepository = userRepository;
        this.addressRepository = addressRepository;
    }

    public User getCurrentCustomer(String email) {

        return userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new IllegalStateException("Customer not found"));
    }

    @Transactional
public User updateCurrentCustomer(
        String email,
        UpdateProfileRequest request) {

    User user = userRepository.findByEmail(email)
            .orElseThrow(() ->
                    new IllegalStateException("Customer not found"));

    user.setFirstName(request.getFirstName().trim());

    user.setLastName(
            request.getLastName() != null
                    ? request.getLastName().trim()
                    : null
    );

    user.setPhone(
            request.getPhone() != null
                    ? request.getPhone().trim()
                    : null
    );

    return userRepository.save(user);
}

@Transactional
public Address createAddress(
        String email,
        CreateAddressRequest request) {

    User user = userRepository.findByEmail(email)
            .orElseThrow(() ->
                    new IllegalStateException("Customer not found"));

    /*
     * If this address is marked as default,
     * remove default status from the customer's
     * existing default address.
     */
    if (request.isDefaultAddress()) {

        addressRepository
                .findByUserAndDefaultAddressTrue(user)
                .ifPresent(existingDefault -> {
                    existingDefault.setDefaultAddress(false);
                    addressRepository.save(existingDefault);
                });
    }

    Address address = new Address();

    address.setUser(user);
    address.setFullName(request.getFullName().trim());
    address.setPhone(request.getPhone().trim());
    address.setAddressLine1(request.getAddressLine1().trim());

    address.setAddressLine2(
            request.getAddressLine2() != null
                    ? request.getAddressLine2().trim()
                    : null
    );

    address.setCity(request.getCity().trim());
    address.setState(request.getState().trim());
    address.setPostalCode(request.getPostalCode().trim());

    address.setCountry(
            request.getCountry() != null &&
            !request.getCountry().isBlank()
                    ? request.getCountry().trim()
                    : "India"
    );
    address.setLatitude(request.getLatitude());
    address.setLongitude(request.getLongitude());

    boolean hasAddresses =
        !addressRepository
                .findAllByUserOrderByIdDesc(user)
                .isEmpty();

        address.setDefaultAddress(
                request.isDefaultAddress() || !hasAddresses
        );

    return addressRepository.save(address);

}

@Transactional(readOnly = true)
public List<Address> getAddresses(String email) {

    User user = userRepository.findByEmail(email)
            .orElseThrow(() ->
                    new IllegalStateException("Customer not found"));

    return addressRepository.findAllByUserOrderByIdDesc(user);
}


@Transactional
public Address updateAddress(
        String email,
        Long addressId,
        CreateAddressRequest request) {

    User user = userRepository.findByEmail(email)
            .orElseThrow(() ->
                    new IllegalStateException("Customer not found"));

    Address address = addressRepository
            .findByIdAndUser(addressId, user)
            .orElseThrow(() ->
                    new IllegalArgumentException(
                            "Address not found"));

    if (request.isDefaultAddress()) {
        addressRepository
                .findByUserAndDefaultAddressTrue(user)
                .ifPresent(existingDefault -> {
                    if (!existingDefault.getId().equals(addressId)) {
                        existingDefault.setDefaultAddress(false);
                        addressRepository.save(existingDefault);
                    }
                });
    }

    address.setFullName(request.getFullName().trim());
    address.setPhone(request.getPhone().trim());
    address.setAddressLine1(request.getAddressLine1().trim());

    address.setAddressLine2(
            request.getAddressLine2() != null
                    ? request.getAddressLine2().trim()
                    : null
    );

    address.setCity(request.getCity().trim());
    address.setState(request.getState().trim());
    address.setPostalCode(request.getPostalCode().trim());

    address.setCountry(
            request.getCountry() != null &&
            !request.getCountry().isBlank()
                    ? request.getCountry().trim()
                    : "India"
    );
    address.setLatitude(request.getLatitude());
    address.setLongitude(request.getLongitude());

    address.setDefaultAddress(request.isDefaultAddress());

    return addressRepository.save(address);
}

@Transactional
public void deleteAddress(String email, Long addressId) {

    User user = userRepository.findByEmail(email)
            .orElseThrow(() ->
                    new IllegalStateException("Customer not found"));

    Address address = addressRepository
            .findByIdAndUser(addressId, user)
            .orElseThrow(() ->
                    new IllegalArgumentException("Address not found"));

    addressRepository.delete(address);
}

@Transactional
public Address setDefaultAddress(
        String email,
        Long addressId) {

    User user = userRepository.findByEmail(email)
            .orElseThrow(() ->
                    new IllegalStateException("Customer not found"));

    Address address = addressRepository
            .findByIdAndUser(addressId, user)
            .orElseThrow(() ->
                    new IllegalArgumentException("Address not found"));

    // Remove default from the current default address
    addressRepository
            .findByUserAndDefaultAddressTrue(user)
            .ifPresent(existingDefault -> {

                if (!existingDefault.getId().equals(addressId)) {
                    existingDefault.setDefaultAddress(false);
                    addressRepository.save(existingDefault);
                }
            });

    // Make selected address the default
    address.setDefaultAddress(true);

    return addressRepository.save(address);
}
}