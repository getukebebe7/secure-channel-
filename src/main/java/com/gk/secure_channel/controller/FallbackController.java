package com.gk.secure_channel.controller;


import com.gk.secure_channel.dto.ResponsePayload;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;
import java.time.LocalDateTime;

@Slf4j
@RestController
@RequestMapping("/fallback")
public class FallbackController {

    @PostMapping("/downstream")
    public Mono<ResponseEntity<ResponsePayload>> downstreamFallback() {
        ResponsePayload response = ResponsePayload.builder()
                .responseCode(String.valueOf(HttpStatus.SERVICE_UNAVAILABLE.value()))
                .responseDesc("Service temporarily unavailable")
                .timestamp(LocalDateTime.now().toString())
                .build();
        return Mono.just(ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(response));
    }

    @PostMapping("/secure")
    public Mono<ResponseEntity<ResponsePayload>> secureFallback() {
        ResponsePayload response = ResponsePayload.builder()
                .responseCode(String.valueOf(HttpStatus.SERVICE_UNAVAILABLE.value()))
                .responseDesc("Secure channel unavailable")
                .timestamp(LocalDateTime.now().toString())
                .build();
        return Mono.just(ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(response));
    }
}