package com.gk.secure_channel.service;


import com.gk.secure_channel.entity.Session;
import com.gk.secure_channel.repository.SessionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.time.LocalDateTime;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class SessionService {

    private final SessionRepository sessionRepository;
    private static final String ACTIVE = "ACTIVE";
    private static final String NEW = "N";
    private static final String WRONG_SESSION = "W";

    public Mono<SessionResult> validateOrCreateSession(String msisdn, String clientId) {
        if (msisdn == null || "NOSESSION".equalsIgnoreCase(msisdn)) {
            return Mono.just(SessionResult.skip());
        }

        return sessionRepository.findByMsisdnAndClientIdAndSessionStatus(msisdn, clientId, ACTIVE)
                .flatMap(session -> {
                    session.setUpdatedTime(LocalDateTime.now());
                    return sessionRepository.save(session)
                            .map(s -> SessionResult.valid(s, ACTIVE));
                })
                .switchIfEmpty(createNewSession(msisdn, clientId));
    }

    private Mono<SessionResult> createNewSession(String msisdn, String clientId) {
        Session session = Session.builder()
                .id(UUID.randomUUID().toString())
                .msisdn(msisdn)
                .clientId(clientId)
                .sessionStatus(ACTIVE)
                .createdTime(LocalDateTime.now())
                .updatedTime(LocalDateTime.now())
                .build();

        return sessionRepository.save(session)
                .map(s -> SessionResult.valid(s, NEW));
    }

    public static class SessionResult {
        private final Session session;
        private final String status;
        private final boolean isValid;

        private SessionResult(Session session, String status, boolean isValid) {
            this.session = session;
            this.status = status;
            this.isValid = isValid;
        }

        public static SessionResult valid(Session session, String status) {
            return new SessionResult(session, status, true);
        }

        public static SessionResult skip() {
            return new SessionResult(null, null, true);
        }

        public Session getSession() { return session; }
        public String getStatus() { return status; }
        public boolean isValid() { return isValid; }
    }
}