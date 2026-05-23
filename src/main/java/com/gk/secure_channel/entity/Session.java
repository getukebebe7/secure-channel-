package com.gk.secure_channel.entity;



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
@RedisHash(value = "sessions", timeToLive = 3600)
public class Session {

    @Id
    private String id;

    @Indexed
    private String msisdn;

    @Indexed
    private String clientId;

    private String sessionStatus;
    private LocalDateTime createdTime;
    private LocalDateTime updatedTime;
}