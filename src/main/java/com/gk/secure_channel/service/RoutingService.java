package com.gk.secure_channel.service;



import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import com.gk.secure_channel.dto.CreateRouteRequest;
import com.gk.secure_channel.dto.RouteDTO;
import com.gk.secure_channel.entity.Route;
import com.gk.secure_channel.repository.RouteRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class RoutingService {

    private final RouteRepository routeRepository;
    private final ObjectMapper objectMapper;

    @Cacheable(value = "routes", key = "#commandId")
    public Mono<RouteDTO> getRoute(String commandId) {
        log.debug("Fetching route for command: {}", commandId);

        return routeRepository.findByCommandIdAndIsActiveTrue(commandId)
                .map(this::convertToDTO)
                .switchIfEmpty(Mono.error(new RuntimeException("Route not found: " + commandId)));
    }

    public Flux<RouteDTO> getAllRoutes() {
        return routeRepository.findAllByIsActiveTrue()
                .map(this::convertToDTO);
    }

    public Mono<RouteDTO> createRoute(CreateRouteRequest request) {
        log.info("Creating route for command: {}", request.getCommandId());

        Route route = Route.builder()
                .commandId(request.getCommandId())
                .url(request.getUrl())
                .method(request.getMethod())
                .headers(toJson(request.getHeaders()))
                .timeoutMs(request.getTimeoutMs())
                .retryCount(request.getRetryCount())
                .isActive(true)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

        return routeRepository.save(route)
                .map(this::convertToDTO);
    }

    @CacheEvict(value = "routes", key = "#commandId")
    public Mono<RouteDTO> updateRoute(String commandId, CreateRouteRequest request) {
        return routeRepository.findByCommandIdAndIsActiveTrue(commandId)
                .switchIfEmpty(Mono.error(new RuntimeException("Route not found")))
                .flatMap(route -> {
                    if (request.getUrl() != null) route.setUrl(request.getUrl());
                    if (request.getMethod() != null) route.setMethod(request.getMethod());
                    if (request.getHeaders() != null) route.setHeaders(toJson(request.getHeaders()));
                    if (request.getTimeoutMs() != null) route.setTimeoutMs(request.getTimeoutMs());
                    if (request.getRetryCount() != null) route.setRetryCount(request.getRetryCount());
                    route.setUpdatedAt(LocalDateTime.now());
                    return routeRepository.save(route);
                })
                .map(this::convertToDTO);
    }

    @CacheEvict(value = "routes", key = "#commandId")
    public Mono<Void> deleteRoute(String commandId) {
        return routeRepository.findByCommandIdAndIsActiveTrue(commandId)
                .flatMap(route -> {
                    route.setIsActive(false);
                    return routeRepository.save(route);
                })
                .then();
    }

    private RouteDTO convertToDTO(Route route) {
        return RouteDTO.builder()
                .commandId(route.getCommandId())
                .url(route.getUrl())
                .method(route.getMethod())
                .headers(fromJson(route.getHeaders()))
                .timeoutMs(route.getTimeoutMs())
                .retryCount(route.getRetryCount())
                .isActive(route.getIsActive())
                .build();
    }

    private String toJson(Map<String, String> map) {
        if (map == null) return "{}";
        try {
            return objectMapper.writeValueAsString(map);
        } catch (Exception e) {
            return "{}";
        }
    }

    private Map<String, String> fromJson(String json) {
        if (json == null || json.isEmpty()) return new HashMap<>();
        try {
            return objectMapper.readValue(json, new TypeReference<Map<String, String>>() {});
        } catch (Exception e) {
            return new HashMap<>();
        }
    }
}
