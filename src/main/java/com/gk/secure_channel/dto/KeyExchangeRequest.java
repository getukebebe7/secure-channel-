package com.gk.secure_channel.dto;


import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class KeyExchangeRequest {
    private String requestRefId;
    private String clientId;
    private String publicKey;
    private String channel;
    private String timestamp;
}