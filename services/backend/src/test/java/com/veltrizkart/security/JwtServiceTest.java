package com.veltrizkart.security;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;

class JwtServiceTest {

    @Test
    void rejectsMissingJwtSecret() {
        assertThrows(IllegalArgumentException.class, () -> new JwtService("", 60_000));
    }

    @Test
    void rejectsJwtSecretShorterThan64Bytes() {
        assertThrows(IllegalArgumentException.class,
                () -> new JwtService("x".repeat(63), 60_000));
    }

    @Test
    void rejectsNonPositiveTokenExpiration() {
        assertThrows(IllegalArgumentException.class,
                () -> new JwtService("x".repeat(64), 0));
    }

    @Test
    void accepts64ByteSecretAndValidatesGeneratedToken() {
        JwtService service = new JwtService("x".repeat(64), 60_000);
        UserDetails user = User.withUsername("customer@example.com")
                .password("unused")
                .authorities("ROLE_CUSTOMER")
                .build();

        assertTrue(service.isTokenValid(service.generateToken(user), user));
    }
}
