package com.gk.secure_channel.filter;


import com.gk.secure_channel.service.SessionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.gateway.filter.GatewayFilter;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.core.Ordered;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

@Slf4j
@Component
@RequiredArgsConstructor
public class SessionValidationFilter implements GatewayFilter, Ordered {

    private final SessionService sessionService;

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        String msisdn = exchange.getRequest().getHeaders().getFirst("X-MSISDN");
        String clientId = exchange.getRequest().getHeaders().getFirst("X-Client-Id");

        if (msisdn == null || "NOSESSION".equalsIgnoreCase(msisdn)) {
            return chain.filter(exchange);
        }

        return sessionService.validateOrCreateSession(msisdn, clientId)
                .flatMap(result -> {
                    if (!result.isValid()) {
                        exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
                        return exchange.getResponse().setComplete();
                    }
                    return chain.filter(exchange);
                });
    }

    @Override
    public int getOrder() {
        return -2;
    }
}