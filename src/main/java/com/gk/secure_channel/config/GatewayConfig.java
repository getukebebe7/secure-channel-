package com.gk.secure_channel.config;

import com.gk.secure_channel.filter.DecryptionFilter;
import com.gk.secure_channel.filter.EncryptionResponseFilter;
import com.gk.secure_channel.filter.RoutingFilter;
import com.gk.secure_channel.filter.SessionValidationFilter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Slf4j
@Configuration
@RequiredArgsConstructor
public class GatewayConfig {

    private final SessionValidationFilter sessionValidationFilter;
    private final DecryptionFilter decryptionFilter;
    private final RoutingFilter routingFilter;
    private final EncryptionResponseFilter encryptionResponseFilter;

    @Bean
    public RouteLocator customRouteLocator(RouteLocatorBuilder builder) {
        return builder.routes()
                .route("secure-channel", r -> r
                        .path("/api/v1/secure/**")
                        .uri("http://localhost:8081"))

                .route("api-gateway", r -> r
                        .path("/api/v1/request/**")
                        .filters(f -> f
                                .filter(sessionValidationFilter)
                                .filter(decryptionFilter)
                                .filter(routingFilter)
                                .filter(encryptionResponseFilter))
                        .uri("http://localhost:8080"))
                .build();
    }
}