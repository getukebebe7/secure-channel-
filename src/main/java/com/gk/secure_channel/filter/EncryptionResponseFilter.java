package com.gk.secure_channel.filter;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.gk.secure_channel.dto.RequestPayload;
import com.gk.secure_channel.dto.ResponsePayload;
import com.gk.secure_channel.service.EncryptionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.reactivestreams.Publisher;
import org.springframework.cloud.gateway.filter.GatewayFilter;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.core.Ordered;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.core.io.buffer.DataBufferFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.http.server.reactive.ServerHttpResponseDecorator;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;

@Slf4j
@Component
@RequiredArgsConstructor
public class EncryptionResponseFilter implements GatewayFilter, Ordered {

    private final EncryptionService encryptionService;
    private final ObjectMapper objectMapper;

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        RequestPayload originalRequest = exchange.getAttribute("decryptedRequest");
        if (originalRequest == null) {
            return chain.filter(exchange);
        }

        ServerHttpResponse originalResponse = exchange.getResponse();
        DataBufferFactory bufferFactory = originalResponse.bufferFactory();

        ServerHttpResponseDecorator decoratedResponse = new ServerHttpResponseDecorator(originalResponse) {
            @Override
            public Mono<Void> writeWith(Publisher<? extends DataBuffer> body) {
                if (body instanceof Flux) {
                    Flux<? extends DataBuffer> fluxBody = (Flux<? extends DataBuffer>) body;

                    return Flux.from(fluxBody)
                            .collectList()
                            .flatMap(dataBuffers -> {
                                // Extract response body
                                String responseBody = extractResponseBody(dataBuffers);

                                // Encrypt response
                                return encryptionService.encryptResponse(
                                        originalRequest.getClientId(),
                                        responseBody
                                ).map(encryptedData -> {
                                    ResponsePayload finalResponse = ResponsePayload.builder()
                                            .requestRefId(originalRequest.getRequestRefId())
                                            .clientId(originalRequest.getClientId())
                                            .data(encryptedData)
                                            .responseCode(String.valueOf(HttpStatus.OK.value()))
                                            .responseDesc("Success")
                                            .timestamp(LocalDateTime.now().toString())
                                            .build();

                                    try {
                                        String jsonResponse = objectMapper.writeValueAsString(finalResponse);
                                        return bufferFactory.wrap(jsonResponse.getBytes(StandardCharsets.UTF_8));
                                    } catch (Exception e) {
                                        log.error("Failed to serialize response", e);
                                        return bufferFactory.wrap(
                                                ("{\"error\":\"" + e.getMessage() + "\"}").getBytes(StandardCharsets.UTF_8)
                                        );
                                    }
                                });
                            })
                            .flatMap(dataBuffer -> {
                                // Set content type
                                originalResponse.getHeaders().setContentType(MediaType.APPLICATION_JSON);
                                return super.writeWith(Mono.just(dataBuffer));
                            });
                }
                return super.writeWith(body);
            }

            private String extractResponseBody(java.util.List<? extends DataBuffer> dataBuffers) {
                StringBuilder sb = new StringBuilder();
                dataBuffers.forEach(dataBuffer -> {
                    byte[] bytes = new byte[dataBuffer.readableByteCount()];
                    dataBuffer.read(bytes);
                    sb.append(new String(bytes, StandardCharsets.UTF_8));
                });
                return sb.toString();
            }
        };

        return chain.filter(exchange.mutate().response(decoratedResponse).build());
    }

    @Override
    public int getOrder() {
        return 10;
    }
}