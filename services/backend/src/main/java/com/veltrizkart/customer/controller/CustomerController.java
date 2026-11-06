package com.veltrizkart.customer.controller;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.veltrizkart.customer.dto.CreateAddressRequest;
import com.veltrizkart.customer.dto.UpdateProfileRequest;
import com.veltrizkart.customer.entity.Address;
import com.veltrizkart.customer.service.CustomerService;
import com.veltrizkart.user.entity.User;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/customer")
public class CustomerController {

    private final CustomerService customerService;

    public CustomerController(CustomerService customerService) {
        this.customerService = customerService;
    }

    @GetMapping("/me")
    public Map<String, Object> getCurrentCustomer(
            Authentication authentication) {

        User user = customerService.getCurrentCustomer(
                authentication.getName()
        );

        return Map.of(
                "id", user.getId(),
                "email", user.getEmail(),
                "firstName", user.getFirstName(),
                "lastName", user.getLastName(),
                "phone", user.getPhone()
        );
    }


    @PutMapping("/me")
public ResponseEntity<?> updateCurrentCustomer(
        Authentication authentication,
        @Valid @RequestBody UpdateProfileRequest request) {

    User user = customerService.updateCurrentCustomer(
            authentication.getName(),
            request
    );

    return ResponseEntity.ok(
            Map.of(
                    "message", "Profile updated successfully",
                    "id", user.getId(),
                    "email", user.getEmail(),
                    "firstName", user.getFirstName(),
                    "lastName", user.getLastName(),
                    "phone", user.getPhone()
            )
    );
}

@PostMapping("/addresses")
public ResponseEntity<?> createAddress(
        Authentication authentication,
        @Valid @RequestBody CreateAddressRequest request) {

    Address address = customerService.createAddress(
            authentication.getName(),
            request
    );

    Map<String, Object> response = new LinkedHashMap<>();
    response.put("message", "Address added successfully");
    response.put("addressId", address.getId());
    response.put("fullName", address.getFullName());
    response.put("phone", address.getPhone());
    response.put("addressLine1", address.getAddressLine1());
    response.put("addressLine2", address.getAddressLine2() != null ? address.getAddressLine2() : "");
    response.put("city", address.getCity());
    response.put("state", address.getState());
    response.put("postalCode", address.getPostalCode());
    response.put("country", address.getCountry());
    response.put("defaultAddress", address.isDefaultAddress());

    return ResponseEntity
            .status(HttpStatus.CREATED)
            .body(response);
}


@GetMapping("/addresses")
public ResponseEntity<?> getAddresses(
        Authentication authentication) {

    List<Address> addresses =
            customerService.getAddresses(
                    authentication.getName()
            );

    return ResponseEntity.ok(addresses);
}

@PutMapping("/addresses/{addressId}")
public ResponseEntity<?> updateAddress(
        Authentication authentication,
        @PathVariable Long addressId,
        @Valid @RequestBody CreateAddressRequest request) {

    Address address = customerService.updateAddress(
            authentication.getName(),
            addressId,
            request
    );

    Map<String, Object> response = new LinkedHashMap<>();

    response.put("message", "Address updated successfully");
    response.put("addressId", address.getId());
    response.put("fullName", address.getFullName());
    response.put("phone", address.getPhone());
    response.put("addressLine1", address.getAddressLine1());
    response.put(
            "addressLine2",
            address.getAddressLine2() != null
                    ? address.getAddressLine2()
                    : ""
    );
    response.put("city", address.getCity());
    response.put("state", address.getState());
    response.put("postalCode", address.getPostalCode());
    response.put("country", address.getCountry());
    response.put("defaultAddress", address.isDefaultAddress());

    return ResponseEntity.ok(response);
}

@DeleteMapping("/addresses/{addressId}")
public ResponseEntity<?> deleteAddress(
        Authentication authentication,
        @PathVariable Long addressId) {

    customerService.deleteAddress(
            authentication.getName(),
            addressId
    );

    return ResponseEntity.ok(
            Map.of(
                    "message",
                    "Address deleted successfully"
            )
    );
}

@PutMapping("/addresses/{addressId}/default")
public ResponseEntity<?> setDefaultAddress(
        Authentication authentication,
        @PathVariable Long addressId) {

    Address address = customerService.setDefaultAddress(
            authentication.getName(),
            addressId
    );

    Map<String, Object> response = new LinkedHashMap<>();

    response.put(
            "message",
            "Default address updated successfully"
    );

    response.put("addressId", address.getId());
    response.put("defaultAddress", address.isDefaultAddress());

    return ResponseEntity.ok(response);
}
}