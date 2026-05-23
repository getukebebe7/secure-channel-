package com.gk.secure_channel.dto;


import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateRouteRequest {


    private String commandId;


    private String url;

    private String method = "POST";

    private Map<String, String> headers;

    private Integer timeoutMs = 30000;

    private Integer retryCount = 3;
}