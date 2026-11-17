package com.veltrizkart.security;

import java.util.Arrays;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    @Value("${app.cors.allowed-origins:http://localhost:3000}")
    private String allowedOrigins;

    private final JwtAuthenticationFilter jwtAuthenticationFilter;

    public SecurityConfig(JwtAuthenticationFilter jwtAuthenticationFilter) {
        this.jwtAuthenticationFilter = jwtAuthenticationFilter;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http) throws Exception {

        http
            // Enable CORS and configure it
            .cors(cors -> cors.configurationSource(corsConfigurationSource()))
            // Disable CSRF because we are using JWT authentication
            .csrf(AbstractHttpConfigurer::disable)

            // JWT authentication is stateless
            .sessionManagement(session ->
                session.sessionCreationPolicy(
                    SessionCreationPolicy.STATELESS
                )
            )

            // Return 401 (not 403) for unauthenticated requests so the frontend
            // can distinguish "not logged in" from "permission denied".
            .exceptionHandling(ex -> ex
                .authenticationEntryPoint(unauthorizedEntryPoint())
            )

            // Endpoint authorization
            .authorizeHttpRequests(auth -> auth

    // Public endpoints
    .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
    .requestMatchers(
        "/actuator/health",
        "/actuator/info",
        "/api/auth/register",
        "/api/auth/login",
        "/api/auth/activate",
        "/api/courier/auth/login",
        "/api/courier/auth/activation/resend",
        "/api/courier/applications",
        "/uploads/products/**",
        "/error"
    ).permitAll()

    // Public read-only product & review endpoints
    .requestMatchers(HttpMethod.GET,
        "/api/products",
        "/api/products/detail/*",
        "/api/products/detail/**",
        "/api/products/*/reviews",
        "/api/categories"
    ).permitAll()
    .requestMatchers(HttpMethod.GET, "/api/courier/application")
    .hasAnyRole("COURIER_APPLICANT", "COURIER_PARTNER")

    .requestMatchers(HttpMethod.POST, "/api/customer/courier-applications")
    .hasRole("COURIER_APPLICANT")

    .requestMatchers("/api/customer/**")
    .hasAnyRole("CUSTOMER", "SELLER", "ADMIN")

    .requestMatchers("/api/courier/**")
    .hasRole("COURIER_PARTNER")

    // Seller APIs
    .requestMatchers("/api/seller/**")
    .hasRole("SELLER")

    // Admin APIs
    .requestMatchers("/api/admin/**")
    .hasAnyRole("ADMIN", "SUPER_ADMIN")

    // Category administration
    .requestMatchers("/api/categories/admin", "/api/categories/admin/**")
    .hasAnyRole("ADMIN", "SUPER_ADMIN")

    // Public marketplace categories
    .requestMatchers("/api/categories")
    .permitAll()

    // Product review and seller product management
    .requestMatchers("/api/products/admin", "/api/products/admin/**")
    .hasAnyRole("ADMIN", "SUPER_ADMIN")
    .requestMatchers("/api/products/seller", "/api/products/seller/**")
    .hasRole("SELLER")

    .requestMatchers("/api/product-images/admin", "/api/product-images/admin/**")
    .hasAnyRole("ADMIN", "SUPER_ADMIN")
    .requestMatchers("/api/product-images/seller", "/api/product-images/seller/**")
    .hasRole("SELLER")

    // Approved product catalog (covered above, kept for clarity)
    .requestMatchers(HttpMethod.POST, "/api/products/*/reviews")
    .hasAnyRole("CUSTOMER", "SELLER", "ADMIN", "SUPER_ADMIN")

    .requestMatchers("/api/cart", "/api/cart/**")
    .hasAnyRole("CUSTOMER", "SELLER", "ADMIN", "SUPER_ADMIN")

    // Seller order management (must come before the generic orders rule)
    .requestMatchers("/api/orders/seller", "/api/orders/seller/**")
    .hasRole("SELLER")

    // Customer order placement & history (any authenticated user can shop)
    .requestMatchers("/api/orders", "/api/orders/**")
    .hasAnyRole("CUSTOMER", "SELLER", "ADMIN")

    .requestMatchers("/api/payments", "/api/payments/**")
    .hasAnyRole("CUSTOMER", "SELLER", "ADMIN")

    // Everything else requires authentication
    .requestMatchers("/api/notifications/**").authenticated()

    // Everything else requires authentication
    .anyRequest().authenticated()
)

            // JWT filter runs before Spring's username/password filter
            .addFilterBefore(
                jwtAuthenticationFilter,
                UsernamePasswordAuthenticationFilter.class
            );

        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOrigins(Arrays.stream(allowedOrigins.split(","))
            .map(String::trim)
            .filter(origin -> !origin.isEmpty())
            .toList());
        configuration.setAllowedMethods(Arrays.asList("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        configuration.setAllowedHeaders(Arrays.asList(
            "Authorization", "Content-Type", "X-Auth-Token",
            "authorization", "content-type", "x-auth-token",
            "Accept", "Origin", "X-Requested-With", "Cache-Control"
        ));
        configuration.setExposedHeaders(List.of("x-auth-token"));
        configuration.setAllowCredentials(true);
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }

    @Bean
    public AuthenticationManager authenticationManager(
            AuthenticationConfiguration configuration)
            throws Exception {

        return configuration.getAuthenticationManager();
    }

    @Bean
    public AuthenticationEntryPoint unauthorizedEntryPoint() {
        return (request, response, authException) -> {
            response.setStatus(HttpStatus.UNAUTHORIZED.value());
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.getWriter().write("{\"error\":\"Unauthorized\",\"message\":\"Authentication required. Please log in.\"}");
        };
    }
}