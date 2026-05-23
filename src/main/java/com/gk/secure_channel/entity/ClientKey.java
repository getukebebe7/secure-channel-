package com.gk.secure_channel.entity;

// entity/ClientKey.java

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.redis.core.RedisHash;
import org.springframework.data.redis.core.index.Indexed;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@RedisHash(value = "client_keys", timeToLive = 86400)
public class ClientKey {

    @Id
    private String id;

    @Indexed
    private String clientId;

    private String sharedKey;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}