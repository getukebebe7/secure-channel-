package com.gk.secure_channel.repository;



import com.gk.secure_channel.entity.Route;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Repository
public interface RouteRepository extends ReactiveCrudRepository<Route, Long> {

    Mono<Route> findByCommandIdAndIsActiveTrue(String commandId);

    Flux<Route> findAllByIsActiveTrue();

    Mono<Void> deleteByCommandId(String commandId);
}