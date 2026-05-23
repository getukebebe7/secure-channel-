package com.gk.secure_channel.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class KeyExchangeResponse {
    private String requestRefId;
    private String clientId;
    private String publicKey;
    private String responseCode;
    private String responseDesc;
    private String timestamp;
}