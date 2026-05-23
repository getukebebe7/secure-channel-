package com.gk.secure_channel.service;



import com.gk.secure_channel.repository.ClientKeyRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Base64;

@Slf4j
@Service
@RequiredArgsConstructor
public class EncryptionService {

    private final ClientKeyRepository clientKeyRepository;
    private static final String ALGORITHM = "AES/GCM/NoPadding";
    private static final int GCM_IV_LENGTH = 12;
    private static final int GCM_TAG_LENGTH = 128;

    public Mono<String> decryptPayload(String clientId, String encryptedPayload) {
        return clientKeyRepository.findByClientId(clientId)
                .switchIfEmpty(Mono.error(new RuntimeException("Client key not found")))
                .flatMap(clientKey -> {
                    try {
                        String decrypted = decrypt(encryptedPayload, clientKey.getSharedKey());
                        return Mono.just(decrypted);
                    } catch (Exception e) {
                        return Mono.error(new RuntimeException("Decryption failed", e));
                    }
                });
    }

    public Mono<String> encryptResponse(String clientId, String plainResponse) {
        return clientKeyRepository.findByClientId(clientId)
                .switchIfEmpty(Mono.error(new RuntimeException("Client key not found")))
                .flatMap(clientKey -> {
                    try {
                        String encrypted = encrypt(plainResponse, clientKey.getSharedKey());
                        return Mono.just(encrypted);
                    } catch (Exception e) {
                        return Mono.error(new RuntimeException("Encryption failed", e));
                    }
                });
    }

    private String encrypt(String plaintext, String base64Key) throws Exception {
        byte[] keyBytes = Base64.getDecoder().decode(base64Key);
        SecretKey secretKey = new SecretKeySpec(keyBytes, "AES");

        byte[] iv = new byte[GCM_IV_LENGTH];
        new SecureRandom().nextBytes(iv);

        Cipher cipher = Cipher.getInstance(ALGORITHM);
        cipher.init(Cipher.ENCRYPT_MODE, secretKey, new GCMParameterSpec(GCM_TAG_LENGTH, iv));

        byte[] cipherText = cipher.doFinal(plaintext.getBytes(StandardCharsets.UTF_8));

        byte[] encrypted = new byte[iv.length + cipherText.length];
        System.arraycopy(iv, 0, encrypted, 0, iv.length);
        System.arraycopy(cipherText, 0, encrypted, iv.length, cipherText.length);

        return Base64.getEncoder().encodeToString(encrypted);
    }

    private String decrypt(String encryptedData, String base64Key) throws Exception {
        byte[] encrypted = Base64.getDecoder().decode(encryptedData);
        byte[] keyBytes = Base64.getDecoder().decode(base64Key);
        SecretKey secretKey = new SecretKeySpec(keyBytes, "AES");

        byte[] iv = new byte[GCM_IV_LENGTH];
        byte[] cipherText = new byte[encrypted.length - GCM_IV_LENGTH];
        System.arraycopy(encrypted, 0, iv, 0, iv.length);
        System.arraycopy(encrypted, iv.length, cipherText, 0, cipherText.length);

        Cipher cipher = Cipher.getInstance(ALGORITHM);
        cipher.init(Cipher.DECRYPT_MODE, secretKey, new GCMParameterSpec(GCM_TAG_LENGTH, iv));

        byte[] plainText = cipher.doFinal(cipherText);
        return new String(plainText, StandardCharsets.UTF_8);
    }
}