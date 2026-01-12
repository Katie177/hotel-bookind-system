package com.hotelbooking.apigateway.config;

import com.hotelbooking.apigateway.security.JwtAuthenticationFilter;
import lombok.RequiredArgsConstructor;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configuration for API Gateway routing.
 *
 * This class defines the routes for directing requests to appropriate microservices.
 */
@Configuration
public class GatewayConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;

    public GatewayConfig(JwtAuthenticationFilter jwtAuthenticationFilter) {
        this.jwtAuthenticationFilter = jwtAuthenticationFilter;
    }

    /**
     * Defines the route locator for the API Gateway.
     *
     * @param builder the route locator builder
     * @return the configured route locator
     */
    @Bean
    public RouteLocator customRouteLocator(RouteLocatorBuilder builder) {
        return builder.routes()
                // Public routes (no JWT required) - must be first
                .route("booking-auth", r -> r
                        .path("/api/user/register", "/api/user/auth")
                        .uri("lb://booking-service"))

                // Route to Hotel Service (protected with JWT)
                .route("hotel-service", r -> r
                        .path("/api/hotels/**", "/api/rooms/**")
                        .filters(f -> f.filter(jwtAuthenticationFilter.apply(
                                new JwtAuthenticationFilter.Config())))
                        .uri("lb://hotel-service"))

                // Route to Booking Service (protected with JWT) - only bookings, not user routes
                .route("booking-service", r -> r
                        .path("/api/bookings/**")
                        .filters(f -> f.filter(jwtAuthenticationFilter.apply(
                                new JwtAuthenticationFilter.Config())))
                        .uri("lb://booking-service"))

                .build();
    }

}