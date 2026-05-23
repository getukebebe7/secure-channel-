package com.gk.secure_channel.exception;


import com.gk.secure_channel.dto.ResponsePayload;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import reactor.core.publisher.Mono;
import java.time.LocalDateTime;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(RuntimeException.class)
    public Mono<ResponseEntity<ResponsePayload>> handleRuntimeException(RuntimeException ex) {
        log.error("Runtime exception: {}", ex.getMessage(), ex);
        ResponsePayload response = ResponsePayload.builder()
                .responseCode(String.valueOf(HttpStatus.INTERNAL_SERVER_ERROR.value()))
                .responseDesc(ex.getMessage())
                .timestamp(LocalDateTime.now().toString())
                .build();
        return Mono.just(ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response));
    }

    @ExceptionHandler(Exception.class)
    public Mono<ResponseEntity<ResponsePayload>> handleException(Exception ex) {
        log.error("Exception: {}", ex.getMessage(), ex);
        ResponsePayload response = ResponsePayload.builder()
                .responseCode(String.valueOf(HttpStatus.INTERNAL_SERVER_ERROR.value()))
                .responseDesc("Internal server error")
                .timestamp(LocalDateTime.now().toString())
                .build();
        return Mono.just(ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response));
    }
}