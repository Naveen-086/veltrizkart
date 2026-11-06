package com.veltrizkart.auth.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.BadCredentialsException;

class AuthControllerTest {

    @Test
    void badCredentialsReturnsTheAuthenticationMessage() {
        AuthController controller = new AuthController(null, null);

        var response = controller.handleBadCredentials(
                new BadCredentialsException("Invalid email or password"));

        assertEquals(HttpStatus.UNAUTHORIZED, response.getStatusCode());
        assertEquals("Invalid email or password", response.getBody().get("message"));
    }
}
