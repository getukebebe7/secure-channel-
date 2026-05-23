package com.gk.secure_channel.service;

import com.gk.secure_channel.dto.*;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.time.LocalDateTime;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class GatewayService {

    private final SessionService sessionService;
    private final EncryptionService encryptionService;
    private final RoutingService routingService;
    private final WebClient.Builder webClientBuilder;

    /**
     * Process complete request flow
     * Steps:
     * 1. Validate session
     * 2. Decrypt payload
     * 3. Get route configuration
     * 4. Forward to downstream service
     * 5. Encrypt response
     */
    public Mono<ResponsePayload> processRequest(RequestPayload request, String clientId, String msisdn) {
        long startTime = System.currentTimeMillis();
        log.info("Processing request - Command: {}, Client: {}, RefId: {}",
                request.getUrl(), clientId, request.getRequestRefId());

        return sessionService.validateOrCreateSession(msisdn, clientId)
                .flatMap(sessionResult -> {
                    if (!sessionResult.isValid()) {
                        log.warn("Invalid session for MSISDN: {}", msisdn);
                        return createErrorResponse(
                                request.getRequestRefId(),
                                "Invalid session",
                                HttpStatus.UNAUTHORIZED
                        );
                    }
                    log.debug("Session validated successfully for MSISDN: {}", msisdn);
                    return proceedWithRequest(request, clientId);
                })
                .doOnSuccess(response -> {
                    long duration = System.currentTimeMillis() - startTime;
                    log.info("Request completed - Command: {}, Duration: {}ms", request.getUrl(), duration);
                })
                .doOnError(error -> {
                    log.error("Request failed - Command: {}, Error: {}", request.getUrl(), error.getMessage());
                });
    }

    /**
     * Proceed with the request after session validation
     */
    private Mono<ResponsePayload> proceedWithRequest(RequestPayload request, String clientId) {
        return encryptionService.decryptPayload(clientId, request.getPayload())
                .switchIfEmpty(Mono.error(new RuntimeException("Failed to decrypt payload")))
                .flatMap(decryptedPayload -> {
                    request.setPayload(decryptedPayload);
                    log.debug("Payload decrypted successfully for client: {}", clientId);
                    return routingService.getRoute(request.getUrl());
                })
                .switchIfEmpty(Mono.error(new RouteNotFoundException("Route not found: " + request.getUrl())))
                .flatMap(route -> forwardToDownstream(request, route))
                .flatMap(downstreamResponse ->
                        encryptionService.encryptResponse(clientId, downstreamResponse.getData())
                                .map(encryptedData -> buildSuccessResponse(request, clientId, encryptedData))
                );
    }

    /**
     * Forward request to downstream service
     */
    private Mono<ResponsePayload> forwardToDownstream(RequestPayload request, RouteDTO route) {
        log.info("Forwarding to downstream - URL: {}, Method: {}, Timeout: {}ms",
                route.getUrl(), route.getMethod(), route.getTimeoutMs());

        WebClient webClient = webClientBuilder
                .baseUrl(route.getUrl())
                .build();

        return executeWebClientRequest(webClient, request, route)
                .timeout(java.time.Duration.ofMillis(route.getTimeoutMs()))
                .retryWhen(reactor.retry.Retry.fixedDelay(
                        route.getRetryCount(),
                        java.time.Duration.ofSeconds(1)
                ))
                .map(responseBody -> ResponsePayload.builder()
                        .data(responseBody)
                        .responseCode(HttpStatus.OK.toString())
                        .responseDesc("Downstream success")
                        .build())
                .onErrorResume(error -> {
                    log.error("Downstream service error: {}", error.getMessage());
                    return Mono.just(ResponsePayload.builder()
                            .responseCode(String.valueOf(HttpStatus.BAD_GATEWAY.value()))
                            .responseDesc("Downstream error: " + error.getMessage())
                            .build());
                });
    }

    /**
     * Execute web client request based on HTTP method
     */
    private Mono<String> executeWebClientRequest(WebClient webClient, RequestPayload request, RouteDTO route) {
        Object requestBody = request.getPayload();
        Map<String, String> headers = route.getHeaders();

        return switch (route.getMethod().toUpperCase()) {
            case "GET" -> webClient.get()
                    .headers(h -> headers.forEach(h::add))
                    .retrieve()
                    .bodyToMono(String.class);

            case "POST" -> webClient.post()
                    .headers(h -> headers.forEach(h::add))
                    .bodyValue(requestBody)
                    .retrieve()
                    .bodyToMono(String.class);

            case "PUT" -> webClient.put()
                    .headers(h -> headers.forEach(h::add))
                    .bodyValue(requestBody)
                    .retrieve()
                    .bodyToMono(String.class);

            case "DELETE" -> webClient.delete()
                    .headers(h -> headers.forEach(h::add))
                    .retrieve()
                    .bodyToMono(String.class);

            case "PATCH" -> webClient.patch()
                    .headers(h -> headers.forEach(h::add))
                    .bodyValue(requestBody)
                    .retrieve()
                    .bodyToMono(String.class);

            default -> {
                log.warn("Unsupported HTTP method: {}, defaulting to POST", route.getMethod());
                yield webClient.post()
                        .headers(h -> headers.forEach(h::add))
                        .bodyValue(requestBody)
                        .retrieve()
                        .bodyToMono(String.class);
            }
        };
    }

    /**
     * Decrypt only - no routing
     */
    public Mono<ResponsePayload> decryptOnly(RequestPayload request, String clientId) {
        log.info("Decrypt only request for client: {}", clientId);

        return encryptionService.decryptPayload(clientId, request.getPayload())
                .map(decrypted -> ResponsePayload.builder()
                        .requestRefId(request.getRequestRefId())
                        .clientId(clientId)
                        .data(decrypted)
                        .responseCode(HttpStatus.OK.toString())
                        .responseDesc("Decryption successful")
                        .timestamp(LocalDateTime.now().toString())
                        .build())
                .onErrorResume(error -> {
                    log.error("Decryption failed for client: {}", clientId, error);
                    return createErrorResponse(
                            request.getRequestRefId(),
                            "Decryption failed: " + error.getMessage(),
                            HttpStatus.BAD_REQUEST
                    );
                });
    }

    /**
     * Encrypt only - no routing
     */
    public Mono<ResponsePayload> encryptOnly(ResponsePayload request, String clientId) {
        log.info("Encrypt only request for client: {}", clientId);

        return encryptionService.encryptResponse(clientId, request.getData())
                .map(encrypted -> ResponsePayload.builder()
                        .requestRefId(request.getRequestRefId())
                        .clientId(clientId)
                        .data(encrypted)
                        .responseCode(HttpStatus.OK.toString())
                        .responseDesc("Encryption successful")
                        .timestamp(LocalDateTime.now().toString())
                        .build())
                .onErrorResume(error -> {
                    log.error("Encryption failed for client: {}", clientId, error);
                    return createErrorResponse(
                            request.getRequestRefId(),
                            "Encryption failed: " + error.getMessage(),
                            HttpStatus.BAD_REQUEST
                    );
                });
    }

    /**
     * Health check
     */
    public Mono<HealthCheckResponse> healthCheck() {
        log.debug("Health check requested");
        return Mono.just(HealthCheckResponse.builder()
                .status("UP")
                .service("cloud-gateway")
                .version("1.0.0")
                .timestamp(LocalDateTime.now().toString())
                .build());
    }

    /**
     * Get route information
     */
    public Mono<RouteInfoResponse> getRouteInfo(String commandId) {
        log.info("Route info requested for command: {}", commandId);

        return routingService.getRoute(commandId)
                .map(this::convertToRouteInfo);
    }

    /**
     * Get session information
     */
    public Mono<SessionInfoResponse> getSessionInfo(String msisdn, String clientId) {
        log.info("Session info requested for MSISDN: {}, Client: {}", msisdn, clientId);

        return sessionService.validateOrCreateSession(msisdn, clientId)
                .map(result -> SessionInfoResponse.builder()
                        .msisdn(msisdn)
                        .clientId(clientId)
                        .sessionId(result.getSession() != null ? result.getSession().getId() : null)
                        .status(result.isValid() ? "ACTIVE" : "INVALID")
                        .timestamp(LocalDateTime.now().toString())
                        .build());
    }

    /**
     * Build success response
     */
    private ResponsePayload buildSuccessResponse(RequestPayload request, String clientId, String encryptedData) {
        return ResponsePayload.builder()
                .requestRefId(request.getRequestRefId())
                .clientId(clientId)
                .data(encryptedData)
                .responseCode(HttpStatus.OK.toString())
                .responseDesc("Success")
                .timestamp(LocalDateTime.now().toString())
                .build();
    }

    /**
     * Create error response
     */
    private Mono<ResponsePayload> createErrorResponse(String requestRefId, String message, HttpStatus status) {
        return Mono.just(ResponsePayload.builder()
                .requestRefId(requestRefId)
                .responseCode(String.valueOf(status.value()))
                .responseDesc(message)
                .timestamp(LocalDateTime.now().toString())
                .build());
    }

    /**
     * Convert RouteDTO to RouteInfoResponse
     */
    private RouteInfoResponse convertToRouteInfo(RouteDTO route) {
        return RouteInfoResponse.builder()
                .commandId(route.getCommandId())
                .url(route.getUrl())
                .method(route.getMethod())
                .headers(route.getHeaders())
                .timeoutMs(route.getTimeoutMs())
                .retryCount(route.getRetryCount())
                .isActive(route.getIsActive())
                .build();
    }

    // ==================== Inner DTOs ====================

    @lombok.Data
    @lombok.Builder
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    public static class HealthCheckResponse {
        private String status;
        private String service;
        private String version;
        private String timestamp;
    }

    @lombok.Data
    @lombok.Builder
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    public static class RouteInfoResponse {
        private String commandId;
        private String url;
        private String method;
        private Map<String, String> headers;
        private Integer timeoutMs;
        private Integer retryCount;
        private Boolean isActive;
    }

    @lombok.Data
    @lombok.Builder
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    public static class SessionInfoResponse {
        private String msisdn;
        private String clientId;
        private String sessionId;
        private String status;
        private String timestamp;
    }
}