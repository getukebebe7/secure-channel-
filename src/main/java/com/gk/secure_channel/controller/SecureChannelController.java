package com.gk.secure_channel.controller;



import com.gk.secure_channel.dto.KeyExchangeRequest;
import com.gk.secure_channel.dto.KeyExchangeResponse;
import com.gk.secure_channel.service.SecureChannelService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;

@Slf4j
@RestController
@RequestMapping("/api/v1/secure")
@RequiredArgsConstructor
public class SecureChannelController {

    private final SecureChannelService secureChannelService;

    @GetMapping("/public")
    public Mono<ResponseEntity<String>> getPublicKey() {
        return secureChannelService.getPublicKey()
                .map(ResponseEntity::ok);
    }

    @PostMapping("/init")
    public Mono<ResponseEntity<KeyExchangeResponse>> initKeyExchange(@RequestBody KeyExchangeRequest request) {
        return secureChannelService.initialize(request)
                .map(ResponseEntity::ok);
    }
}