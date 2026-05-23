package com.gk.secure_channel.dto;


import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BaseRequest {
    @JsonProperty("RequestRefID")
    private String requestRefId;

    @JsonProperty("ClientId")
    private String clientId;

    @JsonProperty("Channel")
    private String channel;

    @JsonProperty("Timestamp")
    private String timestamp;
}