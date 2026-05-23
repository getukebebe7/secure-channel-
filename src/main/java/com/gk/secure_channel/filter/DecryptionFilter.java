package com.gk.secure_channel.filter;



import com.fasterxml.jackson.databind.ObjectMapper;

import com.gk.secure_channel.dto.RequestPayload;
import com.gk.secure_channel.service.EncryptionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.gateway.filter.GatewayFilter;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.core.io.buffer.DataBufferUtils;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;

@Slf4j
@Component
@RequiredArgsConstructor
public class DecryptionFilter implements GatewayFilter {

    private final EncryptionService encryptionService;
    private final ObjectMapper objectMapper;

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        return DataBufferUtils.join(exchange.getRequest().getBody())
                .flatMap(dataBuffer -> {
                    byte[] bytes = new byte[dataBuffer.readableByteCount()];
                    dataBuffer.read(bytes);
                    DataBufferUtils.release(dataBuffer);

                    try {
                        RequestPayload request = objectMapper.readValue(
                                new String(bytes, StandardCharsets.UTF_8),
                                RequestPayload.class
                        );

                        return encryptionService.decryptPayload(request.getClientId(), request.getPayload())
                                .flatMap(decrypted -> {
                                    request.setPayload(decrypted);
                                    exchange.getAttributes().put("decryptedRequest", request);
                                    return chain.filter(exchange);
                                });
                    } catch (Exception e) {
                        log.error("Failed to process request", e);
                        exchange.getResponse().setStatusCode(HttpStatus.BAD_REQUEST);
                        return exchange.getResponse().setComplete();
                    }
                });
    }
}