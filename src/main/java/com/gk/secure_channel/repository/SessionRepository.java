package com.gk.secure_channel.repository;



import com.gk.secure_channel.entity.Session;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Mono;

@Repository
public interface SessionRepository extends ReactiveCrudRepository<Session, String> {

    Mono<Session> findByMsisdnAndClientIdAndSessionStatus(String msisdn, String clientId, String status);
}