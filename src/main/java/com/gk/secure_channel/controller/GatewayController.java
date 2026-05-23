package com.gk.secure_channel.controller;

import com.gk.secure_channel.dto.RequestPayload;
import com.gk.secure_channel.dto.ResponsePayload;
import com.gk.secure_channel.dto.RouteDTO;
import com.gk.secure_channel.service.EncryptionService;
import com.gk.secure_channel.service.RoutingService;
import com.gk.secure_channel.service.SessionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;
import java.time.LocalDateTime;

@Slf4j
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class GatewayController {

    private final SessionService sessionService;
    private final EncryptionService encryptionService;
    private final RoutingService routingService;
    private final WebClient.Builder webClientBuilder;

    @PostMapping("/request")
    public Mono<ResponseEntity<ResponsePayload>> processRequest(
            @RequestBody RequestPayload request,
            @RequestHeader("X-Client-Id") String clientId,
            @RequestHeader("X-MSISDN") String msisdn) {

        return sessionService.validateOrCreateSession(msisdn, clientId)
                .flatMap(sessionResult -> encryptionService.decryptPayload(clientId, request.getPayload()))
                .flatMap(decrypted -> {
                    request.setPayload(decrypted);
                    return routingService.getRoute(request.getUrl());
                })
                .flatMap(route -> forwardToDownstream(request, route))
                .flatMap(response -> encryptionService.encryptResponse(clientId, response.getData()))
                .map(encrypted -> ResponsePayload.builder()
                        .requestRefId(request.getRequestRefId())
                        .clientId(clientId)
                        .data(encrypted)
                        .responseCode("00")
                        .responseDesc("Success")
                        .timestamp(LocalDateTime.now().toString())
                        .build())
                .map(ResponseEntity::ok);
    }

    private Mono<ResponsePayload> forwardToDownstream(RequestPayload request, RouteDTO route) {
        return webClientBuilder.build()
                .post()
                .uri(route.getUrl())
                .bodyValue(request.getPayload())
                .retrieve()
                .bodyToMono(String.class)
                .map(body -> ResponsePayload.builder().data(body).build());
    }
}