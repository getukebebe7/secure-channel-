package com.gk.secure_channel.dto;


import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class RequestPayload {

    @JsonProperty("RequestRefID")
    private String requestRefId;

    @JsonProperty("ClientId")
    private String clientId;

    @JsonProperty("Url")
    private String url;  // Command ID

    @JsonProperty("Payload")
    private String payload;  // Encrypted payload

    @JsonProperty("Method")
    private String method;

    @JsonProperty("Channel")
    private String channel;

    @JsonProperty("Timestamp")
    private String timestamp;
}