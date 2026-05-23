package com.gk.secure_channel.filter;


import com.gk.secure_channel.dto.RequestPayload;
import com.gk.secure_channel.service.RoutingService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.gateway.filter.GatewayFilter;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.support.ServerWebExchangeUtils;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.net.URI;

@Slf4j
@Component
@RequiredArgsConstructor
public class RoutingFilter implements GatewayFilter {

    private final RoutingService routingService;

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        RequestPayload request = exchange.getAttribute("decryptedRequest");

        if (request == null) {
            return chain.filter(exchange);
        }

        return routingService.getRoute(request.getUrl())
                .flatMap(route -> {
                    URI targetUri = URI.create(route.getUrl());
                    exchange.getAttributes().put(ServerWebExchangeUtils.GATEWAY_REQUEST_URL_ATTR, targetUri);
                    return chain.filter(exchange);
                });
    }
}