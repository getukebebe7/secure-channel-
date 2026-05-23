package com.gk.secure_channel.repository;



import com.gk.secure_channel.entity.ClientKey;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Mono;

@Repository
public interface ClientKeyRepository extends ReactiveCrudRepository<ClientKey, String> {

    Mono<ClientKey> findByClientId(String clientId);

    Mono<Void> deleteByClientId(String clientId);
}