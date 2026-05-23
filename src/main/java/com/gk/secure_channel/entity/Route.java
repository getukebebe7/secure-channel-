package com.gk.secure_channel.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Table;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table("routes")
public class Route {

    @Id
    private Long id;
    private String commandId;
    private String url;
    private String method;
    private String headers;  // JSON string
    private Integer timeoutMs;
    private Integer retryCount;
    private Boolean isActive;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
