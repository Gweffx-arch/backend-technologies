package com.example.scheduler.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties(prefix = "catalog.client")
public record CatalogClientProperties(
        String transport,
        RestProperties rest,
        GrpcProperties grpc
) {
    public record RestProperties(
            String baseUrl,
            Duration connectTimeout,
            Duration readTimeout
    ) {
    }

    public record GrpcProperties(
            String host,
            int port,
            Duration deadline
    ) {
    }
}