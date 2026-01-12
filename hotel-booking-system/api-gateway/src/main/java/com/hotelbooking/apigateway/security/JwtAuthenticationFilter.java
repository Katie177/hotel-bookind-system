package com.hotelbooking.apigateway.security;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.gateway.filter.GatewayFilter;
import org.springframework.cloud.gateway.filter.factory.AbstractGatewayFilterFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

/**
 * JWT Authentication Filter for Spring Cloud Gateway.
 *
 * This filter validates JWT tokens from incoming requests and passes them
 * to downstream microservices.
 */
@Component
public class JwtAuthenticationFilter extends AbstractGatewayFilterFactory<JwtAuthenticationFilter.Config> {

    private static final Logger log = LoggerFactory.getLogger(JwtAuthenticationFilter.class);

    private final JwtTokenProvider jwtTokenProvider;

    /**
     * Configuration class for JWT Authentication Filter.
     */
    public static class Config {
        // Configuration properties if needed
    }

    /**
     * Creates a JwtAuthenticationFilter instance.
     *
     * @param jwtTokenProvider: the JWT token provider
     */
    public JwtAuthenticationFilter(final JwtTokenProvider jwtTokenProvider) {
        super(Config.class);
        this.jwtTokenProvider = jwtTokenProvider;
    }

    /**
     * Applies the JWT authentication filter to the request.
     *
     * @param config the filter configuration
     * @return the gateway filter
     */
    @Override
    public GatewayFilter apply(Config config) {
        return (exchange, chain) -> {
            try {
                String authHeader = exchange.getRequest().getHeaders().getFirst(HttpHeaders.AUTHORIZATION);

                if (authHeader != null && authHeader.startsWith("Bearer ")) {
                    String token = authHeader.substring(7);

                    if (jwtTokenProvider.validateToken(token)) {
                        String username = jwtTokenProvider.getUsernameFromToken(token);
                        String role = jwtTokenProvider.getRoleFromToken(token);

                        log.debug("JWT validated for user: {} with role: {}", username, role);

                        // Pass token and user info to downstream services
                        ServerWebExchange mutatedExchange = exchange.mutate()
                                .request(r -> r.header("X-User-Name", username)
                                        .header("X-User-Role", role)
                                        .header("Authorization", authHeader))
                                .build();

                        return chain.filter(mutatedExchange);
                    } else {
                        log.warn("Invalid JWT token");
                        return onError(exchange, "Invalid JWT token", HttpStatus.UNAUTHORIZED);
                    }
                } else {
                    log.debug("No JWT token found in request");
                    return onError(exchange, "Missing JWT token", HttpStatus.UNAUTHORIZED);
                }
            } catch (Exception e) {
                log.error("JWT authentication failed", e);
                return onError(exchange, "Authentication failed", HttpStatus.UNAUTHORIZED);
            }
        };
    }

    /**
     * Handles authentication errors.
     *
     * @param exchange the server web exchange
     * @param errorMessage the error message
     * @param status the HTTP status
     * @return the error response
     */
    private Mono<Void> onError(ServerWebExchange exchange, String errorMessage, HttpStatus status) {
        exchange.getResponse().setStatusCode(status);
        return exchange.getResponse().setComplete();
    }

}