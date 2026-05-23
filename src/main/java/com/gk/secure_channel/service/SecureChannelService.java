package com.gk.secure_channel.service;


import com.gk.secure_channel.dto.KeyExchangeRequest;
import com.gk.secure_channel.dto.KeyExchangeResponse;
import com.gk.secure_channel.entity.ClientKey;
import com.gk.secure_channel.repository.ClientKeyRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;
import javax.crypto.KeyAgreement;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.security.*;
import java.security.spec.X509EncodedKeySpec;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class SecureChannelService {

    private final ClientKeyRepository clientKeyRepository;

    public Mono<String> getPublicKey() {
        return Mono.fromCallable(() -> {
            KeyPairGenerator keyPairGen = KeyPairGenerator.getInstance("DH");
            keyPairGen.initialize(2048);
            KeyPair keyPair = keyPairGen.generateKeyPair();
            return Base64.getEncoder().encodeToString(keyPair.getPublic().getEncoded());
        });
    }

    public Mono<KeyExchangeResponse> initialize(KeyExchangeRequest request) {
        return Mono.fromCallable(() -> {
            KeyPairGenerator keyPairGen = KeyPairGenerator.getInstance("DH");
            keyPairGen.initialize(2048);
            KeyPair serverKeyPair = keyPairGen.generateKeyPair();

            byte[] clientPublicKeyBytes = Base64.getDecoder().decode(request.getPublicKey());
            KeyFactory keyFactory = KeyFactory.getInstance("DH");
            X509EncodedKeySpec x509KeySpec = new X509EncodedKeySpec(clientPublicKeyBytes);
            PublicKey clientPublicKey = keyFactory.generatePublic(x509KeySpec);

            KeyAgreement keyAgreement = KeyAgreement.getInstance("DH");
            keyAgreement.init(serverKeyPair.getPrivate());
            keyAgreement.doPhase(clientPublicKey, true);
            byte[] sharedSecret = keyAgreement.generateSecret();

            MessageDigest sha = MessageDigest.getInstance("SHA-256");
            byte[] aesKey = sha.digest(sharedSecret);
            SecretKey secretKey = new SecretKeySpec(aesKey, 0, 32, "AES");

            ClientKey clientKey = ClientKey.builder()
                    .id(UUID.randomUUID().toString())
                    .clientId(request.getClientId())
                    .sharedKey(Base64.getEncoder().encodeToString(secretKey.getEncoded()))
                    .createdAt(LocalDateTime.now())
                    .updatedAt(LocalDateTime.now())
                    .build();

            clientKeyRepository.save(clientKey).subscribe();

            return KeyExchangeResponse.builder()
                    .requestRefId(request.getRequestRefId())
                    .clientId(request.getClientId())
                    .publicKey(Base64.getEncoder().encodeToString(serverKeyPair.getPublic().getEncoded()))
                    .responseCode("00")
                    .responseDesc("Success")
                    .timestamp(LocalDateTime.now().toString())
                    .build();
        });
    }
}
