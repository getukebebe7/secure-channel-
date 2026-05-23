package com.gk.secure_channel.dto;

// dto/ResponsePayload.java

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ResponsePayload {

    @JsonProperty("RequestRefID")
    private String requestRefId;

    @JsonProperty("ClientId")
    private String clientId;

    @JsonProperty("Data")
    private String data;  // Encrypted response

    @JsonProperty("ResponseCode")
    private String responseCode;

    @JsonProperty("ResponseDesc")
    private String responseDesc;

    @JsonProperty("Timestamp")
    private String timestamp;
}