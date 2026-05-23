package com.gk.secure_channel.controller;


import com.gk.secure_channel.dto.CreateRouteRequest;
import com.gk.secure_channel.dto.RouteDTO;
import com.gk.secure_channel.service.RoutingService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;



@Slf4j
@RestController
@RequestMapping("/api/admin/routes")
@RequiredArgsConstructor
public class RouteController {

    private final RoutingService routingService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Mono<RouteDTO> createRoute(@RequestBody CreateRouteRequest request) {
        return routingService.createRoute(request);
    }

    @GetMapping("/{commandId}")
    public Mono<RouteDTO> getRoute(@PathVariable String commandId) {
        return routingService.getRoute(commandId);
    }

    @GetMapping
    public Flux<RouteDTO> getAllRoutes() {
        return routingService.getAllRoutes();
    }

    @PutMapping("/{commandId}")
    public Mono<RouteDTO> updateRoute(@PathVariable String commandId,
                             @RequestBody CreateRouteRequest request) {
        return routingService.updateRoute(commandId, request);
    }

    @DeleteMapping("/{commandId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public Mono<Void> deleteRoute(@PathVariable String commandId) {
        return routingService.deleteRoute(commandId);
    }
}